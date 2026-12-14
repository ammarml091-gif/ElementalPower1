package com.elementalpower.network;

import com.elementalpower.ElementalPowerMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AuraPayload(int entityId, int element, boolean stance, int armorElement) implements CustomPacketPayload {
    public static final Type<AuraPayload> TYPE = new Type<>(ElementalPowerMod.id("aura"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AuraPayload> CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeInt(p.entityId); buf.writeInt(p.element); buf.writeBoolean(p.stance); buf.writeInt(p.armorElement); },
            buf -> new AuraPayload(buf.readInt(), buf.readInt(), buf.readBoolean(), buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
