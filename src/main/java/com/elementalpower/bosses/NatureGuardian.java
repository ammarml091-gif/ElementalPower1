package com.elementalpower.bosses;

import com.elementalpower.combat.Scheduler;
import com.elementalpower.elements.Element;
import com.elementalpower.entities.EffectEntity;
import com.elementalpower.progression.Achievement;
import com.elementalpower.registry.ModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class NatureGuardian extends ElementalBoss {
    public NatureGuardian(EntityType<? extends NatureGuardian> type, Level level) {
        super(type, level, BossEvent.BossBarColor.GREEN);
    }

    @Override
    public Element element() {
        return Element.NATURE;
    }

    @Override
    protected Achievement achievement() {
        return Achievement.NATURE_GUARDIAN;
    }

    @Override
    protected int patternCount(int phase) {
        return phase == 1 ? 3 : 4;
    }

    private void vine(ServerLevel level, Vec3 at, int delay) {
        telegraphedStrike(level, at, 1.6, 10, delay, () -> EffectEntity.spawn(level, ModEntities.VINE, at, 25));
    }

    @Override
    protected void attack(ServerLevel level, int pattern, List<ServerPlayer> players, int phase) {
        ServerPlayer victim = players.get(random.nextInt(players.size()));
        switch (pattern) {
            case 0 -> { // vine line
                Vec3 dir = victim.position().subtract(position()).multiply(1, 0, 1).normalize();
                for (int i = 2; i <= 14; i += 2) vine(level, position().add(dir.scale(i)), 10 + i);
            }
            case 1 -> { // root trap
                for (ServerPlayer p : players) {
                    Vec3 at = p.position();
                    telegraphedStrike(level, at, 3, 6, 24, () -> {
                        for (ServerPlayer q : players) {
                            if (q.position().distanceTo(at) <= 3) q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5));
                        }
                        EffectEntity.spawn(level, ModEntities.VINE, at, 60);
                    });
                }
            }
            case 2 -> telegraphedStrike(level, position(), 8, 15, 28, () -> { // earth pound
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8;
                    EffectEntity.spawn(level, ModEntities.VINE, position().add(Math.cos(a) * 6, 0, Math.sin(a) * 6), 25);
                }
            });
            default -> Scheduler.repeat(5, 12, i -> { // regrowth: interrupt it by dealing damage
                if (!isAlive() || hurtTime > 0) return;
                heal(getMaxHealth() * 0.012f * phase);
                Element.NATURE.burst(level, position().add(0, 2, 0), 40, 1.5);
            });
        }
    }
}
