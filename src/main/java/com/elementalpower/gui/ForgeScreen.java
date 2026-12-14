package com.elementalpower.gui;

import com.elementalpower.client.ElementalPowerClient;
import com.elementalpower.elements.Element;
import com.elementalpower.items.Forge;
import com.elementalpower.network.ActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ForgeScreen extends ModernScreen {
    private static final int PER_ELEMENT = 7;
    private static Element tab = Element.FIRE;
    private final List<ModernButton> recipeButtons = new ArrayList<>();
    private int left, top;

    public ForgeScreen() {
        super("Elemental Forge");
    }

    @Override
    protected void init() {
        recipeButtons.clear();
        left = width / 2 - 155;
        top = height / 2 - 110;
        for (Element e : Element.values()) {
            addRenderableWidget(new ModernButton(left + 8 + e.ordinal() * 74, top + 20, 70, 20, e.name(),
                    "element_" + e.id, e.color, () -> {
                tab = e;
                rebuildWidgets();
            }));
        }
        for (int i = 0; i < PER_ELEMENT; i++) {
            int index = tab.ordinal() * PER_ELEMENT + i;
            ItemStack result = new ItemStack(Forge.recipes().get(index).result());
            recipeButtons.add(addRenderableWidget(new ModernButton(left + 8, top + 46 + i * 21, 146, 19,
                    "   " + font.plainSubstrByWidth(result.getHoverName().getString(), 128), null, tab.color,
                    () -> ElementalPowerClient.send(ActionPayload.FORGE, index))));
        }
        addRenderableWidget(new ModernButton(left + 164, top + 195, 138, 19, "Upgrade held weapon", null, tab.color,
                () -> ElementalPowerClient.send(ActionPayload.UPGRADE_WEAPON, 0)));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        panel(g, left, top, 310, 222, tab.color);
    }

    private int costs(GuiGraphics g, List<Forge.Cost> costs, int y) {
        for (Forge.Cost c : costs) {
            int have = Forge.count(minecraft.player, c.item());
            ItemStack stack = new ItemStack(c.item());
            g.renderItem(stack, left + 164, y);
            g.drawString(font, have + "/" + c.count() + " " + font.plainSubstrByWidth(stack.getHoverName().getString(), 80),
                    left + 182, y + 4, have >= c.count() ? 0x7CFC7C : 0xFF7777);
            y += 18;
        }
        return y;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, top + 7, 0xFFFFFF);
        for (int i = 0; i < recipeButtons.size(); i++) {
            ModernButton b = recipeButtons.get(i);
            Forge.Recipe recipe = Forge.recipes().get(tab.ordinal() * PER_ELEMENT + i);
            g.renderItem(new ItemStack(recipe.result()), b.getX() + 2, b.getY() + 1);
            if (b.isHovered()) {
                g.drawString(font, "Materials", left + 164, top + 48, 0xFFFFFF);
                costs(g, recipe.costs(), top + 60);
            }
        }
        List<Forge.Cost> upgrade = Forge.upgradeCost(minecraft.player.getMainHandItem());
        g.drawString(font, upgrade == null ? "Hold a weapon to upgrade" : "Upgrade cost", left + 164, top + 145, 0xAAAAAA);
        if (upgrade != null) costs(g, upgrade, top + 157);
    }
}
