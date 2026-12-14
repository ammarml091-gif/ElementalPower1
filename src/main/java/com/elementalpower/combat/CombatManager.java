package com.elementalpower.combat;

import com.elementalpower.armor.ModArmor;
import com.elementalpower.data.ModAttachments;
import com.elementalpower.data.PlayerData;
import com.elementalpower.elements.Element;
import com.elementalpower.network.FxPayload;
import com.elementalpower.network.ServerNetworking;
import com.elementalpower.progression.Achievement;
import com.elementalpower.progression.Progression;
import com.elementalpower.registry.ModSounds;
import com.elementalpower.weapons.ElementalWeaponItem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CombatManager {
    /** Transient per-player timers. Server ticks, so a client cannot speed them up. */
    private static final class State {
        long nextAttack, nextDash, comboExpires, invulnerableUntil;
        int combo, targetId = -1;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), k -> new State());
    }

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    public static void init() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer p && now(p) < state(p).invulnerableUntil));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) tick(player, server.getTickCount());
        });
    }

    private static void tick(ServerPlayer player, int tick) {
        PlayerData data = ModAttachments.get(player);
        Element armor = ModArmor.fullSet(player);
        float regen = armor == Element.LIGHTNING ? 0.6f : 0.35f;
        data.energy = Math.min(PlayerData.MAX_ENERGY, data.energy + regen);
        ModArmor.tick(player, armor, tick);
        State s = state(player);
        if (s.targetId >= 0) {
            Entity target = player.serverLevel().getEntity(s.targetId);
            if (target == null || !target.isAlive() || target.distanceTo(player) > 32) s.targetId = -1;
        }
        if (tick % 10 == 0) ServerNetworking.sync(player);
        if (tick % 20 == 0) ServerNetworking.aura(player, armor == null ? -1 : armor.ordinal());
    }

    public static void forget(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    public static int targetId(ServerPlayer player) {
        return state(player).targetId;
    }

    public static LivingEntity target(ServerPlayer player) {
        Entity e = player.serverLevel().getEntity(state(player).targetId);
        return e instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    public static void invulnerable(ServerPlayer player, int ticks) {
        state(player).invulnerableUntil = now(player) + ticks;
    }

    public static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound,
                SoundSource.PLAYERS, volume, pitch);
    }

    public static void toggleStance(ServerPlayer player) {
        PlayerData data = ModAttachments.get(player);
        data.stance = !data.stance;
        ServerNetworking.animate(player, data.stance ? "equip" : "land");
        Element armor = ModArmor.fullSet(player);
        ServerNetworking.aura(player, armor == null ? -1 : armor.ordinal());
    }

    public static void toggleTarget(ServerPlayer player) {
        State s = state(player);
        if (s.targetId >= 0) {
            s.targetId = -1;
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Combat.cone(player, 24, 0.85).stream()
                .max((a, b) -> Double.compare(
                        a.getBoundingBox().getCenter().subtract(eye).normalize().dot(look),
                        b.getBoundingBox().getCenter().subtract(eye).normalize().dot(look)))
                .ifPresent(e -> s.targetId = e.getId());
    }

    public static void lightAttack(ServerPlayer player) {
        State s = state(player);
        long now = now(player);
        PlayerData data = ModAttachments.get(player);
        if (!data.stance || now < s.nextAttack) return;

        ElementalWeaponItem weapon = weapon(player);
        s.combo = now <= s.comboExpires ? s.combo % 3 + 1 : 1;
        int delay = weapon != null ? weapon.type.cooldown : 8;
        s.nextAttack = now + delay;
        s.comboExpires = now + delay + 16;
        final int step = s.combo;

        String anim = weapon == null ? "light_" + step : weapon.type.animation(step);
        ServerNetworking.animate(player, anim);
        ServerNetworking.fx(player, FxPayload.COMBO, 0, 30, step);
        sound(player, ModSounds.SWING, 0.7f, 0.9f + step * 0.15f);
        // damage lands on the animation's hit frame
        Scheduler.later(4, () -> strike(player, step == 3 ? 1.5f : 1f + (step - 1) * 0.1f,
                step == 3 ? 0.6 : 0.25, step == 3 ? 0.1f : 0f, false));
        if (step == 3) Progression.grant(player, Achievement.COMBO_MASTER);
    }

    public static void heavyAttack(ServerPlayer player) {
        State s = state(player);
        long now = now(player);
        PlayerData data = ModAttachments.get(player);
        if (!data.stance || now < s.nextAttack || data.energy < 12) return;
        data.energy -= 12;
        s.nextAttack = now + 26;
        s.combo = 0;
        ServerNetworking.animate(player, "heavy");
        sound(player, ModSounds.HEAVY, 1f, 0.9f);
        Scheduler.later(9, () -> {
            strike(player, 2.2f, 0.9, 0.1f, true);
            ServerNetworking.fx(player, FxPayload.SHAKE, 0, 8, 1.5f);
        });
    }

    private static ElementalWeaponItem weapon(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof ElementalWeaponItem w ? w : null;
    }

    private static void strike(ServerPlayer player, float mult, double knockback, float bonusCrit, boolean heavy) {
        if (!player.isAlive() || player.hasDisconnected()) return;
        ItemStack stack = player.getMainHandItem();
        ElementalWeaponItem weapon = weapon(player);
        float base = weapon == null ? 4f : weapon.damage(stack);
        float crit = (weapon == null ? 0.08f : weapon.type.crit) + bonusCrit;
        double reach = weapon == null ? 3.0 : weapon.type.reach;
        Element element = weapon == null ? ModAttachments.get(player).element() : weapon.type.element;

        ServerLevel level = player.serverLevel();
        Vec3 front = player.getEyePosition().add(player.getLookAngle().scale(2)).subtract(0, 0.4, 0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, front.x, front.y, front.z, 1, 0, 0, 0, 0);
        if (element != null) trail(player, element, reach);

        List<LivingEntity> hits = Combat.cone(player, reach, heavy ? 0.3 : 0.55);
        for (LivingEntity target : hits) {
            if (Combat.damage(player, target, element, base * mult, crit, knockback) && weapon != null) {
                weapon.onHit(player, target, stack, heavy);
            }
        }
    }

    private static void trail(ServerPlayer player, Element element, double reach) {
        double yaw = Math.toRadians(player.getYRot() + 90);
        Vec3 center = player.position().add(0, 1.1, 0);
        Vec3 previous = null;
        for (int i = -4; i <= 4; i++) {
            double a = yaw + i * 0.22;
            Vec3 p = center.add(Math.cos(a) * reach * 0.7, i * 0.05, Math.sin(a) * reach * 0.7);
            if (previous != null) element.line(player.serverLevel(), previous, p, 0.02);
            previous = p;
        }
    }

    public static void dash(ServerPlayer player) {
        State s = state(player);
        long now = now(player);
        PlayerData data = ModAttachments.get(player);
        if (now < s.nextDash || data.energy < 15 || player.isPassenger()) return;
        data.energy -= 15;
        s.nextDash = now + 30;
        s.invulnerableUntil = now + 7;

        Vec3 look = player.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z).normalize();
        player.setDeltaMovement(dir.x * 1.5, 0.22, dir.z * 1.5);
        player.hurtMarked = true;
        ServerNetworking.animate(player, "dash");
        sound(player, ModSounds.DASH, 0.8f, 1.1f);
        Element element = data.element();
        if (element != null) Scheduler.repeat(6, 1, i -> element.burst(player.serverLevel(), player.position().add(0, 0.8, 0), 6, 0.2));
    }
}
