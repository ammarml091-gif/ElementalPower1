package com.elementalpower.network;

import com.elementalpower.abilities.AbilityManager;
import com.elementalpower.combat.CombatManager;
import com.elementalpower.data.ModAttachments;
import com.elementalpower.data.PlayerData;
import com.elementalpower.elements.Element;
import com.elementalpower.items.Forge;
import com.elementalpower.progression.Progression;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class ServerNetworking {
    public static void init() {
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayload.TYPE, SyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AnimPayload.TYPE, AnimPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(FxPayload.TYPE, FxPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(AuraPayload.TYPE, AuraPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
                (payload, context) -> handle(context.player(), payload.action(), payload.arg()));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            sync(player);
            if (ModAttachments.get(player).selected < 0) fx(player, FxPayload.ELEMENT_MENU, 0, 1, 0);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CombatManager.forget(handler.player));
    }

    private static void handle(ServerPlayer player, int action, int arg) {
        if (!player.isAlive() || player.isSpectator()) return;
        PlayerData data = ModAttachments.get(player);
        switch (action) {
            case ActionPayload.SELECT -> Progression.select(player, Element.byIndex(arg));
            case ActionPayload.LIGHT -> CombatManager.lightAttack(player);
            case ActionPayload.HEAVY -> CombatManager.heavyAttack(player);
            case ActionPayload.SKILL -> AbilityManager.cast(player, arg);
            case ActionPayload.DASH -> CombatManager.dash(player);
            case ActionPayload.STANCE -> CombatManager.toggleStance(player);
            case ActionPayload.TARGET -> CombatManager.toggleTarget(player);
            case ActionPayload.UPGRADE_SKILL -> Progression.upgradeSkill(player, arg);
            case ActionPayload.FORGE -> Forge.craft(player, arg);
            case ActionPayload.UPGRADE_WEAPON -> Forge.upgradeWeapon(player);
            default -> { return; }
        }
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        ServerPlayNetworking.send(player, new SyncPayload(ModAttachments.get(player).toTag(),
                player.server.overworld().getGameTime(), CombatManager.targetId(player)));
    }

    /** Plays a named keyframe animation for this entity on every client that can see it. */
    public static void animate(Entity entity, String animation) {
        AnimPayload payload = new AnimPayload(entity.getId(), animation);
        for (ServerPlayer viewer : PlayerLookup.tracking(entity)) ServerPlayNetworking.send(viewer, payload);
        if (entity instanceof ServerPlayer self) ServerPlayNetworking.send(self, payload);
    }

    public static void aura(ServerPlayer player, int armorElement) {
        PlayerData d = ModAttachments.get(player);
        AuraPayload payload = new AuraPayload(player.getId(), d.selected, d.stance, armorElement);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) ServerPlayNetworking.send(viewer, payload);
        ServerPlayNetworking.send(player, payload);
    }

    public static void fx(ServerPlayer player, int kind, int color, int ticks, float strength) {
        ServerPlayNetworking.send(player, new FxPayload(kind, color, ticks, strength));
    }
}
