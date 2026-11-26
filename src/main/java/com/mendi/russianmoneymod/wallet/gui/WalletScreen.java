package com.mendi.russianmoneymod.wallet.gui;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class WalletScreen extends AbstractContainerScreen<WalletMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            RussianMoneyMod.MODID, "textures/gui/wallet.png");
    private static final int GUI_WIDTH = 176;
    private static final int GUI_HEIGHT = 146;
    private static final int SLOT = 18;

    public WalletScreen(WalletMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = GUI_WIDTH;
        imageHeight = GUI_HEIGHT;
        inventoryLabelX = 8;
        inventoryLabelY = 40;
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        gui.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF111519);
        gui.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);

        for (int i = 0; i < 9; i++) {
            drawSlot(gui, leftPos + 8 + i * SLOT, topPos + 18);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(gui, leftPos + 8 + col * SLOT, topPos + 50 + row * SLOT);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(gui, leftPos + 8 + col * SLOT, topPos + 108);
        }
    }

    private void drawSlot(GuiGraphics gui, int x, int y) {
        gui.fill(x, y, x + 18, y + 18, 0xFF0B0E11);
        gui.fill(x + 1, y + 1, x + 17, y + 17, 0xFF1B2025);
        gui.fill(x, y, x + 18, y + 1, 0xFF4C565D);
        gui.fill(x, y + 17, x + 18, y + 18, 0xFF4C565D);
        gui.fill(x, y, x + 1, y + 18, 0xFF4C565D);
        gui.fill(x + 17, y, x + 18, y + 18, 0xFF4C565D);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        super.render(gui, mouseX, mouseY, partialTick);
        int total = menu.getTotalRubles();
        gui.drawString(font, Component.literal("Кошелёк"), leftPos + 8, topPos + 6, 0xE6EDF3, false);
        gui.drawString(font, Component.literal("Наличные: " + total + "₽"), leftPos + 8, topPos + 38, 0xA8E06A, false);
        renderTooltip(gui, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        gui.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xC6CED5, false);
    }
}
