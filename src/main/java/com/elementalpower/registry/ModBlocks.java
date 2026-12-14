package com.elementalpower.registry;

import com.elementalpower.ElementalPowerMod;
import com.elementalpower.elements.Element;
import com.elementalpower.world.BossAltarBlock;
import com.elementalpower.world.ElementalOreBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

public final class ModBlocks {
    public static final Block[] ORES = new Block[4];
    public static final Block[] ALTARS = new Block[4];

    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ElementalPowerMod.id(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
    }

    public static void init() {
        for (Element element : Element.values()) {
            ORES[element.ordinal()] = register(element.id + "_ore", p -> new ElementalOreBlock(element, p),
                    BlockBehaviour.Properties.of().strength(2f, 4f)
                            .sound(SoundType.STONE).lightLevel(s -> 7));
            ALTARS[element.ordinal()] = register(element.id + "_altar", p -> new BossAltarBlock(element, p),
                    BlockBehaviour.Properties.of().strength(30f, 1200f).sound(SoundType.STONE).lightLevel(s -> 12));
        }
    }
}
