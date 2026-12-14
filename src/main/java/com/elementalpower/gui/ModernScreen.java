package com.elementalpower.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Dark rounded-panel look with a fade-in and slide-up transition. */
public abstract class ModernScreen extends Screen {
    private final long openedAt = System.currentTimeMillis();

    protected ModernScreen(String title) {
        super(Component.literal(title));
    }

    protected float transition() {
        float t = Math.min(1f, (System.currentTimeMillis() - openedAt) / 220f);
        return 1 - (1 - t) * (1 - t);
    }

    protected void panel(GuiGraphics g, int x, int y, int w, int h, int accent) {
        int alpha = (int) (0xE8 * transition());
        g.fill(x + 1, y, x + w - 1, y + h, alpha << 24 | 0x12121C);
        g.fill(x, y + 1, x + w, y + h - 1, alpha << 24 | 0x12121C);
        g.fill(x + 1, y, x + w - 1, y + 2, 0xFF000000 | accent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
