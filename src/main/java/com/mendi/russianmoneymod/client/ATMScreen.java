package com.mendi.russianmoneymod.client;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.network.ATMOperationPacket;
import com.mendi.russianmoneymod.wallet.ATMMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public class ATMScreen extends AbstractContainerScreen<ATMMenu> {
    private static final ResourceLocation TEXTURE = 
        ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "textures/gui/atm_gui.png");
    private static final int BACKGROUND_OFFSET_Y = -20;

    private Button depositBtn, withdrawBtn;
    private Button[] amountBtns;

    public ATMScreen(ATMMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 180;
        imageHeight = 170;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        leftPos = (width - imageWidth) / 2;
        topPos = (height - imageHeight) / 2 + BACKGROUND_OFFSET_Y;

        int[] amounts = {50, 100, 200, 500, 1000, 5000};
        amountBtns = new Button[amounts.length];
        int x = leftPos + 8, y = topPos + 10;
        int w = 35, h = 16, sp = 3;

        for (int i = 0; i < amounts.length; i++) {
            final int amt = amounts[i];
            int col = i % 2, row = i / 2;
            amountBtns[i] = Button.builder(
                    Component.literal(amt + "₽"),
                    btn -> menu.setSelectedAmount(amt)
            ).bounds(x + col * (w + sp), y + row * (h + sp), w, h).build();
            addRenderableWidget(amountBtns[i]);
        }

        int opY = y + 3 * (h + sp);
        depositBtn = Button.builder(Component.literal("+"), btn -> {
            if (menu.getSelectedAmount() > 0) {
                PacketDistributor.sendToServer(new ATMOperationPacket(0, menu.getSelectedAmount()));
            }
        }).bounds(x, opY, w, h).build();
        withdrawBtn = Button.builder(Component.literal("-"), btn -> {
            if (menu.getSelectedAmount() > 0) {
                PacketDistributor.sendToServer(new ATMOperationPacket(1, menu.getSelectedAmount()));
            }
        }).bounds(x + w + sp, opY, w, h).build();
        addRenderableWidget(depositBtn);
        addRenderableWidget(withdrawBtn);
    }

    @Override
    protected void renderBg(GuiGraphics gui, float pt, int mx, int my) {
        renderTransparentBackground(gui);
        gui.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics gui, int mx, int my, float pt) {
        super.render(gui, mx, my, pt);
        boolean hasCard = !menu.getCard().isEmpty();
        int balance = menu.getBalance();
        int selected = menu.getSelectedAmount();

        for (Button b : amountBtns) b.active = hasCard;
        depositBtn.active = hasCard && selected > 0;
        withdrawBtn.active = hasCard && selected > 0 && balance >= selected;

        gui.drawString(font, "Баланс: " + balance + "₽", leftPos + 84, topPos + 10, 0x404040, false);
        gui.drawString(font, "Выбрано: " + selected + "₽", leftPos + 84, topPos + 20, 0x404040, false);
        renderTooltip(gui, mx, my);
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mx, int my) {
        gui.pose().pushPose();
        gui.pose().translate(0, BACKGROUND_OFFSET_Y, 0);
        gui.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        gui.pose().popPose();
    }
}