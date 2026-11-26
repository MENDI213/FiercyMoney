package com.mendi.russianmoneymod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Unified FiercyMoney button used by the custom GUI screens. */
public class FiercyButton extends AbstractWidget {
    private static final int BG = 0xFF171B1F;
    private static final int BG_HOVER = 0xFF232A2F;
    private static final int BG_DISABLED = 0xFF111417;
    private static final int BORDER = 0xFF48535B;
    private static final int BORDER_HOVER = 0xFF76B94D;
    private static final int TEXT = 0xFFE8ECEF;
    private static final int TEXT_DISABLED = 0xFF73797D;
    private final Consumer<FiercyButton> onPress;
    private boolean selected;

    public FiercyButton(int x, int y, int width, int height, Component message, Consumer<FiercyButton> onPress) {
        super(x, y, width, height, message);
        this.onPress = onPress;
    }

    public static Builder builder(Component message, Consumer<FiercyButton> onPress) {
        return new Builder(message, onPress);
    }

    public FiercyButton setSelected(boolean selected) {
        this.selected = selected;
        return this;
    }

    @Override
    protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int right = x + width;
        int bottom = y + height;
        boolean hovered = isHovered();

        int fill = !active ? BG_DISABLED : (hovered ? BG_HOVER : BG);
        int border = !active ? 0xFF2D3337 : (selected ? BORDER_HOVER : (hovered ? BORDER_HOVER : BORDER));
        gui.fill(x, y, right, bottom, fill);
        gui.fill(x, y, right, y + 1, border);
        gui.fill(x, bottom - 1, right, bottom, border);
        gui.fill(x, y, x + 1, bottom, border);
        gui.fill(right - 1, y, right, bottom, border);

        int textColor = active ? TEXT : TEXT_DISABLED;
        int textY = y + Math.max(1, (height - 8) / 2);
        gui.drawCenteredString(Minecraft.getInstance().font, getMessage(), x + width / 2, textY, textColor);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (active) onPress.accept(this);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    public static final class Builder {
        private final Component message;
        private final Consumer<FiercyButton> onPress;
    private boolean selected;
        private int x;
        private int y;
        private int width = 150;
        private int height = 20;

        private Builder(Component message, Consumer<FiercyButton> onPress) {
            this.message = message;
            this.onPress = onPress;
        }

        public Builder bounds(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            return this;
        }

        public FiercyButton build() {
            return new FiercyButton(x, y, width, height, message, onPress);
        }
    }
}
