package com.elementalpower.network;

import com.elementalpower.ElementalPowerMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Screen effects (shake, flash, cinematic bars, combo counter). */
public record FxPayload(int kind, int color, int ticks, float strength) implements CustomPacketPayload {
    public static final int SHAKE = 0, FLASH = 1, CINEMATIC = 2, COMBO = 3, ELEMENT_MENU = 4;

    public static final Type<FxPayload> TYPE = new Type<>(ElementalPowerMod.id("fx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FxPayload> CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeVarInt(p.kind); buf.writeInt(p.color); buf.writeVarInt(p.ticks); buf.writeFloat(p.strength); },
            buf -> new FxPayload(buf.readVarInt(), buf.readInt(), buf.readVarInt(), buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
