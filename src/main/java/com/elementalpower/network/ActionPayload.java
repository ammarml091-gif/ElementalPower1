package com.elementalpower.network;

import com.elementalpower.ElementalPowerMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server intent. The server validates everything; the client never sends damage or targets. */
public record ActionPayload(int action, int arg) implements CustomPacketPayload {
    public static final int SELECT = 0, LIGHT = 1, HEAVY = 2, SKILL = 3, DASH = 4, STANCE = 5,
            TARGET = 6, UPGRADE_SKILL = 7, FORGE = 8, UPGRADE_WEAPON = 9;

    public static final Type<ActionPayload> TYPE = new Type<>(ElementalPowerMod.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeVarInt(p.action); buf.writeVarInt(p.arg); },
            buf -> new ActionPayload(buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
