package com.elementalpower.gui;

import com.elementalpower.abilities.Abilities;
import com.elementalpower.abilities.Ability;
import com.elementalpower.client.ClientState;
import com.elementalpower.client.ElementalPowerClient;
import com.elementalpower.data.PlayerData;
import com.elementalpower.elements.Element;
import com.elementalpower.hud.ElementHud;
import com.elementalpower.network.ActionPayload;
import com.elementalpower.progression.Achievement;
import com.elementalpower.progression.Progression;
import com.elementalpower.progression.Rank;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

public class SkillScreen extends ModernScreen {
    private final ModernButton[] upgrades = new ModernButton[4];
    private int left, top;

    public SkillScreen() {
        super("Skills");
    }

    @Override
    protected void init() {
        left = width / 2 - 155;
        top = height / 2 - 105;
        Element element = ClientState.data.element();
        if (element == null) return;
        for (int slot = 0; slot < 4; slot++) {
            final int s = slot;
            upgrades[slot] = addRenderableWidget(new ModernButton(left + 150, top + 46 + slot * 30, 22, 22, "+", null,
                    element.color, () -> ElementalPowerClient.send(ActionPayload.UPGRADE_SKILL, s)));
        }
        addRenderableWidget(new ModernButton(left + 8, top + 184, 80, 18, "Elements", null, element.color,
                () -> minecraft.setScreen(new ElementScreen())));
        addRenderableWidget(new ModernButton(left + 94, top + 184, 80, 18, "Forge", null, element.color,
                () -> minecraft.setScreen(new ForgeScreen())));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Element element = ClientState.data.element();
        panel(g, left, top, 310, 210, element == null ? 0xA875FF : element.color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        PlayerData d = ClientState.data;
        Element element = d.element();
        if (element != null) {
            for (int s = 0; s < 4; s++) {
                int lv = d.skill[element.ordinal()][s];
                if (upgrades[s] != null) upgrades[s].active = lv > 0 && lv < Progression.MAX_SKILL_LEVEL && d.points[element.ordinal()] > 0;
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (element == null) {
            g.drawCenteredString(font, "Choose an element first (J)", width / 2, top + 90, 0xFFFFFF);
            return;
        }
        int e = element.ordinal();
        ElementHud.icon(g, "element_" + element.id, left + 8, top + 8, 28);
        g.drawString(font, element.name() + "  Level " + d.level[e] + "  |  " + Rank.of(d).title, left + 42, top + 9, element.accent);
        g.drawString(font, "XP " + d.xp[e] + "/" + Progression.xpForNext(d.level[e]) + "   Points " + d.points[e]
                + "   Mastery " + d.mastery[e], left + 42, top + 20, 0xCCCCCC);
        ElementHud.bar(g, left + 42, top + 32, 256, 4, (float) d.xp[e] / Progression.xpForNext(d.level[e]), element.color);
        for (int s = 0; s < 4; s++) {
            Ability a = Abilities.get(element, s);
            int y = top + 46 + s * 30;
            ElementHud.icon(g, "skill_" + a.key(), left + 8, y, 22);
            int lv = d.skill[e][s];
            g.drawString(font, I18n.get("skill.elementalpower." + a.key()), left + 36, y + 2, lv > 0 ? 0xFFFFFF : 0x777777);
            String info = lv > 0 ? "Lv " + lv + "  " + a.energy() + " EN  " + a.cooldown() / 20 + "s"
                    : s == 3 ? "Lv 10 + second core" : "Unlocks at Lv " + Progression.UNLOCK_AT[s];
            g.drawString(font, info, left + 36, y + 12, 0x9999AA);
        }
        g.drawString(font, "Achievements", left + 184, top + 44, element.accent);
        int y = top + 56;
        for (Achievement a : Achievement.values()) {
            boolean got = d.achievements.contains(a.name());
            String text = font.plainSubstrByWidth((got ? "★ " : "☆ ") + a.title, 118);
            g.drawString(font, text, left + 184, y, got ? 0xFFD75E : 0x666677);
            y += 10;
        }
    }
}
