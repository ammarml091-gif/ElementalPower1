package com.elementalpower.gui;

import com.elementalpower.client.ClientState;
import com.elementalpower.client.ElementalPowerClient;
import com.elementalpower.elements.Element;
import com.elementalpower.network.ActionPayload;
import net.minecraft.client.gui.GuiGraphics;

public class ElementScreen extends ModernScreen {
    public ElementScreen() {
        super("Choose your Element");
    }

    @Override
    protected void init() {
        boolean any = false;
        for (boolean u : ClientState.data.unlocked) any |= u;
        for (Element e : Element.values()) {
            boolean unlocked = ClientState.data.unlocked[e.ordinal()];
            String label = e.name() + (any && !unlocked ? " ✖" : "");
            ModernButton button = new ModernButton(width / 2 - 146 + e.ordinal() * 74, height / 2 - 30, 70, 70,
                    label, "element_" + e.id, e.color, () -> {
                ElementalPowerClient.send(ActionPayload.SELECT, e.ordinal());
                onClose();
            });
            button.active = !any || unlocked;
            addRenderableWidget(button);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        panel(g, width / 2 - 156, height / 2 - 66, 312, 132, 0xA875FF);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 55, 0xFFFFFF);
        g.drawCenteredString(font, "Other elements are unlocked with Elemental Cores", width / 2, height / 2 + 50, 0x9999AA);
    }
}
