package com.elementalpower.client;

import com.elementalpower.data.PlayerData;
import com.elementalpower.network.AuraPayload;
import com.elementalpower.network.FxPayload;
import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.Map;

/** The client's read-only mirror of server state plus purely visual timers. */
public final class ClientState {
    public static PlayerData data = new PlayerData();
    public static int targetId = -1;
    public static boolean openElementMenu;
    public static final Map<Integer, AuraPayload> AURAS = new HashMap<>();
    private static long serverTime;
    private static long ticks, syncedAt;

    public static int shakeTicks, flashTicks, flashMax, flashColor, cinematicTicks, cinematicColor, comboTicks, combo;
    public static float shakeStrength, flashStrength;

    public static void sync(CompoundTag tag, long time, int target) {
        data = PlayerData.fromTag(tag);
        serverTime = time;
        syncedAt = ticks;
        targetId = target;
    }

    public static long serverNow() {
        return serverTime + (ticks - syncedAt);
    }

    public static void fx(FxPayload p) {
        switch (p.kind()) {
            case FxPayload.SHAKE -> {
                shakeTicks = Math.max(shakeTicks, p.ticks());
                shakeStrength = p.strength();
            }
            case FxPayload.FLASH -> {
                flashTicks = flashMax = p.ticks();
                flashColor = p.color();
                flashStrength = p.strength();
            }
            case FxPayload.CINEMATIC -> {
                cinematicTicks = p.ticks();
                cinematicColor = p.color();
            }
            case FxPayload.COMBO -> {
                combo = (int) p.strength();
                comboTicks = p.ticks();
            }
            default -> { }
        }
    }

    public static void tick() {
        ticks++;
        if (shakeTicks > 0) shakeTicks--;
        if (flashTicks > 0) flashTicks--;
        if (cinematicTicks > 0) cinematicTicks--;
        if (comboTicks > 0) comboTicks--;
    }

    public static void reset() {
        data = new PlayerData();
        targetId = -1;
        AURAS.clear();
        shakeTicks = flashTicks = cinematicTicks = comboTicks = 0;
    }
}
