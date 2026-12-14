package com.elementalpower.progression;

public enum Achievement {
    FIRST_ELEMENT("Elemental Awakening"),
    FIRST_SKILL("First Spell"),
    COMBO_MASTER("Three-Hit Combo"),
    FIRST_ULTIMATE("Ultimate Power"),
    LEVEL_10("Adept"),
    ALL_ELEMENTS("Master of Four"),
    FULL_ARMOR("Clad in Elements"),
    MAX_WEAPON("Perfected Weapon"),
    INFERNAL_KING("Dethroned the Infernal King"),
    FROST_QUEEN("Shattered the Frost Queen"),
    THUNDER_DRAGON("Grounded the Thunder Dragon"),
    NATURE_GUARDIAN("Felled the Nature Guardian"),
    ELEMENTAL_GOD("Elemental God");

    public final String title;

    Achievement(String title) {
        this.title = title;
    }
}
