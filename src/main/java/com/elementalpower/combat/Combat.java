package com.elementalpower.combat;

import com.elementalpower.armor.ModArmor;
import com.elementalpower.data.ModAttachments;
import com.elementalpower.data.PlayerData;
import com.elementalpower.elements.Element;
import com.elementalpower.network.FxPayload;
import com.elementalpower.network.ServerNetworking;
import com.elementalpower.progression.Progression;
import com.elementalpower.progression.Rank;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Damage calculation, hit detection and knockback shared by melee and skills. */
public final class Combat {

    public static boolean isEnemy(ServerPlayer attacker, LivingEntity target) {
        if (target == attacker || !target.isAlive() || target instanceof ArmorStand) return false;
        if (target instanceof Player p && (p.isSpectator() || p.isCreative() || !attacker.canHarmPlayer(p))) return false;
        return !attacker.isAlliedTo(target);
    }

    public static List<LivingEntity> around(ServerPlayer attacker, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        return attacker.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                e -> isEnemy(attacker, e) && e.getBoundingBox().getCenter().distanceTo(center) <= radius + e.getBbWidth() / 2);
    }

    /** Enemies inside a cone in front of the player that are not hidden behind walls. */
    public static List<LivingEntity> cone(ServerPlayer attacker, double reach, double minDot) {
        Vec3 eye = attacker.getEyePosition();
        Vec3 look = attacker.getLookAngle();
        return around(attacker, eye, reach + 1).stream().filter(e -> {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length() - e.getBbWidth() / 2;
            return dist <= reach && (dist < 1.2 || to.normalize().dot(look) >= minDot) && attacker.hasLineOfSight(e);
        }).toList();
    }

    public static float multiplier(ServerPlayer attacker, LivingEntity target, Element element) {
        PlayerData data = ModAttachments.get(attacker);
        float mult = 1 + Rank.of(data).damageBonus;
        if (element != null) {
            mult += data.mastery[element.ordinal()] >= 100 ? 0.1f : 0;
            if (ModArmor.fullSet(attacker) == element) mult += 0.2f;
            // Elemental reactions
            if (element == Element.FIRE && target.getTicksFrozen() > 0) mult += 0.3f;
            if (element == Element.ICE && target.fireImmune()) mult += 0.35f;
            if (element == Element.LIGHTNING && target.isInWaterOrRain()) mult += 0.4f;
            if (element == Element.NATURE && target.isInWater()) mult += 0.25f;
        }
        return mult;
    }

    /** Applies server-calculated damage. Returns true if the target was actually hurt. */
    public static boolean damage(ServerPlayer attacker, LivingEntity target, Element element,
                                 float base, float critChance, double knockback) {
        if (!isEnemy(attacker, target)) return false;
        ServerLevel level = attacker.serverLevel();
        boolean crit = attacker.getRandom().nextFloat() < critChance;
        float amount = base * multiplier(attacker, target, element) * (crit ? 1.6f : 1f);
        if (attacker.hasEffect(MobEffects.DAMAGE_BOOST)) amount *= 1.2f;

        target.invulnerableTime = 0;
        float before = target.getHealth();
        if (!target.hurtServer(level, level.damageSources().playerAttack(attacker), amount)) return false;

        if (knockback > 0) {
            target.knockback(knockback, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
            target.hurtMarked = true;
        }
        Vec3 mid = target.getBoundingBox().getCenter();
        if (element != null) element.burst(level, mid, 12, 0.3);
        if (crit) {
            level.sendParticles(ParticleTypes.CRIT, mid.x, mid.y, mid.z, 18, 0.4, 0.4, 0.4, 0.3);
            ServerNetworking.fx(attacker, FxPayload.SHAKE, 0, 6, 1.2f);
        }
        PlayerData data = ModAttachments.get(attacker);
        float dealt = Math.max(0, before - target.getHealth());
        data.ultimate = Math.min(100, data.ultimate + dealt * 0.7f);
        if (!target.isAlive() && data.element() != null) Progression.onKill(attacker, target);
        return true;
    }
}
