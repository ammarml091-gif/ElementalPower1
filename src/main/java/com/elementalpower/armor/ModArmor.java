package com.elementalpower.armor;

import com.elementalpower.ElementalPowerMod;
import com.elementalpower.elements.Element;
import com.elementalpower.network.ServerNetworking;
import com.elementalpower.progression.Achievement;
import com.elementalpower.progression.Progression;
import com.elementalpower.registry.ModItems;
import com.elementalpower.registry.ModSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ModArmor {
    private static final ArmorType[] PIECES = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};
    private static final String[] NAMES = {"helmet", "chestplate", "leggings", "boots"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<UUID, Element> LAST = new ConcurrentHashMap<>();

    public static Item[] registerSet(Element element) {
        ArmorMaterial material = new ArmorMaterial(33,
                Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 8, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3, ArmorType.BODY, 11),
                18, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.5f, 0.05f,
                TagKey.create(Registries.ITEM, ElementalPowerMod.id("repairs_" + element.id + "_armor")),
                ResourceKey.create(EquipmentAssets.ROOT_ID, ElementalPowerMod.id(element.id)));
        Item[] set = new Item[4];
        for (int i = 0; i < 4; i++) {
            ArmorType type = PIECES[i];
            set[i] = ModItems.register(element.id + "_" + NAMES[i], p -> new ArmorItem(material, type, p),
                    new Item.Properties().fireResistant());
        }
        return set;
    }

    /** The element whose full set is worn, or null. */
    public static Element fullSet(Player player) {
        for (Element element : Element.values()) {
            boolean all = true;
            for (int i = 0; i < 4 && all; i++) {
                all = player.getItemBySlot(SLOTS[i]).is(ModItems.ARMOR[element.ordinal()][i]);
            }
            if (all) return element;
        }
        return null;
    }

    public static void tick(ServerPlayer player, Element set, int tick) {
        Element previous = set == null ? LAST.remove(player.getUUID()) : LAST.put(player.getUUID(), set);
        if (set == null) return;
        if (previous != set) {
            ServerNetworking.animate(player, "awakening");
            for (int i = 0; i < 3; i++) set.ring(player.serverLevel(), player.position().add(0, i * 0.8, 0), 1.2, 28);
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.AWAKEN, SoundSource.PLAYERS, 0.8f, 1.2f);
            Progression.grant(player, Achievement.FULL_ARMOR);
        }
        if (set == Element.ICE) player.setTicksFrozen(0);
        if (tick % 40 != 0) return;
        switch (set) {
            case FIRE -> effect(player, MobEffects.FIRE_RESISTANCE, 0);
            case ICE -> effect(player, MobEffects.DAMAGE_RESISTANCE, 0);
            case LIGHTNING -> {
                effect(player, MobEffects.MOVEMENT_SPEED, 1);
                effect(player, MobEffects.JUMP, 0);
            }
            case NATURE -> {
                if (tick % 80 == 0 && player.getHealth() < player.getMaxHealth()) player.heal(1);
            }
        }
    }

    private static void effect(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false, true));
    }
}
