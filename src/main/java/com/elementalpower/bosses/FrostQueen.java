package com.elementalpower.bosses;

import com.elementalpower.combat.Scheduler;
import com.elementalpower.elements.Element;
import com.elementalpower.entities.EffectEntity;
import com.elementalpower.entities.SpellProjectile;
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

public class FrostQueen extends ElementalBoss {
    public FrostQueen(EntityType<? extends FrostQueen> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE);
    }

    @Override
    public Element element() {
        return Element.ICE;
    }

    @Override
    protected Achievement achievement() {
        return Achievement.FROST_QUEEN;
    }

    @Override
    protected int patternCount(int phase) {
        return phase == 1 ? 2 : phase == 2 ? 3 : 4;
    }

    @Override
    protected void attack(ServerLevel level, int pattern, List<ServerPlayer> players, int phase) {
        switch (pattern) {
            case 0 -> { // shard fan at every player
                for (ServerPlayer p : players) {
                    Vec3 dir = p.getEyePosition().subtract(getEyePosition());
                    for (int i = -phase; i <= phase; i++) {
                        SpellProjectile.launch(this, ModEntities.ICE_SHARD, Element.ICE, dir.yRot(i * 0.18f), 1.2, 6, 1.0);
                    }
                }
            }
            case 1 -> { // spikes under players
                for (ServerPlayer p : players) {
                    Vec3 at = p.position();
                    telegraphedStrike(level, at, 2.5, 11, 22, () -> EffectEntity.spawn(level, ModEntities.ICE_SPIKE, at, 30));
                }
            }
            case 2 -> { // blink away and freeze nova
                double a = random.nextDouble() * Math.PI * 2;
                Vec3 to = position().add(Math.cos(a) * 6, 0, Math.sin(a) * 6);
                randomTeleport(to.x, to.y, to.z, false);
                telegraphedStrike(level, position(), 7, 9, 25, () -> {
                    for (ServerPlayer p : players) {
                        if (p.distanceTo(this) <= 7) {
                            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
                            p.setTicksFrozen(240);
                        }
                    }
                });
            }
            default -> Scheduler.repeat(12, 6, i -> { // blizzard
                ServerPlayer p = players.get(i % players.size());
                Vec3 at = p.position().add(random.nextGaussian() * 3, 0, random.nextGaussian() * 3);
                telegraphedStrike(level, at, 2, 8, 18, () -> EffectEntity.spawn(level, ModEntities.ICE_SPIKE, at, 20));
            });
        }
    }
}
