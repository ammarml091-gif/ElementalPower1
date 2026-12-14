package com.elementalpower.items;

import com.elementalpower.elements.Element;
import com.elementalpower.progression.Achievement;
import com.elementalpower.progression.Progression;
import com.elementalpower.registry.ModItems;
import com.elementalpower.registry.ModSounds;
import com.elementalpower.weapons.ElementalWeaponItem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** In-GUI crafting (no data-pack recipes). Recipe indices are shared by client and server. */
public final class Forge {
    public record Cost(Item item, int count) {}

    public record Recipe(Item result, List<Cost> costs) {}

    private static List<Recipe> recipes;

    public static List<Recipe> recipes() {
        if (recipes == null) {
            recipes = new ArrayList<>();
            int[] armorCost = {5, 8, 7, 4};
            for (Element e : Element.values()) {
                int i = e.ordinal();
                Item shard = ModItems.SHARDS[i];
                recipes.add(new Recipe(ModItems.CORES[i], List.of(new Cost(shard, 6), new Cost(Items.GOLD_INGOT, 2))));
                recipes.add(new Recipe(ModItems.WEAPONS[i], List.of(new Cost(shard, 10), new Cost(Items.IRON_INGOT, 3))));
                for (int piece = 0; piece < 4; piece++) {
                    recipes.add(new Recipe(ModItems.ARMOR[i][piece], List.of(new Cost(shard, armorCost[piece]), new Cost(Items.IRON_INGOT, 2))));
                }
                recipes.add(new Recipe(ModItems.ALTARS[i], List.of(new Cost(shard, 8), new Cost(ModItems.CORES[i], 1))));
            }
        }
        return recipes;
    }

    public static void init() {
        // Ordinary monsters sometimes drop shards so players can get started before finding a shrine.
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof Monster && source.getEntity() instanceof Player
                    && entity.getRandom().nextFloat() < 0.2f && entity.level() instanceof net.minecraft.server.level.ServerLevel level) {
                entity.spawnAtLocation(level, new ItemStack(ModItems.SHARDS[entity.getRandom().nextInt(4)]));
            }
        });
    }

    public static void craft(ServerPlayer player, int index) {
        if (index < 0 || index >= recipes().size()) return;
        Recipe recipe = recipes().get(index);
        if (!pay(player, recipe.costs())) return;
        ItemStack stack = new ItemStack(recipe.result());
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        ding(player);
    }

    public static List<Cost> upgradeCost(ItemStack stack) {
        if (!(stack.getItem() instanceof ElementalWeaponItem weapon)) return null;
        int level = ElementalWeaponItem.upgradeLevel(stack);
        if (level >= ElementalWeaponItem.MAX_UPGRADE) return null;
        int e = weapon.type.element.ordinal();
        List<Cost> costs = new ArrayList<>();
        costs.add(new Cost(ModItems.SHARDS[e], 4 * (level + 1)));
        if (level >= 3) costs.add(new Cost(ModItems.CORES[e], 1));
        return costs;
    }

    public static void upgradeWeapon(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        List<Cost> costs = upgradeCost(stack);
        if (costs == null || !pay(player, costs)) return;
        int level = ElementalWeaponItem.upgradeLevel(stack) + 1;
        ElementalWeaponItem.setUpgradeLevel(stack, level);
        if (level == ElementalWeaponItem.MAX_UPGRADE) Progression.grant(player, Achievement.MAX_WEAPON);
        ding(player);
    }

    public static int count(Player player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    public static boolean pay(ServerPlayer player, List<Cost> costs) {
        if (!player.isCreative()) {
            for (Cost c : costs) {
                if (count(player, c.item()) < c.count()) {
                    player.displayClientMessage(Component.literal("Missing materials"), true);
                    return false;
                }
            }
            for (Cost c : costs) {
                int left = c.count();
                for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
                    ItemStack s = player.getInventory().getItem(i);
                    if (s.is(c.item())) {
                        int take = Math.min(left, s.getCount());
                        s.shrink(take);
                        left -= take;
                    }
                }
            }
        }
        return true;
    }

    private static void ding(ServerPlayer player) {
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.LEVEL_UP, SoundSource.PLAYERS, 0.7f, 1.2f);
    }
}
