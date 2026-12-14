package com.elementalpower.abilities;

import com.elementalpower.combat.CombatManager;
import com.elementalpower.combat.Scheduler;
import com.elementalpower.data.ModAttachments;
import com.elementalpower.data.PlayerData;
import com.elementalpower.elements.Element;
import com.elementalpower.network.FxPayload;
import com.elementalpower.network.ServerNetworking;
import com.elementalpower.progression.Achievement;
import com.elementalpower.progression.Progression;
import com.elementalpower.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class AbilityManager {

    public static void cast(ServerPlayer player, int slot) {
        PlayerData data = ModAttachments.get(player);
        Element element = data.element();
        if (element == null || slot < 0 || slot > 3) return;
        int e = element.ordinal();
        int skillLevel = data.skill[e][slot];
        if (skillLevel <= 0) {
            fail(player, slot == 3 ? "Ultimate needs level 10 and a second core" : "Skill unlocks at level " + Progression.UNLOCK_AT[slot]);
            return;
        }
        Ability ability = Abilities.get(element, slot);
        long now = player.server.overworld().getGameTime();
        if (now < data.cooldownEnd[e][slot]) return;
        boolean ultimate = slot == 3;
        if (ultimate && data.ultimate < 100) {
            fail(player, "Ultimate not charged");
            return;
        }
        if (data.energy < ability.energy()) {
            fail(player, "Not enough energy");
            return;
        }
        data.energy -= ability.energy();
        data.cooldownEnd[e][slot] = now + (long) (ability.cooldown() * (1 - 0.06f * (skillLevel - 1)));

        float power = 1 + 0.2f * (skillLevel - 1);
        ServerNetworking.animate(player, ability.animation());
        CombatManager.sound(player, element.castSound(), 1f, 1f);
        element.ring(player.serverLevel(), player.position(), 1.2, 20);
        if (ultimate) {
            data.ultimate = 0;
            CombatManager.invulnerable(player, 40);
            CombatManager.sound(player, ModSounds.ULTIMATE, 1.5f, 1f);
            for (ServerPlayer viewer : player.serverLevel().players()) {
                if (viewer.distanceTo(player) > 48) continue;
                ServerNetworking.fx(viewer, FxPayload.FLASH, element.color, 25, 0.5f);
                ServerNetworking.fx(viewer, FxPayload.SHAKE, 0, 50, 2.5f);
            }
            ServerNetworking.fx(player, FxPayload.CINEMATIC, element.color, 45, 1f);
            Progression.grant(player, Achievement.FIRST_ULTIMATE);
        }
        Progression.grant(player, Achievement.FIRST_SKILL);
        Progression.addXp(player, element, ultimate ? 12 : 3);
        Scheduler.later(ability.castDelay(), () -> {
            if (player.isAlive() && !player.hasDisconnected()) ability.effect().cast(player, power);
        });
    }

    private static void fail(ServerPlayer player, String message) {
        player.displayClientMessage(Component.literal(message), true);
    }
}
