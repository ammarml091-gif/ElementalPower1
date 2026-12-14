package com.elementalpower.gui;

import com.elementalpower.hud.ElementHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class ModernButton extends AbstractButton {
    private final int accent;
    private final String icon;
    private final Runnable onClick;
    private float hover;

    public ModernButton(int x, int y, int w, int h, String label, String icon, int accent, Runnable onClick) {
        super(x, y, w, h, Component.literal(label));
        this.accent = accent;
        this.icon = icon;
        this.onClick = onClick;
    }

    @Override
    public void onPress() {
        onClick.run();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        hover += ((isHoveredOrFocused() ? 1f : 0f) - hover) * 0.25f;
        int x = getX(), y = getY() - Math.round(hover * 2);
        g.fill(x, y, x + width, y + height, active ? 0xF01C1C2A : 0xF0141418);
        g.fill(x, y, x + width, y + height, (int) (hover * 70) << 24 | accent);
        g.fill(x, y + height - 2, x + width, y + height, 0xFF000000 | (active ? accent : 0x444444));
        var font = Minecraft.getInstance().font;
        int color = active ? 0xFFFFFF : 0x777777;
        if (icon != null && height >= 40) {
            ElementHud.icon(g, icon, x + width / 2 - 14, y + 6, 28);
            g.drawCenteredString(font, getMessage(), x + width / 2, y + height - 14, color);
        } else if (icon != null) {
            ElementHud.icon(g, icon, x + 3, y + (height - 16) / 2, 16);
            g.drawString(font, getMessage(), x + 23, y + (height - 8) / 2, color);
        } else {
            g.drawCenteredString(font, getMessage(), x + width / 2, y + (height - 8) / 2, color);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
