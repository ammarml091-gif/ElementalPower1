package com.elementalpower.weapons;

import com.elementalpower.combat.Combat;
import com.elementalpower.combat.CombatManager;
import com.elementalpower.elements.Element;
import com.elementalpower.entities.EffectEntity;
import com.elementalpower.network.ServerNetworking;
import com.elementalpower.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class ElementalWeaponItem extends Item {
    public static final int MAX_UPGRADE = 5;
    public final WeaponType type;

    public ElementalWeaponItem(WeaponType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public static int upgradeLevel(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("upgrade");
    }

    public static void setUpgradeLevel(ItemStack stack, int level) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt("upgrade", level);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public float damage(ItemStack stack) {
        return type.damage + upgradeLevel(stack) * 1.5f;
    }

    /** On-hit elemental effect. */
    public void onHit(ServerPlayer attacker, LivingEntity target, ItemStack stack, boolean heavy) {
        int bonus = upgradeLevel(stack) * 10;
        switch (type) {
            case FLAME_BLADE -> target.igniteForSeconds(heavy ? 6 : 3);
            case FROST_BLADE -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40 + bonus, heavy ? 3 : 1));
                target.setTicksFrozen(Math.max(target.getTicksFrozen(), 160));
            }
            case THUNDER_SPEAR -> {
                if (heavy || attacker.getRandom().nextFloat() < 0.2f) {
                    EffectEntity.spawn(attacker.serverLevel(), ModEntities.THUNDER_PILLAR, target.position(), 8);
                    Combat.damage(attacker, target, Element.LIGHTNING, 4 + bonus / 10f, 0, 0);
                }
            }
            case NATURE_STAFF -> attacker.heal(heavy ? 3 : 1);
        }
    }

    /** Right click: the weapon's special ability. */
    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (user instanceof ServerPlayer player) {
            user.getCooldowns().addCooldown(stack, 160 - upgradeLevel(stack) * 12);
            special(player, stack);
        }
        return InteractionResult.SUCCESS;
    }

    private void special(ServerPlayer p, ItemStack stack) {
        float power = damage(stack);
        Element element = type.element;
        CombatManager.sound(p, element.castSound(), 1f, 1.3f);
        switch (type) {
            case FLAME_BLADE -> {
                ServerNetworking.animate(p, "heavy");
                Vec3 look = p.getLookAngle();
                for (double d = 1; d <= 7; d += 0.7) element.burst(p.serverLevel(), p.getEyePosition().add(look.scale(d)), 10, d * 0.12);
                for (LivingEntity e : Combat.cone(p, 7, 0.75)) {
                    if (Combat.damage(p, e, element, power * 1.2f, 0.1f, 0.5)) e.igniteForSeconds(6);
                }
            }
            case FROST_BLADE -> {
                ServerNetworking.animate(p, "heavy");
                element.ring(p.serverLevel(), p.position(), 5, 60);
                for (LivingEntity e : Combat.around(p, p.position(), 5)) {
                    if (Combat.damage(p, e, element, power, 0.1f, 0.6)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
                        e.setTicksFrozen(240);
                        EffectEntity.spawn(p.serverLevel(), ModEntities.ICE_SPIKE, e.position(), 50);
                    }
                }
            }
            case THUNDER_SPEAR -> {
                ServerNetworking.animate(p, "spear_thrust");
                Vec3 look = p.getLookAngle();
                p.setDeltaMovement(look.x * 1.8, Math.max(0.2, look.y), look.z * 1.8);
                p.hurtMarked = true;
                CombatManager.invulnerable(p, 12);
                for (LivingEntity e : Combat.cone(p, 9, 0.85)) {
                    Combat.damage(p, e, element, power * 1.3f, 0.2f, 0.4);
                    EffectEntity.spawn(p.serverLevel(), ModEntities.THUNDER_PILLAR, e.position(), 10);
                }
            }
            case NATURE_STAFF -> {
                ServerNetworking.animate(p, "staff_cast");
                p.heal(6);
                EffectEntity.spawn(p.serverLevel(), ModEntities.CIRCLES[element.ordinal()], p.position(), 40);
                for (LivingEntity e : Combat.around(p, p.position(), 6)) {
                    if (Combat.damage(p, e, element, power, 0.05f, 0.8)) EffectEntity.spawn(p.serverLevel(), ModEntities.VINE, e.position(), 30);
                }
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Upgrade " + upgradeLevel(stack) + "/" + MAX_UPGRADE).withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal("Damage " + damage(stack) + "  Crit " + Math.round(type.crit * 100) + "%").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("Combat stance (Z): combo attacks. Right click: special.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
