package com.elementalpower.progression;

import com.elementalpower.data.ModAttachments;
import com.elementalpower.data.PlayerData;
import com.elementalpower.elements.Element;
import com.elementalpower.network.FxPayload;
import com.elementalpower.network.ServerNetworking;
import com.elementalpower.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

public final class Progression {
    public static final int MAX_LEVEL = 30;
    public static final int MAX_SKILL_LEVEL = 5;
    public static final int[] UNLOCK_AT = {1, 3, 6, 10};

    public static int xpForNext(int level) {
        return 40 + level * 20;
    }

    public static void select(ServerPlayer player, Element element) {
        if (element == null) return;
        PlayerData data = ModAttachments.get(player);
        boolean first = true;
        for (boolean u : data.unlocked) if (u) first = false;
        if (!data.unlocked[element.ordinal()]) {
            if (!first) {
                player.displayClientMessage(Component.literal("Locked. Use a " + element.id + " core to unlock it."), true);
                return;
            }
            unlock(player, element);
        }
        data.selected = element.ordinal();
    }

    public static void unlock(ServerPlayer player, Element element) {
        PlayerData data = ModAttachments.get(player);
        data.unlocked[element.ordinal()] = true;
        data.skill[element.ordinal()][0] = Math.max(1, data.skill[element.ordinal()][0]);
        data.selected = element.ordinal();
        refreshSkills(player, element);
        celebrate(player, element, "awakening");
        grant(player, Achievement.FIRST_ELEMENT);
        if (data.unlocked[0] && data.unlocked[1] && data.unlocked[2] && data.unlocked[3]) grant(player, Achievement.ALL_ELEMENTS);
    }

    public static void celebrate(ServerPlayer player, Element element, String animation) {
        ServerNetworking.animate(player, animation);
        ServerNetworking.fx(player, FxPayload.FLASH, element.color, 20, 0.6f);
        element.ring(player.serverLevel(), player.position(), 1.8, 32);
        element.burst(player.serverLevel(), player.position().add(0, 1, 0), 60, 0.8);
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.AWAKEN, SoundSource.PLAYERS, 1f, 1f);
    }

    private static void refreshSkills(ServerPlayer player, Element element) {
        PlayerData data = ModAttachments.get(player);
        int e = element.ordinal();
        for (int slot = 0; slot < 4; slot++) {
            boolean allowed = data.level[e] >= UNLOCK_AT[slot] && (slot < 3 || data.awakened[e]);
            if (allowed && data.skill[e][slot] == 0) {
                data.skill[e][slot] = 1;
                player.displayClientMessage(Component.literal("Skill unlocked: slot " + (slot + 1)).withStyle(ChatFormatting.AQUA), false);
            }
        }
    }

    public static void awaken(ServerPlayer player, Element element) {
        PlayerData data = ModAttachments.get(player);
        data.awakened[element.ordinal()] = true;
        data.ultimate = 100;
        refreshSkills(player, element);
        celebrate(player, element, "awakening");
    }

    public static void addXp(ServerPlayer player, Element element, int amount) {
        PlayerData data = ModAttachments.get(player);
        int e = element.ordinal();
        if (!data.unlocked[e] || data.level[e] >= MAX_LEVEL) return;
        data.xp[e] += amount;
        while (data.level[e] < MAX_LEVEL && data.xp[e] >= xpForNext(data.level[e])) {
            data.xp[e] -= xpForNext(data.level[e]);
            data.level[e]++;
            data.points[e]++;
            player.displayClientMessage(Component.literal(element.name() + " level " + data.level[e]).withStyle(ChatFormatting.GOLD), false);
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.LEVEL_UP, SoundSource.PLAYERS, 1f, 1f);
            refreshSkills(player, element);
        }
        if (data.level[e] >= 10) grant(player, Achievement.LEVEL_10);
        if (Rank.of(data) == Rank.ELEMENTAL_GOD) grant(player, Achievement.ELEMENTAL_GOD);
    }

    public static void onKill(ServerPlayer player, LivingEntity victim) {
        PlayerData data = ModAttachments.get(player);
        Element element = data.element();
        if (element == null) return;
        data.mastery[element.ordinal()]++;
        addXp(player, element, 5 + (int) (victim.getMaxHealth() / 2));
    }

    public static void upgradeSkill(ServerPlayer player, int slot) {
        PlayerData data = ModAttachments.get(player);
        if (data.selected < 0 || slot < 0 || slot > 3) return;
        int e = data.selected;
        if (data.points[e] <= 0 || data.skill[e][slot] <= 0 || data.skill[e][slot] >= MAX_SKILL_LEVEL) return;
        data.points[e]--;
        data.skill[e][slot]++;
    }

    public static void grant(ServerPlayer player, Achievement achievement) {
        if (ModAttachments.get(player).achievements.add(achievement.name())) {
            player.displayClientMessage(Component.literal("★ Achievement: " + achievement.title).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            player.serverLevel().playSound(null, player.blockPosition(), ModSounds.LEVEL_UP, SoundSource.PLAYERS, 0.8f, 1.4f);
        }
    }
}
