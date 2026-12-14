package com.elementalpower.elements;

import com.elementalpower.registry.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

public enum Element {
    FIRE("fire", 0xFF5A1F, 0xFFC23D),
    ICE("ice", 0x66D9FF, 0xE8FBFF),
    LIGHTNING("lightning", 0xFFE14D, 0xA875FF),
    NATURE("nature", 0x54D162, 0xC8F07A);

    public final String id;
    public final int color;
    public final int accent;

    Element(String id, int color, int accent) {
        this.id = id;
        this.color = color;
        this.accent = accent;
    }

    public static Element byIndex(int i) {
        return i >= 0 && i < values().length ? values()[i] : null;
    }

    public SimpleParticleType particle() {
        return switch (this) {
            case FIRE -> ParticleTypes.FLAME;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case NATURE -> ParticleTypes.HAPPY_VILLAGER;
        };
    }

    public SoundEvent castSound() {
        return ModSounds.CAST[ordinal()];
    }

    public SoundEvent impactSound() {
        return ModSounds.IMPACT[ordinal()];
    }

    /** Server-side burst: coloured dust plus the element's own particle. */
    public void burst(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(new DustParticleOptions(color, 1.4f), at.x, at.y, at.z, count, spread, spread, spread, 0.02);
        level.sendParticles(particle(), at.x, at.y, at.z, Math.max(1, count / 2), spread, spread, spread, 0.04);
    }

    public void ring(ServerLevel level, Vec3 center, double radius, int points) {
        DustParticleOptions dust = new DustParticleOptions(accent, 1.2f);
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            level.sendParticles(dust, center.x + Math.cos(a) * radius, center.y + 0.1,
                    center.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    public void line(ServerLevel level, Vec3 from, Vec3 to, double jitter) {
        Vec3 delta = to.subtract(from);
        int steps = Math.max(2, (int) (delta.length() * 3));
        DustParticleOptions dust = new DustParticleOptions(color, 1.0f);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.add(delta.scale((double) i / steps));
            level.sendParticles(dust, p.x, p.y, p.z, 1, jitter, jitter, jitter, 0);
        }
    }
}
