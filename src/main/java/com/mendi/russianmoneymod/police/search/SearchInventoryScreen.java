package com.mendi.russianmoneymod.police.search;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SearchInventoryScreen extends Screen {
    private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath(
            RussianMoneyMod.MODID, "textures/gui/search_inventory.png");
    private static final int WIDTH = 220;
    private static final int HEIGHT = 180;
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_STEP = 20;
    private static final int START_X = 20;
    private static final int START_Y = 32;

    private final UUID targetId;
    private final String targetName;
    private final List<ItemStack> inventoryItems = new ArrayList<>(36);
    private int selectedSlot = -1;

    public SearchInventoryScreen(UUID targetId, String targetName, List<ItemStack> inventory) {
        super(Component.literal("Обыск: " + targetName));
        this.targetId = targetId;
        this.targetName = targetName;
        for (int i = 0; i < 36; i++) {
            inventoryItems.add(i < inventory.size() && inventory.get(i) != null
                    ? inventory.get(i).copy() : ItemStack.EMPTY);
        }
    }

    @Override
    protected void init() {
        super.init();
        int left = leftPos();
        int top = topPos();

        addRenderableWidget(Button.builder(Component.literal("§c§lИзъять"), button -> seizeSelected())
                .bounds(left + 10, top + HEIGHT - 30, 80, 20)
                .build());

        addRenderableWidget(Button.builder(Component.literal("§6§lИзъять всё"), button -> seizeAll())
                .bounds(left + 90, top + HEIGHT - 30, 80, 20)
                .build());

        addRenderableWidget(Button.builder(Component.literal("§fЗакрыть"), button -> onClose())
                .bounds(left + 170, top + HEIGHT - 30, 40, 20)
                .build());
    }

    private int leftPos() {
        return (width - WIDTH) / 2;
    }

    private int topPos() {
        return (height - HEIGHT) / 2;
    }

    private void seizeSelected() {
        if (selectedSlot < 0 || selectedSlot >= inventoryItems.size()) {
            return;
        }
        if (inventoryItems.get(selectedSlot).isEmpty()) {
            selectedSlot = -1;
            return;
        }

        PacketDistributor.sendToServer(new SearchSeizePacket(targetId, selectedSlot));
        selectedSlot = -1;
    }

    private void seizeAll() {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventoryItems.size(); i++) {
            if (!inventoryItems.get(i).isEmpty()) {
                slots.add(i);
            }
        }
        if (!slots.isEmpty()) {
            PacketDistributor.sendToServer(new SearchSeizeAllPacket(targetId, slots));
            selectedSlot = -1;
        }
    }

    @Override
    public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Полностью убираем затемнение - рисуем только прозрачный фон
        gui.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Не вызываем super.renderBackground, чтобы не было двойного затемнения
        renderBackground(gui, mouseX, mouseY, partialTick);

        int left = leftPos();
        int top = topPos();
        gui.blit(BG, left, top, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

        gui.drawString(font,
                Component.literal("§6§lОБЫСК: §f" + targetName),
                left + 10, top + 8, 0xFFFFFF, false);

        for (int i = 0; i < 36; i++) {
            int row = i / 9;
            int col = i % 9;
            int x = left + START_X + col * SLOT_STEP;
            int y = top + START_Y + row * SLOT_STEP;
            ItemStack stack = inventoryItems.get(i);

            // Мягкая подсветка выбранной ячейки
            if (selectedSlot == i) {
                gui.fill(x - 1, y - 1, x + SLOT_SIZE + 1, y + SLOT_SIZE + 1, 0x99E1A23A);
            }

            if (!stack.isEmpty()) {
                gui.renderItem(stack, x + 1, y + 1);
                gui.renderItemDecorations(font, stack, x + 1, y + 1);
            }

            if (isMouseOverSlot(mouseX, mouseY, i)) {
                gui.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, 0x44FFFFFF);
                if (!stack.isEmpty()) {
                    gui.renderTooltip(font, stack, mouseX, mouseY);
                }
            }
        }

        // Рисуем кнопки поверх всего
        super.render(gui, mouseX, mouseY, partialTick);
    }

    private boolean isMouseOverSlot(double mouseX, double mouseY, int slot) {
        int left = leftPos();
        int top = topPos();
        int row = slot / 9;
        int col = slot % 9;
        int x = left + START_X + col * SLOT_STEP;
        int y = top + START_Y + row * SLOT_STEP;
        return mouseX >= x && mouseX < x + SLOT_SIZE
                && mouseY >= y && mouseY < y + SLOT_SIZE;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < 36; i++) {
            if (isMouseOverSlot(mouseX, mouseY, i) && !inventoryItems.get(i).isEmpty()) {
                selectedSlot = selectedSlot == i ? -1 : i;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}