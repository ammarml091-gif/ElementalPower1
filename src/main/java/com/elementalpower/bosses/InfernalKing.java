package com.elementalpower.bosses;

import com.elementalpower.combat.Scheduler;
import com.elementalpower.elements.Element;
import com.elementalpower.entities.SpellProjectile;
import com.elementalpower.progression.Achievement;
import com.elementalpower.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class InfernalKing extends ElementalBoss {
    public InfernalKing(EntityType<? extends InfernalKing> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
    }

    @Override
    public Element element() {
        return Element.FIRE;
    }

    @Override
    protected Achievement achievement() {
        return Achievement.INFERNAL_KING;
    }

    @Override
    protected int patternCount(int phase) {
        return phase == 3 ? 4 : 3;
    }

    @Override
    protected void attack(ServerLevel level, int pattern, List<ServerPlayer> players, int phase) {
        ServerPlayer victim = players.get(random.nextInt(players.size()));
        switch (pattern) {
            case 0 -> Scheduler.repeat(2 + phase, 6, i -> { // fireball volley
                if (isAlive()) SpellProjectile.launch(this, ModEntities.FIRE_ORB, Element.FIRE,
                        victim.getEyePosition().subtract(getEyePosition()), 1.1, 8, 2.5);
            });
            case 1 -> telegraphedStrike(level, position(), 7, 14, 25, () -> { // ground slam
                for (int r = 2; r <= 7; r++) Element.FIRE.ring(level, position(), r, r * 12);
            });
            case 2 -> { // charge
                Vec3 dir = victim.position().subtract(position()).normalize();
                Scheduler.later(12, () -> {
                    if (!isAlive()) return;
                    setDeltaMovement(dir.x * 2.2, 0.3, dir.z * 2.2);
                    Scheduler.repeat(10, 1, i -> hurtArea(level, position(), 2.5, 6, 1.2));
                });
            }
            default -> Scheduler.repeat(8, 5, i -> { // meteor rain
                Vec3 at = victim.position().add(random.nextGaussian() * 4, 0, random.nextGaussian() * 4);
                telegraphedStrike(level, at, 2.5, 12, 20, () ->
                        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0));
            });
        }
    }
}
