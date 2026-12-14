package com.elementalpower.bosses;

import com.elementalpower.abilities.Abilities;
import com.elementalpower.combat.Scheduler;
import com.elementalpower.elements.Element;
import com.elementalpower.progression.Achievement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Walks in phase 1, takes to the air from phase 2. */
public class ThunderDragon extends ElementalBoss {
    public ThunderDragon(EntityType<? extends ThunderDragon> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
    }

    @Override
    public Element element() {
        return Element.LIGHTNING;
    }

    @Override
    protected Achievement achievement() {
        return Achievement.THUNDER_DRAGON;
    }

    @Override
    protected int patternCount(int phase) {
        return phase == 3 ? 4 : 3;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        setNoGravity(phase() >= 2);
        LivingEntity target = getTarget();
        if (phase() >= 2 && target != null) {
            Vec3 goal = target.position().add(0, 3 + Math.sin(tickCount * 0.05) * 1.5, 0);
            Vec3 delta = goal.subtract(position());
            Vec3 push = delta.length() > 4 ? delta.normalize().scale(0.05) : Vec3.ZERO;
            setDeltaMovement(getDeltaMovement().scale(0.9).add(push));
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void attack(ServerLevel level, int pattern, List<ServerPlayer> players, int phase) {
        ServerPlayer victim = players.get(random.nextInt(players.size()));
        switch (pattern) {
            case 0 -> { // bolts on every player
                for (ServerPlayer p : players) {
                    Vec3 at = p.position();
                    telegraphedStrike(level, at, 2.5, 12, 20, () -> Abilities.visualBolt(level, at));
                }
            }
            case 1 -> { // breath
                Vec3 from = position().add(0, 2, 0);
                Vec3 dir = victim.position().add(0, 1, 0).subtract(from).normalize();
                Element.LIGHTNING.line(level, from, from.add(dir.scale(16)), 0.05);
                Scheduler.later(15, () -> {
                    if (!isAlive()) return;
                    for (int d = 2; d <= 16; d += 2) {
                        Vec3 at = from.add(dir.scale(d));
                        hurtArea(level, at, 2.2, 10, 0.5);
                    }
                    Element.LIGHTNING.line(level, from, from.add(dir.scale(16)), 0.5);
                });
            }
            case 2 -> { // dive
                Vec3 dir = victim.position().subtract(position()).normalize();
                Scheduler.later(12, () -> {
                    if (!isAlive()) return;
                    setDeltaMovement(dir.scale(2.0));
                    Scheduler.repeat(10, 1, i -> hurtArea(level, position(), 3, 7, 1.0));
                });
            }
            default -> Scheduler.repeat(14, 4, i -> { // storm
                Vec3 at = victim.position().add(random.nextGaussian() * 5, 0, random.nextGaussian() * 5);
                telegraphedStrike(level, at, 2, 10, 16, () -> Abilities.visualBolt(level, at));
            });
        }
    }
}
