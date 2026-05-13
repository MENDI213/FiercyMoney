package com.mendi.russianmoneymod.client;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.wallet.WalletMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class WalletScreen extends AbstractContainerScreen<WalletMenu> {
    private static final ResourceLocation TEXTURE = 
        ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "textures/gui/wallet.png");
    private static final int BACKGROUND_OFFSET_Y = -32;

    public WalletScreen(WalletMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics gui, float pt, int mx, int my) {
        renderTransparentBackground(gui);
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2 + BACKGROUND_OFFSET_Y;
        gui.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics gui, int mx, int my, float pt) {
        super.render(gui, mx, my, pt);
        int total = this.menu.getTotalRubles();
        gui.drawString(font, "Баланс: " + total + "₽", leftPos + 8, topPos + 6 + BACKGROUND_OFFSET_Y, 0x404040, false);
        renderTooltip(gui, mx, my);
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mx, int my) {
        gui.pose().pushPose();
        gui.pose().translate(0, BACKGROUND_OFFSET_Y, 0);
        super.renderLabels(gui, mx, my);
        gui.pose().popPose();
    }
}