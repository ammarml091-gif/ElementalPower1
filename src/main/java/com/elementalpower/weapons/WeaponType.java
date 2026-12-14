package com.elementalpower.weapons;

import com.elementalpower.elements.Element;

/** damage, attack cooldown (ticks), crit chance, reach. */
public enum WeaponType {
    FLAME_BLADE("flame_blade", Element.FIRE, 9f, 9, 0.12f, 3.4),
    FROST_BLADE("frost_blade", Element.ICE, 8f, 9, 0.15f, 3.4),
    THUNDER_SPEAR("thunder_spear", Element.LIGHTNING, 8f, 8, 0.18f, 4.6),
    NATURE_STAFF("nature_staff", Element.NATURE, 6f, 11, 0.08f, 3.2);

    public final String id;
    public final Element element;
    public final float damage;
    public final int cooldown;
    public final float crit;
    public final double reach;

    WeaponType(String id, Element element, float damage, int cooldown, float crit, double reach) {
        this.id = id;
        this.element = element;
        this.damage = damage;
        this.cooldown = cooldown;
        this.crit = crit;
        this.reach = reach;
    }

    public String animation(int comboStep) {
        return switch (this) {
            case THUNDER_SPEAR -> comboStep == 3 ? "light_3" : "spear_thrust";
            case NATURE_STAFF -> comboStep == 3 ? "staff_cast" : "light_" + comboStep;
            default -> "light_" + comboStep;
        };
    }
}
