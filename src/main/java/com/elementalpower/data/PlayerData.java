package com.elementalpower.data;

import com.elementalpower.elements.Element;
import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;

import java.util.HashSet;
import java.util.Set;

/** All per-player progression. Saved with the player, owned by the server, mirrored to its client. */
public class PlayerData {
    public static final Codec<PlayerData> CODEC = CompoundTag.CODEC.xmap(PlayerData::fromTag, PlayerData::toTag);
    public static final float MAX_ENERGY = 100;

    public int selected = -1;
    public final boolean[] unlocked = new boolean[4];
    public final boolean[] awakened = new boolean[4];
    public final int[] level = {1, 1, 1, 1};
    public final int[] xp = new int[4];
    public final int[] points = new int[4];
    public final int[] mastery = new int[4];
    public final int[][] skill = new int[4][4];
    public final long[][] cooldownEnd = new long[4][4];
    public float energy = MAX_ENERGY;
    public float ultimate = 0;
    public boolean stance = false;
    public final Set<String> achievements = new HashSet<>();

    public Element element() {
        return Element.byIndex(selected);
    }

    public int totalLevel() {
        int total = 0;
        for (int i = 0; i < 4; i++) if (unlocked[i]) total += level[i];
        return total;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("selected", selected);
        tag.putFloat("energy", energy);
        tag.putFloat("ultimate", ultimate);
        tag.putBoolean("stance", stance);
        for (int i = 0; i < 4; i++) {
            CompoundTag e = new CompoundTag();
            e.putBoolean("unlocked", unlocked[i]);
            e.putBoolean("awakened", awakened[i]);
            e.putInt("level", level[i]);
            e.putInt("xp", xp[i]);
            e.putInt("points", points[i]);
            e.putInt("mastery", mastery[i]);
            e.putIntArray("skill", skill[i].clone());
            e.putLongArray("cooldown", cooldownEnd[i].clone());
            tag.put("e" + i, e);
        }
        CompoundTag a = new CompoundTag();
        achievements.forEach(k -> a.putBoolean(k, true));
        tag.put("achievements", a);
        return tag;
    }

    public static PlayerData fromTag(CompoundTag tag) {
        PlayerData d = new PlayerData();
        d.selected = tag.contains("selected") ? tag.getInt("selected") : -1;
        d.energy = tag.getFloat("energy");
        d.ultimate = tag.getFloat("ultimate");
        d.stance = tag.getBoolean("stance");
        for (int i = 0; i < 4; i++) {
            CompoundTag e = tag.getCompound("e" + i);
            d.unlocked[i] = e.getBoolean("unlocked");
            d.awakened[i] = e.getBoolean("awakened");
            d.level[i] = Math.max(1, e.getInt("level"));
            d.xp[i] = e.getInt("xp");
            d.points[i] = e.getInt("points");
            d.mastery[i] = e.getInt("mastery");
            int[] s = e.getIntArray("skill");
            System.arraycopy(s, 0, d.skill[i], 0, Math.min(4, s.length));
            long[] c = e.getLongArray("cooldown");
            System.arraycopy(c, 0, d.cooldownEnd[i], 0, Math.min(4, c.length));
        }
        d.achievements.addAll(tag.getCompound("achievements").getAllKeys());
        return d;
    }
}
