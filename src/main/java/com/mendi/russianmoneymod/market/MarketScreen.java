package com.mendi.russianmoneymod.market;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.phone.PhoneMenu;
import com.mendi.russianmoneymod.phone.gui.PhoneScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class MarketScreen extends AbstractContainerScreen<PhoneMenu> {
    private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "textures/gui/market_bg.png");
    private static final int WIDTH = 280;
    private static final int HEIGHT = 320;

    private List<MarketItem> items = new ArrayList<>();
    private final Inventory playerInventory;
    private int currentPage = 0;
    private int itemsPerPage = 12;

    public MarketScreen(PhoneMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.playerInventory = inv;
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
        PacketDistributor.sendToServer(new MarketListRequestPacket());
    }

    @Override
    protected void init() {
        super.init();
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        this.leftPos = (screenWidth - WIDTH) / 2;
        this.topPos = (screenHeight - HEIGHT) / 2;

        clearWidgets();
        initMarketUI();
    }

    private void initMarketUI() {
        int x = leftPos + 10;
        int y = topPos + 10;

        // Заголовок
        addRenderableWidget(Button.builder(
                Component.literal("§l📦 МАРКЕТПЛЕЙС"),
                btn -> {})
                .bounds(x, y, 260, 14)
                .build());
        y += 18;

        // Кол-во товаров
        String countText = "§7Товаров: §e" + items.size();
        addRenderableWidget(Button.builder(
                Component.literal(countText),
                btn -> {})
                .bounds(x, y, 120, 12)
                .build());

        // Кнопка обновить
        addRenderableWidget(Button.builder(
                Component.literal("🔄 Обновить"),
                btn -> {
                    PacketDistributor.sendToServer(new MarketListRequestPacket());
                })
                .bounds(x + 170, y, 90, 12)
                .build());
        y += 20;

        // Товары будут рисоваться в render

        // Навигация по страницам
        int totalPages = (int) Math.ceil((double) items.size() / itemsPerPage);
        if (totalPages > 1) {
            String pageText = "Страница " + (currentPage + 1) + "/" + totalPages;
            int pageX = leftPos + WIDTH / 2 - font.width(pageText) / 2;
            addRenderableWidget(Button.builder(
                    Component.literal(pageText),
                    btn -> {})
                    .bounds(pageX, y + HEIGHT - 50, font.width(pageText), 14)
                    .build());

            if (currentPage > 0) {
                addRenderableWidget(Button.builder(
                        Component.literal("◄"),
                        btn -> {
                            if (currentPage > 0) {
                                currentPage--;
                                init();
                            }
                        })
                        .bounds(pageX - 25, y + HEIGHT - 50, 20, 14)
                        .build());
            }

            if (currentPage < totalPages - 1) {
                addRenderableWidget(Button.builder(
                        Component.literal("►"),
                        btn -> {
                            if (currentPage < totalPages - 1) {
                                currentPage++;
                                init();
                            }
                        })
                        .bounds(pageX + font.width(pageText) + 10, y + HEIGHT - 50, 20, 14)
                        .build());
            }
        }

        // Кнопка назад
        addRenderableWidget(Button.builder(
                Component.literal("← Назад"),
                btn -> {
                    menu.setCurrentApp(0);
                    Minecraft.getInstance().setScreen(new PhoneScreen(menu, playerInventory, Component.literal("Телефон")));
                })
                .bounds(x, y + HEIGHT - 50, 50, 14)
                .build());
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        gui.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui, mouseX, mouseY, partialTick);
        super.render(gui, mouseX, mouseY, partialTick);
        renderItems(gui);
        renderTooltip(gui, mouseX, mouseY);
    }

    private void renderItems(GuiGraphics gui) {
        if (items.isEmpty()) {
            gui.drawString(font, Component.literal("§7Нет товаров на продаже"),
                leftPos + WIDTH / 2 - 70, topPos + 100, 0xFFFFFF, false);
            return;
        }

        int startX = leftPos + 15;
        int startY = topPos + 45;
        int slotSize = 50;
        int spacing = 6;
        int columns = 4;
        int rows = 3;

        int startIndex = currentPage * itemsPerPage;
        int endIndex = Math.min(startIndex + itemsPerPage, items.size());

        for (int i = startIndex; i < endIndex; i++) {
            MarketItem item = items.get(i);
            int index = i - startIndex;
            int col = index % columns;
            int row = index / columns;
            int x = startX + col * (slotSize + spacing);
            int y = startY + row * (slotSize + spacing + 30);

            // Фон слота
            gui.fill(x - 2, y - 2, x + slotSize + 2, y + slotSize + 2, 0xFF555555);
            gui.fill(x, y, x + slotSize, y + slotSize, 0xFF222222);

            // Иконка предмета (по центру)
            gui.renderItem(item.itemStack, x + 7, y + 7);

            // Количество (если > 1)
            if (item.amount > 1) {
                gui.drawString(font, Component.literal("x" + item.amount), x + 35, y + 35, 0xFFFFFF, false);
            }

            // Цена под предметом
            String priceText = "§a" + item.price + "₽";
            gui.drawString(font, Component.literal(priceText), x + 2, y + slotSize + 2, 0xFFFFFF, false);

            // Имя продавца (сокращённое)
            String seller = item.sellerName.length() > 8 ? item.sellerName.substring(0, 7) + ".." : item.sellerName;
            gui.drawString(font, Component.literal("§7" + seller), x + 2, y + slotSize + 12, 0xAAAAAA, false);

            // Кнопка под предметом
            if (Minecraft.getInstance().player != null) {
                boolean isOwner = item.sellerUUID.equals(Minecraft.getInstance().player.getUUID());
                String btnText = isOwner ? "Снять" : "Купить";
                int btnX = x + 4;
                int btnY = y + slotSize + 22;

                addRenderableWidget(Button.builder(
                        Component.literal(btnText),
                        btn -> {
                            if (isOwner) {
                                PacketDistributor.sendToServer(new MarketRemovePacket(item.itemId));
                            } else {
                                PacketDistributor.sendToServer(new MarketBuyPacket(item.itemId));
                            }
                        })
                        .bounds(btnX, btnY, slotSize - 8, 14)
                        .build());
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            menu.setCurrentApp(0);
            Minecraft.getInstance().setScreen(new PhoneScreen(menu, playerInventory, Component.literal("Телефон")));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void updateItems(List<MarketItem> items) {
        this.items = items;
        this.currentPage = 0;
        init();
    }

    public void refreshItems() {
        PacketDistributor.sendToServer(new MarketListRequestPacket());
    }
}