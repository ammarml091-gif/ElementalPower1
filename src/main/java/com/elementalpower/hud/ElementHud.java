package com.elementalpower.hud;

import com.elementalpower.ElementalPowerMod;
import com.elementalpower.abilities.Abilities;
import com.elementalpower.client.ClientState;
import com.elementalpower.data.PlayerData;
import com.elementalpower.elements.Element;
import com.elementalpower.progression.Progression;
import com.elementalpower.progression.Rank;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class ElementHud {
    private static float shownEnergy, shownUltimate;
    private static final String[] KEYS = {"R", "G", "C", "V"};

    public static void icon(GuiGraphics g, String name, int x, int y, int size) {
        g.blit(RenderType::guiTextured, ElementalPowerMod.id("textures/gui/" + name + ".png"), x, y, 0, 0, size, size, size, size);
    }

    public static void bar(GuiGraphics g, int x, int y, int w, int h, float fraction, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0000000);
        g.fill(x, y, x + w, y + h, 0xFF262633);
        int filled = Math.round(w * Math.max(0, Math.min(1, fraction)));
        g.fill(x, y, x + filled, y + h, 0xFF000000 | color);
        g.fill(x, y, x + filled, y + 1, 0x60FFFFFF);
    }

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight();
        overlays(g, w, h);
        PlayerData d = ClientState.data;
        Element element = d.element();
        if (element == null) return;
        int e = element.ordinal();
        shownEnergy += (d.energy - shownEnergy) * 0.15f;
        shownUltimate += (d.ultimate - shownUltimate) * 0.15f;

        int x = 6, y = 8;
        g.fill(x - 3, y - 3, x + 118, y + 67, 0x90101018);
        g.fill(x - 3, y - 3, x - 1, y + 67, 0xFF000000 | element.color);
        icon(g, "element_" + element.id, x + 2, y, 24);
        g.drawString(mc.font, "Lv " + d.level[e], x + 30, y + 1, 0xFFFFFF);
        g.drawString(mc.font, Rank.of(d).title, x + 30, y + 11, element.accent);
        bar(g, x + 30, y + 22, 82, 3, d.level[e] >= Progression.MAX_LEVEL ? 1 : (float) d.xp[e] / Progression.xpForNext(d.level[e]), 0x7CFC7C);
        bar(g, x + 2, y + 29, 110, 5, shownEnergy / PlayerData.MAX_ENERGY, 0x3DA5FF);
        boolean ready = d.ultimate >= 100;
        bar(g, x + 2, y + 37, 110, 3, shownUltimate / 100f, ready && mc.player.tickCount / 5 % 2 == 0 ? 0xFFFFFF : element.color);

        for (int slot = 0; slot < 4; slot++) {
            int sx = x + 2 + slot * 28, sy = y + 43;
            g.fill(sx - 1, sy - 1, sx + 23, sy + 23, 0xFF000000 | (d.skill[e][slot] > 0 ? element.color : 0x555555));
            g.fill(sx, sy, sx + 22, sy + 22, 0xFF15151F);
            icon(g, "skill_" + Abilities.get(element, slot).key(), sx + 1, sy + 1, 20);
            if (d.skill[e][slot] <= 0) {
                g.fill(sx, sy, sx + 22, sy + 22, 0xD0000000);
            } else {
                long left = d.cooldownEnd[e][slot] - ClientState.serverNow();
                if (left > 0) {
                    float total = Abilities.get(element, slot).cooldown() * (1 - 0.06f * (d.skill[e][slot] - 1));
                    int cover = Math.round(22 * Math.min(1f, left / total));
                    g.fill(sx, sy + 22 - cover, sx + 22, sy + 22, 0xB0000000);
                    g.drawCenteredString(mc.font, String.valueOf((left + 19) / 20), sx + 11, sy + 7, 0xFFFFFF);
                } else if (slot == 3 && !ready) {
                    g.fill(sx, sy, sx + 22, sy + 22, 0x90000000);
                }
            }
            g.drawString(mc.font, KEYS[slot], sx + 1, sy + 14, 0xFFEEEEEE);
        }
        if (d.stance) g.drawString(mc.font, "COMBAT STANCE", x, y + 72, element.color);
        if (ClientState.comboTicks > 0) {
            g.drawCenteredString(mc.font, "COMBO x" + ClientState.combo, w / 2 + 50, h / 2 + 8, element.accent);
        }

        Entity target = ClientState.targetId < 0 || mc.level == null ? null : mc.level.getEntity(ClientState.targetId);
        if (target instanceof LivingEntity living) {
            g.drawCenteredString(mc.font, "◈ " + living.getName().getString(), w / 2, h / 2 - 42, element.color);
            bar(g, w / 2 - 40, h / 2 - 30, 80, 3, living.getHealth() / living.getMaxHealth(), 0xE04040);
        }
    }

    private static void overlays(GuiGraphics g, int w, int h) {
        if (ClientState.flashTicks > 0) {
            int alpha = (int) (110 * ClientState.flashStrength * ClientState.flashTicks / Math.max(1, ClientState.flashMax));
            g.fill(0, 0, w, h, alpha << 24 | ClientState.flashColor);
        }
        if (ClientState.cinematicTicks > 0) {
            int bar = Math.round(h * 0.12f * Math.min(1f, ClientState.cinematicTicks / 10f));
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
            g.fill(0, bar, w, bar + 2, 0xFF000000 | ClientState.cinematicColor);
            g.fill(0, h - bar - 2, w, h - bar, 0xFF000000 | ClientState.cinematicColor);
        }
    }
}
