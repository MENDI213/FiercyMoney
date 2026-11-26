package com.mendi.russianmoneymod.bank.gui;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.network.ATMOperationPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public class ATMScreen extends AbstractContainerScreen<ATMMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            RussianMoneyMod.MODID, "textures/gui/atm_gui.png");

    private static final int GUI_WIDTH = 180;
    private static final int GUI_HEIGHT = 180;
    private static final int SLOT = 18;

    private Button depositBtn;
    private Button withdrawBtn;
    private Button[] amountBtns;

    public ATMScreen(ATMMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = GUI_WIDTH;
        imageHeight = GUI_HEIGHT;
        inventoryLabelX = 8;
        inventoryLabelY = 94;
    }

    @Override
    protected void init() {
        super.init();
        leftPos = (width - imageWidth) / 2;
        topPos = (height - imageHeight) / 2;

        final int baseX = leftPos + 8;
        final int amountY = topPos + 38;
        final int buttonW = 34;
        final int buttonH = 16;
        final int gap = 3;

        int[] amounts = {50, 100, 200, 500, 1000, 5000};
        amountBtns = new Button[amounts.length];
        for (int i = 0; i < amounts.length; i++) {
            final int amount = amounts[i];
            int col = i % 3;
            int row = i / 3;
            amountBtns[i] = Button.builder(Component.literal(amount + "₽"),
                    btn -> menu.setSelectedAmount(amount))
                    .bounds(baseX + col * (buttonW + gap), amountY + row * (buttonH + gap), buttonW, buttonH)
                    .build();
            addRenderableWidget(amountBtns[i]);
        }

        int operationY = topPos + 73;
        depositBtn = Button.builder(Component.literal("Пополнить"),
                btn -> PacketDistributor.sendToServer(new ATMOperationPacket(0, menu.getSelectedAmount())))
                .bounds(baseX, operationY, 78, 18).build();
        withdrawBtn = Button.builder(Component.literal("Снять"),
                btn -> PacketDistributor.sendToServer(new ATMOperationPacket(1, menu.getSelectedAmount())))
                .bounds(baseX + 82, operationY, 78, 18).build();
        addRenderableWidget(depositBtn);
        addRenderableWidget(withdrawBtn);
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        gui.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF111519);
        gui.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);

        // Слот банковской карты: совпадает с ATMMenu (0, 0 -> x=137, y=43).
        drawSlot(gui, leftPos + 139, topPos + 41, false);

        // 27 клеток основного инвентаря.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(gui, leftPos + 8 + col * SLOT + 2, topPos + 104 + row * SLOT, false);
            }
        }
        // Хотбар.
        for (int col = 0; col < 9; col++) {
            drawSlot(gui, leftPos + 8 + col * SLOT + 2, topPos + 158, false);
        }
    }

    private void drawSlot(GuiGraphics gui, int x, int y, boolean highlight) {
        int border = highlight ? 0xFF7ED957 : 0xFF4C565D;
        int inner = 0xFF1B2025;
        gui.fill(x, y, x + 18, y + 18, 0xFF0B0E11);
        gui.fill(x + 1, y + 1, x + 17, y + 17, inner);
        gui.fill(x, y, x + 18, y + 1, border);
        gui.fill(x, y + 17, x + 18, y + 18, border);
        gui.fill(x, y, x + 1, y + 18, border);
        gui.fill(x + 17, y, x + 18, y + 18, border);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        super.render(gui, mouseX, mouseY, partialTick);

        boolean hasCard = !menu.getCard().isEmpty();
        int balance = menu.getBalance();
        int selected = menu.getSelectedAmount();

        for (Button b : amountBtns) b.active = hasCard;
        depositBtn.active = hasCard && selected > 0;
        withdrawBtn.active = hasCard && selected > 0 && balance >= selected;

        gui.drawString(font, Component.literal("БАНКОМАТ"), leftPos + 8, topPos + 6, 0xE6EDF3, false);
        gui.drawString(font, Component.literal("Баланс: " + balance + "₽"), leftPos + 96, topPos + 8, 0xA8E06A, false);
        gui.drawString(font, Component.literal("Выбрано: " + selected + "₽"), leftPos + 8, topPos + 24, 0xB9C3CB, false);
        renderTooltip(gui, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        gui.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xC6CED5, false);
    }
}
