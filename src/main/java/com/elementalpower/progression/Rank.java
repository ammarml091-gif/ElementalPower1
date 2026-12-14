package com.elementalpower.progression;

import com.elementalpower.data.PlayerData;

public enum Rank {
    BEGINNER("Beginner", 0, 0f),
    APPRENTICE("Apprentice", 6, 0.05f),
    WARRIOR("Warrior", 15, 0.10f),
    MASTER("Master", 30, 0.17f),
    ELEMENTAL_GOD("Elemental God", 60, 0.30f);

    public final String title;
    public final int totalLevel;
    public final float damageBonus;

    Rank(String title, int totalLevel, float damageBonus) {
        this.title = title;
        this.totalLevel = totalLevel;
        this.damageBonus = damageBonus;
    }

    public static Rank of(PlayerData data) {
        Rank result = BEGINNER;
        for (Rank r : values()) if (data.totalLevel() >= r.totalLevel) result = r;
        return result;
    }
}
