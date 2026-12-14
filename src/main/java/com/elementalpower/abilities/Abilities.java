package com.elementalpower.abilities;

import com.elementalpower.combat.Combat;
import com.elementalpower.combat.CombatManager;
import com.elementalpower.combat.Scheduler;
import com.elementalpower.elements.Element;
import com.elementalpower.entities.EffectEntity;
import com.elementalpower.entities.SpellProjectile;
import com.elementalpower.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The sixteen skills. All of this runs on the server. */
public final class Abilities {
    private static final Ability[][] ALL = {
            {
                    new Ability("fireball", 20, 50, 7, "cast_fire", Abilities::fireball),
                    new Ability("flame_dash", 25, 100, 2, "dash", Abilities::flameDash),
                    new Ability("fire_storm", 45, 240, 10, "cast_fire", Abilities::fireStorm),
                    new Ability("inferno", 60, 900, 20, "ultimate", Abilities::inferno)
            }, {
                    new Ability("ice_shard", 18, 40, 6, "cast_ice", Abilities::iceShard),
                    new Ability("frost_wall", 30, 200, 8, "cast_ice", Abilities::frostWall),
                    new Ability("freeze_field", 40, 260, 10, "cast_ice", Abilities::freezeField),
                    new Ability("absolute_zero", 60, 900, 20, "ultimate", Abilities::absoluteZero)
            }, {
                    new Ability("thunder_bolt", 22, 60, 7, "cast_lightning", Abilities::thunderBolt),
                    new Ability("flash_step", 25, 80, 2, "dash", Abilities::flashStep),
                    new Ability("chain_lightning", 40, 180, 8, "cast_lightning", Abilities::chainLightning),
                    new Ability("thunder_god", 60, 1000, 20, "ultimate", Abilities::thunderGod)
            }, {
                    new Ability("vine_strike", 20, 50, 6, "cast_nature", Abilities::vineStrike),
                    new Ability("root_trap", 30, 180, 8, "cast_nature", Abilities::rootTrap),
                    new Ability("nature_shield", 35, 300, 5, "cast_nature", Abilities::natureShield),
                    new Ability("gaia_awakening", 60, 1000, 20, "ultimate", Abilities::gaia)
            }
    };

    public static Ability get(Element element, int slot) {
        return ALL[element.ordinal()][slot];
    }

    // ---- shared helpers ----

