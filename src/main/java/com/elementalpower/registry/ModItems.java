package com.elementalpower.registry;

import com.elementalpower.ElementalPowerMod;
import com.elementalpower.armor.ModArmor;
import com.elementalpower.elements.Element;
import com.elementalpower.items.ElementalCoreItem;
import com.elementalpower.weapons.ElementalWeaponItem;
import com.elementalpower.weapons.WeaponType;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModItems {
    public static final List<Item> ALL = new ArrayList<>();
    public static final Item[] CORES = new Item[4];
    public static final Item[] SHARDS = new Item[4];
    public static final Item[] WEAPONS = new Item[4];
    public static final Item[][] ARMOR = new Item[4][4];
    public static final Item[] ALTARS = new Item[4];

    public static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ElementalPowerMod.id(name));
        Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
        ALL.add(item);
        return item;
    }

    public static void init() {
        for (Element e : Element.values()) {
            int i = e.ordinal();
            CORES[i] = register(e.id + "_core", p -> new ElementalCoreItem(e, p), new Item.Properties().stacksTo(16));
            SHARDS[i] = register(e.id + "_shard", Item::new, new Item.Properties());
        }
        for (WeaponType type : WeaponType.values()) {
            WEAPONS[type.element.ordinal()] = register(type.id, p -> new ElementalWeaponItem(type, p),
                    new Item.Properties().stacksTo(1).fireResistant());
        }
        for (Element e : Element.values()) {
            ARMOR[e.ordinal()] = ModArmor.registerSet(e);
            register(e.id + "_ore", p -> new BlockItem(ModBlocks.ORES[e.ordinal()], p),
                    new Item.Properties().useBlockDescriptionPrefix());
            ALTARS[e.ordinal()] = register(e.id + "_altar", p -> new BlockItem(ModBlocks.ALTARS[e.ordinal()], p),
                    new Item.Properties().useBlockDescriptionPrefix());
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ElementalPowerMod.id("main"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.elementalpower"))
                .icon(() -> new ItemStack(CORES[0]))
                .displayItems((params, output) -> ALL.forEach(output::accept))
                .build());
    }
}
