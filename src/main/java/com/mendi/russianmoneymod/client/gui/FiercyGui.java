package com.mendi.russianmoneymod.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class FiercyGui {
    public static final int WHITE = 0xFFE8ECEF;
    public static final int MUTED = 0xFFAAB2B8;
    public static final int GREEN = 0xFF8BCF5B;
    public static final int RED = 0xFFE05B5B;
    public static final int PANEL = 0xE61A2024;
    public static final int PANEL_2 = 0xFF12171B;
    public static final int BORDER = 0xFF3E494F;

    private FiercyGui() {}

    public static void title(GuiGraphics gui, net.minecraft.client.gui.Font font, String text, int x, int y, int width) {
        gui.drawString(font, Component.literal(text), x, y, WHITE, false);
        gui.fill(x, y + 13, x + width, y + 14, GREEN);
    }

    public static void panel(GuiGraphics gui, int x, int y, int width, int height) {
        gui.fill(x, y, x + width, y + height, PANEL);
        gui.fill(x, y, x + width, y + 1, BORDER);
        gui.fill(x, y + height - 1, x + width, y + height, BORDER);
        gui.fill(x, y, x + 1, y + height, BORDER);
        gui.fill(x + width - 1, y, x + width, y + height, BORDER);
    }

    public static void slot(GuiGraphics gui, int x, int y) {
        gui.fill(x, y, x + 18, y + 18, 0xFF0C1013);
        gui.fill(x, y, x + 18, y + 1, 0xFF566067);
        gui.fill(x, y + 17, x + 18, y + 18, 0xFF20272B);
        gui.fill(x, y, x + 1, y + 18, 0xFF566067);
        gui.fill(x + 17, y, x + 18, y + 18, 0xFF20272B);
    }
}
