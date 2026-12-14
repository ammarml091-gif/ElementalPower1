package com.elementalpower.network;

import com.elementalpower.ElementalPowerMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SyncPayload(CompoundTag data, long serverTime, int targetId) implements CustomPacketPayload {
    public static final Type<SyncPayload> TYPE = new Type<>(ElementalPowerMod.id("sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeNbt(p.data); buf.writeLong(p.serverTime); buf.writeInt(p.targetId); },
            buf -> new SyncPayload(buf.readNbt(), buf.readLong(), buf.readInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
