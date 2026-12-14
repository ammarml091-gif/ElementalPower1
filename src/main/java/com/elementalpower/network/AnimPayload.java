package com.elementalpower.network;

import com.elementalpower.ElementalPowerMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AnimPayload(int entityId, String animation) implements CustomPacketPayload {
    public static final Type<AnimPayload> TYPE = new Type<>(ElementalPowerMod.id("anim"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AnimPayload> CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeInt(p.entityId); buf.writeUtf(p.animation); },
            buf -> new AnimPayload(buf.readInt(), buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
