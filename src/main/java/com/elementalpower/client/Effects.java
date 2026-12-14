package com.elementalpower.client;

import com.elementalpower.elements.Element;
import com.elementalpower.network.AuraPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.player.Player;

/** Client-only elemental aura. Deliberately sparse to protect frame rate. */
public final class Effects {
    public static void tick(Minecraft mc) {
        if (mc.level.getGameTime() % 3 != 0) return;
        for (Player player : mc.level.players()) {
            AuraPayload aura = ClientState.AURAS.get(player.getId());
            if (aura == null || player.isInvisible() || player.distanceTo(mc.player) > 40) continue;
            boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
            Element element = aura.stance() ? Element.byIndex(aura.element()) : null;
            Element armor = Element.byIndex(aura.armorElement());
            double t = player.tickCount * 0.25;
            if (element != null) {
                for (int i = 0; i < 2; i++) {
                    double a = t + i * Math.PI;
                    double r = own ? 1.1 : 0.7;
                    mc.level.addParticle(new DustParticleOptions(element.color, 0.8f), player.getX() + Math.cos(a) * r,
                            player.getY() + (own ? 0.1 : 0.3 + (player.tickCount % 24) / 16.0), player.getZ() + Math.sin(a) * r, 0, 0, 0);
                }
            }
            if (armor != null && !own) {
                mc.level.addParticle(armor.particle(), player.getX() + (mc.level.random.nextDouble() - 0.5),
                        player.getY() + mc.level.random.nextDouble() * 1.8, player.getZ() + (mc.level.random.nextDouble() - 0.5), 0, 0.02, 0);
            }
        }
    }
}
