package com.elementalpower.world;

import com.elementalpower.elements.Element;
import com.elementalpower.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.List;

public class ElementalOreBlock extends Block {
    private final Element element;

    public ElementalOreBlock(Element element, Properties properties) {
        super(properties);
        this.element = element;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(new ItemStack(ModItems.SHARDS[element.ordinal()], 1 + params.getLevel().getRandom().nextInt(3)));
    }
}
