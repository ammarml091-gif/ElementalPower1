package com.elementalpower.bosses;

import com.elementalpower.combat.Scheduler;
import com.elementalpower.elements.Element;
import com.elementalpower.entities.EffectEntity;
import com.elementalpower.progression.Achievement;
import com.elementalpower.progression.Progression;
import com.elementalpower.registry.ModEntities;
import com.elementalpower.registry.ModItems;
import com.elementalpower.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Shared boss logic: three phases, telegraphed attack patterns, boss bar, rewards for every participant. */
public abstract class ElementalBoss extends Monster implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar;
    private final Set<UUID> participants = new HashSet<>();
    private int phase = 1;
    private int attackTimer = 80;
    private int lastPattern = -1;
    private int shieldTicks;

    protected ElementalBoss(EntityType<? extends ElementalBoss> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        this.bar = new ServerBossEvent(getDisplayName(), color, BossEvent.BossBarOverlay.NOTCHED_10);
        this.xpReward = 200;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes(double health, double damage, double speed) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.2);
    }

    public abstract Element element();

    protected abstract Achievement achievement();

    protected abstract int patternCount(int phase);

    protected abstract void attack(ServerLevel level, int pattern, List<ServerPlayer> players, int phase);

    public int phase() {
        return phase;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, net.minecraft.world.entity.Entity target) {
        triggerAnim("action", "attack");
        return super.doHurtTarget(level, target);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        bar.setProgress(getHealth() / getMaxHealth());
        if (shieldTicks > 0) shieldTicks--;

        int wanted = getHealth() > getMaxHealth() * 0.66f ? 1 : getHealth() > getMaxHealth() * 0.33f ? 2 : 3;
        if (wanted > phase) {
            phase = wanted;
            shieldTicks = 50;
            attackTimer = 60;
            triggerAnim("action", "awaken");
            roar(level, 2f);
            EffectEntity.spawn(level, ModEntities.GRAND_CIRCLES[element().ordinal()], position(), 50);
            element().burst(level, position().add(0, 2, 0), 150, 2);
            bar.setName(Component.empty().append(getDisplayName()).append(" - Phase " + phase));
        }

        List<ServerPlayer> players = level.players().stream()
                .filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceTo(this) < 32).toList();
        if (players.isEmpty() || --attackTimer > 0) return;
        attackTimer = 110 - phase * 20;
        int count = patternCount(phase);
        int pattern = random.nextInt(count);
        if (pattern == lastPattern) pattern = (pattern + 1) % count;
        lastPattern = pattern;
        triggerAnim("action", "special");
        roar(level, 0.8f);
        attack(level, pattern, players, phase);
    }

    protected void roar(ServerLevel level, float volume) {
        level.playSound(null, blockPosition(), ModSounds.BOSS_ROAR[element().ordinal()], SoundSource.HOSTILE, volume, 1f);
    }

    /** Shows a magic circle, then hits every player still inside it, giving time to dodge. */
    protected void telegraphedStrike(ServerLevel level, Vec3 at, double radius, float damage, int delay, Runnable visual) {
        EffectEntity.spawn(level, ModEntities.CIRCLES[element().ordinal()], at.add(0, 0.05, 0), delay + 10);
        element().ring(level, at, radius, 40);
        Scheduler.later(delay, () -> {
            if (!isAlive()) return;
            visual.run();
            hurtArea(level, at, radius, damage, 0.8);
        });
    }

    protected void hurtArea(ServerLevel level, Vec3 at, double radius, float damage, double knockback) {
        element().burst(level, at.add(0, 0.5, 0), 40, radius * 0.4);
        level.playSound(null, net.minecraft.core.BlockPos.containing(at), element().impactSound(), SoundSource.HOSTILE, 1f, 0.9f);
        for (ServerPlayer p : level.players()) {
            if (p.isCreative() || p.isSpectator() || p.position().distanceTo(at) > radius) continue;
            if (p.hurtServer(level, level.damageSources().mobAttack(this), damage) && knockback > 0) {
                p.knockback(knockback, at.x - p.getX(), at.z - p.getZ());
                p.hurtMarked = true;
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (shieldTicks > 0) return false;
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer p) {
            participants.add(p.getUUID());
            if (amount >= 8) triggerAnim("action", "hurt");
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.playSound(null, blockPosition(), ModSounds.BOSS_DEATH, SoundSource.HOSTILE, 3f, 1f);
            for (UUID id : participants) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p == null) continue;
                Progression.grant(p, achievement());
                Progression.addXp(p, element(), 250);
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel level) {
            if (deathTime % 5 == 0) element().burst(level, position().add(0, 1.5, 0), 30, 1.2);
            if (deathTime >= 50 && !isRemoved()) {
                level.broadcastEntityEvent(this, (byte) 60);
                remove(RemovalReason.KILLED);
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        int e = element().ordinal();
        spawnAtLocation(level, new ItemStack(ModItems.CORES[e], 1 + Math.max(0, participants.size() - 1)));
        spawnAtLocation(level, new ItemStack(ModItems.SHARDS[e], 8 + random.nextInt(9)));
        if (random.nextFloat() < 0.35f) spawnAtLocation(level, new ItemStack(ModItems.WEAPONS[e]));
        if (random.nextFloat() < 0.5f) spawnAtLocation(level, new ItemStack(ModItems.ARMOR[e][random.nextInt(4)]));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.BOSS_HURT;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("phase", phase);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        phase = Math.max(1, tag.getInt("phase"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, state -> {
            if (isDeadOrDying()) return state.setAndContinue(DEATH);
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "action", 3, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().thenPlay("attack"))
                .triggerableAnim("special", RawAnimation.begin().thenPlay("special"))
                .triggerableAnim("hurt", RawAnimation.begin().thenPlay("hurt"))
                .triggerableAnim("awaken", RawAnimation.begin().thenPlay("awaken")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
