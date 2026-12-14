package com.elementalpower.items;

import com.elementalpower.data.ModAttachments;
import com.elementalpower.data.PlayerData;
import com.elementalpower.elements.Element;
import com.elementalpower.network.ServerNetworking;
import com.elementalpower.progression.Progression;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Unlocks an element, then awakens its ultimate (level 10+), otherwise grants XP. */
public class ElementalCoreItem extends Item {
    private final Element element;

    public ElementalCoreItem(Element element, Properties properties) {
        super(properties);
        this.element = element;
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (user instanceof ServerPlayer player) {
            PlayerData data = ModAttachments.get(player);
            int e = element.ordinal();
            if (!data.unlocked[e]) {
                Progression.unlock(player, element);
            } else if (!data.awakened[e] && data.level[e] >= Progression.UNLOCK_AT[3]) {
                Progression.awaken(player, element);
            } else if (data.level[e] < Progression.MAX_LEVEL) {
                Progression.addXp(player, element, 60);
                element.burst(player.serverLevel(), player.position().add(0, 1, 0), 30, 0.5);
            } else {
                return InteractionResult.FAIL;
            }
            player.getItemInHand(hand).consume(1, player);
            ServerNetworking.sync(player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Use: unlock element / awaken ultimate (Lv 10) / +60 XP").withStyle(ChatFormatting.GRAY));
    }
}