    /** Locked target if any, otherwise the point the player is looking at. */
    private static Vec3 aimPoint(ServerPlayer p, double range) {
        LivingEntity locked = CombatManager.target(p);
        if (locked != null && locked.distanceTo(p) <= range) return locked.position();
        List<LivingEntity> seen = Combat.cone(p, range, 0.97);
        if (!seen.isEmpty()) return seen.get(0).position();
        Vec3 from = p.getEyePosition();
        HitResult hit = p.level().clip(new ClipContext(from, from.add(p.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getLocation();
    }

    private static Vec3 aimDirection(ServerPlayer p) {
        LivingEntity locked = CombatManager.target(p);
        return locked == null ? p.getLookAngle()
                : locked.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize();
    }

    private static void slow(LivingEntity e, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amplifier));
    }

    private static void circle(ServerPlayer p, Element element, Vec3 at, int life, boolean grand) {
        EffectEntity.spawn(p.serverLevel(), grand ? ModEntities.GRAND_CIRCLES[element.ordinal()]
                : ModEntities.CIRCLES[element.ordinal()], at.add(0, 0.05, 0), life);
    }

    // ---- FIRE ----

    private static void fireball(ServerPlayer p, float power) {
        SpellProjectile.launch(p, ModEntities.FIRE_ORB, Element.FIRE, aimDirection(p), 1.3, 9 * power, 3.0);
    }

    private static void flameDash(ServerPlayer p, float power) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 1.9, Math.max(0.15, look.y * 0.6), look.z * 1.9);
        p.hurtMarked = true;
        CombatManager.invulnerable(p, 10);
        Set<LivingEntity> hit = new HashSet<>();
        Scheduler.repeat(8, 1, i -> {
            Element.FIRE.burst(p.serverLevel(), p.position().add(0, 0.6, 0), 20, 0.4);
            for (LivingEntity e : Combat.around(p, p.position().add(0, 1, 0), 2.0)) {
                if (hit.add(e) && Combat.damage(p, e, Element.FIRE, 7 * power, 0.1f, 0.4)) e.igniteForSeconds(4);
            }
        });
    }

    private static void fireStorm(ServerPlayer p, float power) {
        Vec3 at = aimPoint(p, 20);
        circle(p, Element.FIRE, at, 70, false);
        Scheduler.repeat(8, 8, pulse -> {
            ServerLevel level = p.serverLevel();
            for (int i = 0; i < 24; i++) {
                double a = i * 0.7 + pulse;
                double r = 0.5 + (i % 6);
                level.sendParticles(ParticleTypes.FLAME, at.x + Math.cos(a) * r, at.y + (i % 5) * 0.6,
                        at.z + Math.sin(a) * r, 3, 0.1, 0.3, 0.1, 0.05);
            }
            for (LivingEntity e : Combat.around(p, at, 6)) {
                if (Combat.damage(p, e, Element.FIRE, 3 * power, 0.05f, 0)) e.igniteForSeconds(3);
            }
            level.playSound(null, BlockPos.containing(at), Element.FIRE.impactSound(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.2f);
        });
    }

    private static void inferno(ServerPlayer p, float power) {
        Vec3 center = p.position();
        circle(p, Element.FIRE, center, 80, true);
        Scheduler.repeat(5, 8, wave -> {
            double radius = 2 + wave * 2.2;
            Element.FIRE.ring(p.serverLevel(), center, radius, 60);
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2 * i / 10 + wave;
                Vec3 at = center.add(Math.cos(a) * radius, 0.5, Math.sin(a) * radius);
                p.serverLevel().sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                p.serverLevel().sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 4, 0.3, 0.3, 0.3, 0);
            }
            for (LivingEntity e : Combat.around(p, center, radius + 1)) {
                if (Combat.damage(p, e, Element.FIRE, 8 * power, 0.15f, 0.5)) e.igniteForSeconds(6);
            }
            CombatManager.sound(p, Element.FIRE.impactSound(), 1.5f, 0.6f + wave * 0.1f);
        });
    }

    // ---- ICE ----

    private static void iceShard(ServerPlayer p, float power) {
        Vec3 dir = aimDirection(p);
        for (int i = -1; i <= 1; i++) {
            SpellProjectile.launch(p, ModEntities.ICE_SHARD, Element.ICE, dir.yRot(i * 0.12f), 1.7, 4.5f * power, 1.2);
        }
    }

    /** Real, temporary blocks: only replaces air, and is always removed again. */
    private static void frostWall(ServerPlayer p, float power) {
        ServerLevel level = p.serverLevel();
        Vec3 flat = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z).normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        Vec3 base = p.position().add(flat.scale(3));
        List<BlockPos> placed = new ArrayList<>();
        for (int w = -3; w <= 3; w++) {
            Vec3 column = base.add(side.scale(w));
            for (int h = 0; h < 3; h++) {
                BlockPos pos = BlockPos.containing(column).above(h);
                if (level.getBlockState(pos).isAir() && level.mayInteract(p, pos)) {
                    level.setBlock(pos, Blocks.PACKED_ICE.defaultBlockState(), 2);
                    placed.add(pos);
                }
            }
            if (w % 2 == 0) EffectEntity.spawn(level, ModEntities.ICE_SPIKE, column, 120);
            Element.ICE.burst(level, column.add(0, 1.5, 0), 10, 0.5);
        }
        for (LivingEntity e : Combat.around(p, base, 4)) {
            if (Combat.damage(p, e, Element.ICE, 4 * power, 0.05f, 0.7)) slow(e, 60, 1);
        }
        Scheduler.cleanup(120, () -> placed.forEach(pos -> {
            if (level.getBlockState(pos).is(Blocks.PACKED_ICE)) level.removeBlock(pos, false);
        }));
    }

    private static void freezeField(ServerPlayer p, float power) {
        Vec3 at = aimPoint(p, 18);
        circle(p, Element.ICE, at, 100, false);
        Scheduler.repeat(10, 10, pulse -> {
            Element.ICE.burst(p.serverLevel(), at.add(0, 1, 0), 60, 2.5);
            for (LivingEntity e : Combat.around(p, at, 6)) {
                Combat.damage(p, e, Element.ICE, 1.5f * power, 0.05f, 0);
                slow(e, 30, 3);
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), 200));
            }
        });
    }

    private static void absoluteZero(ServerPlayer p, float power) {
        Vec3 center = p.position();
        circle(p, Element.ICE, center, 100, true);
        for (LivingEntity e : Combat.around(p, center, 14)) {
            if (Combat.damage(p, e, Element.ICE, 22 * power, 0.2f, 0)) {
                slow(e, 120, 6);
                e.setTicksFrozen(400);
                EffectEntity.spawn(p.serverLevel(), ModEntities.ICE_SPIKE, e.position(), 100);
            }
        }
        Scheduler.repeat(6, 4, i -> {
            Element.ICE.ring(p.serverLevel(), center, 2.3 * (i + 1), 80);
            Element.ICE.burst(p.serverLevel(), center.add(0, 2, 0), 150, 6);
        });
        // shatter
        Scheduler.later(60, () -> {
            for (LivingEntity e : Combat.around(p, center, 14)) Combat.damage(p, e, Element.ICE, 10 * power, 0.25f, 0.8);
            CombatManager.sound(p, Element.ICE.impactSound(), 2f, 0.6f);
        });
    }

    // ---- LIGHTNING ----

    public static void visualBolt(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.moveTo(at.x, at.y, at.z);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        EffectEntity.spawn(level, ModEntities.THUNDER_PILLAR, at, 12);
    }

    private static void strikeAt(ServerPlayer p, Vec3 at, float damage, double radius) {
        visualBolt(p.serverLevel(), at);
        Element.LIGHTNING.burst(p.serverLevel(), at.add(0, 0.5, 0), 40, 0.8);
        for (LivingEntity e : Combat.around(p, at, radius)) {
            if (Combat.damage(p, e, Element.LIGHTNING, damage, 0.15f, 0.3)) slow(e, 20, 4);
        }
    }

    private static void thunderBolt(ServerPlayer p, float power) {
        strikeAt(p, aimPoint(p, 28), 10 * power, 2.5);
    }

    private static void flashStep(ServerPlayer p, float power) {
        ServerLevel level = p.serverLevel();
        Vec3 start = p.position();
        Vec3 look = p.getLookAngle();
        Vec3 best = start;
        for (double d = 0.5; d <= 9; d += 0.5) {
            Vec3 next = start.add(look.scale(d));
            if (!level.noCollision(p, p.getBoundingBox().move(next.subtract(start)))) break;
            best = next;
        }
        p.teleportTo(best.x, best.y, best.z);
        p.resetFallDistance();
        Element.LIGHTNING.line(level, start.add(0, 1, 0), best.add(0, 1, 0), 0.25);
        Set<LivingEntity> hit = new HashSet<>();
        Vec3 path = best.subtract(start);
        for (int i = 0; i <= 8; i++) {
            for (LivingEntity e : Combat.around(p, start.add(path.scale(i / 8.0)).add(0, 1, 0), 1.6)) {
                if (hit.add(e)) Combat.damage(p, e, Element.LIGHTNING, 6 * power, 0.2f, 0.2);
            }
        }
    }

    private static void chainLightning(ServerPlayer p, float power) {
        LivingEntity current = CombatManager.target(p);
        if (current == null) current = Combat.cone(p, 16, 0.8).stream().findFirst().orElse(null);
        if (current == null) return;
        Vec3 from = p.getEyePosition().subtract(0, 0.4, 0);
        float damage = 9 * power;
        Set<LivingEntity> done = new HashSet<>();
        for (int jump = 0; jump < 6 && current != null; jump++) {
            Vec3 to = current.getBoundingBox().getCenter();
            Element.LIGHTNING.line(p.serverLevel(), from, to, 0.18);
            Combat.damage(p, current, Element.LIGHTNING, damage, 0.1f, 0.1);
            done.add(current);
            from = to;
            damage *= 0.82f;
            final Vec3 origin = to;
            current = Combat.around(p, origin, 7).stream().filter(e -> !done.contains(e))
                    .min((a, b) -> Double.compare(a.position().distanceTo(origin), b.position().distanceTo(origin)))
                    .orElse(null);
        }
    }

    private static void thunderGod(ServerPlayer p, float power) {
        circle(p, Element.LIGHTNING, p.position(), 60, true);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 2));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
        Scheduler.repeat(20, 10, i -> {
            if (!p.isAlive()) return;
            Element.LIGHTNING.burst(p.serverLevel(), p.position().add(0, 1, 0), 30, 0.7);
            List<LivingEntity> near = Combat.around(p, p.position(), 14);
            if (!near.isEmpty()) strikeAt(p, near.get(p.getRandom().nextInt(near.size())).position(), 9 * power, 2);
        });
    }

    // ---- NATURE ----

    private static void vineStrike(ServerPlayer p, float power) {
        Vec3 flat = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z).normalize();
        Vec3 start = p.position();
        Set<LivingEntity> hit = new HashSet<>();
        Scheduler.repeat(8, 1, i -> {
            Vec3 at = start.add(flat.scale(1.2 + i * 1.1));
            EffectEntity.spawn(p.serverLevel(), ModEntities.VINE, at, 25);
            Element.NATURE.burst(p.serverLevel(), at.add(0, 0.5, 0), 8, 0.3);
            for (LivingEntity e : Combat.around(p, at.add(0, 0.8, 0), 1.6)) {
                if (hit.add(e) && Combat.damage(p, e, Element.NATURE, 8 * power, 0.1f, 0)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5, 0));
                    e.hurtMarked = true;
                }
            }
        });
    }

    private static void rootTrap(ServerPlayer p, float power) {
        Vec3 at = aimPoint(p, 20);
        circle(p, Element.NATURE, at, 100, false);
        for (LivingEntity e : Combat.around(p, at, 5)) {
            slow(e, 100, 6);
            EffectEntity.spawn(p.serverLevel(), ModEntities.VINE, e.position(), 100);
        }
        Scheduler.repeat(5, 20, i -> Combat.around(p, at, 5).forEach(e ->
                Combat.damage(p, e, Element.NATURE, 2.5f * power, 0.05f, 0)));
    }

    private static void natureShield(ServerPlayer p, float power) {
        circle(p, Element.NATURE, p.position(), 40, false);
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, Math.round(2 * power)));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
        Scheduler.repeat(32, 5, i -> {
            for (int k = 0; k < 3; k++) {
                double a = i * 0.5 + k * Math.PI * 2 / 3;
                Element.NATURE.burst(p.serverLevel(), p.position().add(Math.cos(a) * 1.3, 1 + Math.sin(i * 0.3) * 0.5, Math.sin(a) * 1.3), 2, 0.02);
            }
        });
    }

    private static void gaia(ServerPlayer p, float power) {
        Vec3 center = p.position();
        circle(p, Element.NATURE, center, 100, true);
        for (ServerPlayer ally : p.serverLevel().players()) {
            if (ally.distanceTo(p) <= 14 && (ally == p || p.isAlliedTo(ally) || !p.canHarmPlayer(ally))) {
                ally.heal(12 * power);
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0));
            }
        }
        Scheduler.repeat(4, 10, wave -> {
            double radius = 3 + wave * 3;
            for (int i = 0; i < 8 + wave * 4; i++) {
                double a = Math.PI * 2 * i / (8 + wave * 4);
                EffectEntity.spawn(p.serverLevel(), ModEntities.VINE, center.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), 30);
            }
            Element.NATURE.ring(p.serverLevel(), center, radius, 70);
            for (LivingEntity e : Combat.around(p, center, radius + 1)) {
                if (Combat.damage(p, e, Element.NATURE, 9 * power, 0.15f, 0.6)) slow(e, 60, 2);
            }
        });
    }
}
