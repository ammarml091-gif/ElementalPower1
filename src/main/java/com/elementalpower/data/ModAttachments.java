package com.elementalpower.data;

import com.elementalpower.ElementalPowerMod;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.player.Player;

public final class ModAttachments {
    public static final AttachmentType<PlayerData> PLAYER = AttachmentRegistry.create(
            ElementalPowerMod.id("player_data"),
            b -> b.persistent(PlayerData.CODEC).copyOnDeath().initializer(PlayerData::new));

    /** Marks chunks that already went through structure/ore generation. */
    public static final AttachmentType<Boolean> CHUNK_GENERATED = AttachmentRegistry.create(
            ElementalPowerMod.id("chunk_generated"), b -> b.persistent(Codec.BOOL));

    public static PlayerData get(Player player) {
        return player.getAttachedOrCreate(PLAYER);
    }

    public static void init() {
    }
}
