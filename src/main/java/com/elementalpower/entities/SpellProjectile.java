package com.elementalpower.entities;

import com.elementalpower.combat.Combat;
import com.elementalpower.elements.Element;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server-simulated spell. Cast by players or bosses. */
public class SpellProjectile extends EffectEntity {
    private LivingEntity owner;
    private Element element = Element.FIRE;
    private Vec3 velocity = Vec3.ZERO;
    private float damage;
    private double radius;

    public SpellProjectile(EntityType<? extends SpellProjectile> type, Level level) {
        super(type, level);
    }

    public static void launch(LivingEntity owner, EntityType<SpellProjectile> type, Element element,
                              Vec3 direction, double speed, float damage, double radius) {
        SpellProjectile p = new SpellProjectile(type, owner.level());
        p.owner = owner;
        p.element = element;
        p.velocity = direction.normalize().scale(speed);
        p.damage = damage;
        p.radius = radius;
        p.lifetime = 50;
        p.setPos(owner.getEyePosition().add(direction.normalize().scale(1.2)).subtract(0, 0.3, 0));
        owner.level().addFreshEntity(p);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(velocity);
        HitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();

        AABB swept = new AABB(from, to).inflate(0.6);
        boolean hitEntity = !level.getEntitiesOfClass(LivingEntity.class, swept, this::canHit).isEmpty();
        setPos(to);
        level.sendParticles(new DustParticleOptions(element.color, 1.2f), to.x, to.y, to.z, 4, 0.1, 0.1, 0.1, 0);
        level.sendParticles(element.particle(), from.x, from.y, from.z, 2, 0.05, 0.05, 0.05, 0.01);
        if (hitEntity || block.getType() != HitResult.Type.MISS) explode(level);
    }

    private boolean canHit(LivingEntity e) {
        if (owner instanceof ServerPlayer player) return Combat.isEnemy(player, e);
        return e instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    private void explode(ServerLevel level) {
        element.burst(level, position(), 40, radius * 0.4);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, blockPosition(), element.impactSound(), SoundSource.HOSTILE, 1f, 1f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), this::canHit)) {
            boolean hurt = owner instanceof ServerPlayer player
                    ? Combat.damage(player, e, element, damage, 0.1f, 0.4)
                    : e.hurtServer(level, level.damageSources().mobProjectile(this, owner), damage);
            if (!hurt) continue;
            if (element == Element.FIRE) e.igniteForSeconds(4);
            if (element == Element.ICE) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
        }
        discard();
    }
}
