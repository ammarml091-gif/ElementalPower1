package com.elementalpower.registry;

import com.elementalpower.ElementalPowerMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    private static final String[] ELEMENTS = {"fire", "ice", "lightning", "nature"};

    public static final SoundEvent[] CAST = perElement("cast_");
    public static final SoundEvent[] IMPACT = perElement("impact_");
    public static final SoundEvent[] BOSS_ROAR = perElement("boss_roar_");
    public static final SoundEvent SWING = register("swing");
    public static final SoundEvent HEAVY = register("heavy");
    public static final SoundEvent DASH = register("dash");
    public static final SoundEvent ULTIMATE = register("ultimate");
    public static final SoundEvent LEVEL_UP = register("level_up");
    public static final SoundEvent AWAKEN = register("awaken");
    public static final SoundEvent BOSS_HURT = register("boss_hurt");
    public static final SoundEvent BOSS_DEATH = register("boss_death");

    private static SoundEvent[] perElement(String prefix) {
        SoundEvent[] out = new SoundEvent[4];
        for (int i = 0; i < 4; i++) out[i] = register(prefix + ELEMENTS[i]);
        return out;
    }

    private static SoundEvent register(String name) {
        ResourceLocation id = ElementalPowerMod.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
    }
}
