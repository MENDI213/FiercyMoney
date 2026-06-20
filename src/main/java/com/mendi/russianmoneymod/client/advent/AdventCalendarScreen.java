package com.mendi.russianmoneymod.client.advent;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.advent.AdventCalendarManager;
import com.mendi.russianmoneymod.network.AdventCalendarOpenPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class AdventCalendarScreen extends Screen {
    private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "textures/gui/advent_bg.png");
    private static final int SLOT_SIZE = 18;
    private static final int COLUMNS = 6;
    private static final int ROWS = 5;
    private static final int START_X = (192 - COLUMNS * SLOT_SIZE) / 2;
    private static final int START_Y = 30;

    private List<Boolean> openedStatus;
    private long remainingMillis;

    public AdventCalendarScreen() {
        super(Component.literal("Адвент-календарь"));
    }

    @Override
    protected void init() {
        super.init();
        requestData();
    }

    private void requestData() {
        // Запрашиваем у сервера данные через пакет (клиент -> сервер запрос синхронизации)
        // В ответ сервер пришлёт AdventCalendarSyncPacket
        PacketDistributor.sendToServer(new AdventCalendarOpenPacket(-1)); // специальный код запроса
    }

    public void updateData(List<Boolean> opened, long remaining) {
        this.openedStatus = opened;
        this.remainingMillis = remaining;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        // рисуем фон (опционально)
        graphics.blit(BG, (width - 192) / 2, (height - 160) / 2, 0, 0, 192, 160, 192, 160);

        if (openedStatus == null) {
            graphics.drawString(font, Component.literal("Загрузка..."), width/2-40, height/2, 0xFFFFFF);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int index = row * COLUMNS + col;
                if (index >= 30) break;
                int x = (width - COLUMNS * SLOT_SIZE) / 2 + col * SLOT_SIZE;
                int y = START_Y + row * SLOT_SIZE;
                boolean opened = openedStatus.get(index);
                ItemStack icon;
                Component name;
                if (opened) {
                    icon = new ItemStack(Items.LIME_STAINED_GLASS_PANE);
                    name = Component.literal("§aДень " + (index+1) + " (Открыт)");
                } else {
                    // можно ли открыть?
                    if (index == getNextAvailableIndex()) {
                        icon = new ItemStack(Items.PAPER);
                        name = Component.literal("§eДень " + (index+1) + " (Доступен)");
                    } else {
                        icon = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
                        name = Component.literal("§7День " + (index+1) + " (Закрыт)");
                    }
                }
                graphics.renderItem(icon, x, y);
                graphics.renderItemDecorations(font, icon, x, y);
                if (mouseX >= x && mouseX < x+16 && mouseY >= y && mouseY < y+16) {
                    graphics.renderTooltip(font, name, mouseX, mouseY);
                }
            }
        }

        // отображение таймера до следующего билета
        if (remainingMillis > 0) {
            long hours = remainingMillis / 3600000;
            long minutes = (remainingMillis % 3600000) / 60000;
            long seconds = (remainingMillis % 60000) / 1000;
            String time = String.format("%02d:%02d:%02d", hours, minutes, seconds);
            graphics.drawString(font, Component.literal("§7Следующий билет через: §e" + time), width/2-100, height-30, 0xFFFFFF);
        } else {
            int next = getNextAvailableIndex();
            if (next != -1 && next < 30 && !openedStatus.get(next)) {
                graphics.drawString(font, Component.literal("§aДень " + (next+1) + " доступен для открытия!"), width/2-100, height-30, 0xFFFFFF);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private int getNextAvailableIndex() {
        if (openedStatus == null) return -1;
        for (int i = 0; i < openedStatus.size(); i++) {
            if (!openedStatus.get(i)) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int index = row * COLUMNS + col;
                if (index >= 30) continue;
                int x = (width - COLUMNS * SLOT_SIZE) / 2 + col * SLOT_SIZE;
                int y = START_Y + row * SLOT_SIZE;
                if (mouseX >= x && mouseX < x+16 && mouseY >= y && mouseY < y+16) {
                    if (openedStatus != null && !openedStatus.get(index) && index == getNextAvailableIndex()) {
                        // отправляем запрос на открытие
                        PacketDistributor.sendToServer(new AdventCalendarOpenPacket(index));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}