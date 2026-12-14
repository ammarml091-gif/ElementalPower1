package com.elementalpower.abilities;

import net.minecraft.server.level.ServerPlayer;

/** energy cost, cooldown (ticks), cast delay (ticks, matches the animation), animation, effect(player, power). */
public record Ability(String key, int energy, int cooldown, int castDelay, String animation, Effect effect) {
    @FunctionalInterface
    public interface Effect {
        void cast(ServerPlayer player, float power);
    }
}
