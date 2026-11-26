package com.mendi.russianmoneymod.bank.crypto;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.phone.PhoneMenu;
import com.mendi.russianmoneymod.phone.gui.PhoneScreen;
import com.mendi.russianmoneymod.phone.network.PhoneAppSwitchPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import com.mendi.russianmoneymod.bank.crypto.CryptoDataPacket;

import java.util.ArrayList;
import java.util.List;

public class CryptoScreen extends AbstractContainerScreen<PhoneMenu> {
    private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "textures/gui/crypto_bg.png");
    private static final int WIDTH = 280;
    private static final int HEIGHT = 340;

    private final Inventory playerInventory;
    private List<CryptoCurrencyData> currencies = new ArrayList<>();
    private int selectedCurrency = -1;
    private EditBox amountField;
    private EditBox currencyField;
    private int bankBalance = 0;
    private double totalPortfolio = 0;

    public CryptoScreen(PhoneMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.playerInventory = inv;
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
        PacketDistributor.sendToServer(new CryptoDataRequestPacket());
    }

    @Override
    protected void init() {
        super.init();
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        this.leftPos = (screenWidth - WIDTH) / 2;
        this.topPos = (screenHeight - HEIGHT) / 2;

        clearWidgets();
        initCryptoUI();
    }

    private void initCryptoUI() {
        int x = leftPos + 10;
        int y = topPos + 6;

        // ===== ЗАГОЛОВОК =====
        addRenderableWidget(Button.builder(
                Component.literal("§l₿ КРИПТОВАЛЮТА"),
                btn -> {})
                .bounds(x, y, 260, 14)
                .build());
        y += 16;

        // ===== БАНКОВСКИЙ БАЛАНС =====
        addRenderableWidget(Button.builder(
                Component.literal("§7Банк: §a" + bankBalance + "₽"),
                btn -> {})
                .bounds(x, y, 130, 12)
                .build());

        // ===== ПОРТФЕЛЬ =====
        addRenderableWidget(Button.builder(
                Component.literal("§7Портфель: §e" + String.format("%.2f", totalPortfolio) + "₽"),
                btn -> {})
                .bounds(x + 140, y, 120, 12)
                .build());
        y += 18;

        // ===== СПИСОК КРИПТОВАЛЮТ =====
        if (currencies.isEmpty()) {
            addRenderableWidget(Button.builder(
                    Component.literal("§7Нет доступных криптовалют"),
                    btn -> {})
                    .bounds(x + 30, y, 180, 14)
                    .build());
            y += 30;
        } else {
            addRenderableWidget(Button.builder(
                    Component.literal("§7━━━ Криптовалюты ━━━"),
                    btn -> {})
                    .bounds(x, y, 260, 12)
                    .build());
            y += 14;

            int maxDisplay = Math.min(currencies.size(), 7);
            for (int i = 0; i < maxDisplay; i++) {
                CryptoCurrencyData crypto = currencies.get(i);
                String changeStr = String.format("%+.2f%%", crypto.change24h);
                String changeColor = crypto.change24h >= 0 ? "§a" : "§c";
                String emoji = crypto.change24h >= 0 ? "📈" : "📉";
                String nameDisplay = crypto.isFake ? "§7[Ф] " + crypto.name : crypto.name;
                
                String holdingsLine = "";
                if (crypto.holdings > 0.0001) {
                    if (crypto.holdings >= 1) {
                        holdingsLine = " §7➜ §a" + String.format("%.2f", crypto.holdings);
                    } else {
                        holdingsLine = " §7➜ §a" + String.format("%.4f", crypto.holdings);
                    }
                } else {
                    holdingsLine = " §7➜ §c0";
                }

                String info = crypto.color + crypto.icon + " " + nameDisplay +
                    " §f- §a" + crypto.getFormattedPrice() + "₽ " +
                    changeColor + changeStr + " " + emoji +
                    holdingsLine;

                final int index = i;
                addRenderableWidget(Button.builder(
                        Component.literal(info),
                        btn -> {
                            selectedCurrency = index;
                            currencyField.setValue(crypto.name);
                            if (amountField != null) {
                                amountField.setValue("");
                            }
                        })
                        .bounds(x + 2, y, 256, 13)
                        .build());
                y += 15;
            }
        }
        y += 8;

        // ===== ПОЛЯ ВВОДА =====
        addRenderableWidget(Button.builder(
                Component.literal("Валюта:"),
                btn -> {})
                .bounds(x, y, 40, 12)
                .build());
        currencyField = new EditBox(font, x + 45, y - 1, 100, 16, Component.literal("BitCoin"));
        currencyField.setMaxLength(20);
        if (selectedCurrency >= 0 && selectedCurrency < currencies.size()) {
            currencyField.setValue(currencies.get(selectedCurrency).name);
        }
        addRenderableWidget(currencyField);
        y += 18;

        addRenderableWidget(Button.builder(
                Component.literal("Сумма:"),
                btn -> {})
                .bounds(x, y, 40, 12)
                .build());
        amountField = new EditBox(font, x + 45, y - 1, 100, 16, Component.literal("0.0"));
        amountField.setMaxLength(12);
        amountField.setFilter(s -> s.matches("\\d*\\.?\\d*"));
        addRenderableWidget(amountField);
        y += 20;

        // ===== КНОПКИ =====
        addRenderableWidget(Button.builder(
                Component.literal("Купить"),
                btn -> {
                    String currency = currencyField.getValue();
                    String amountStr = amountField.getValue();
                    if (!currency.isEmpty() && !amountStr.isEmpty()) {
                        try {
                            double amount = Double.parseDouble(amountStr);
                            if (amount > 0) {
                                PacketDistributor.sendToServer(new CryptoBuyPacket(currency, amount));
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                })
                .bounds(x, y, 80, 16)
                .build());

        addRenderableWidget(Button.builder(
                Component.literal("Продать"),
                btn -> {
                    String currency = currencyField.getValue();
                    String amountStr = amountField.getValue();
                    if (!currency.isEmpty() && !amountStr.isEmpty()) {
                        try {
                            double amount = Double.parseDouble(amountStr);
                            if (amount > 0) {
                                PacketDistributor.sendToServer(new CryptoSellPacket(currency, amount));
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                })
                .bounds(x + 85, y, 80, 16)
                .build());

        addRenderableWidget(Button.builder(
                Component.literal("🔄 Обновить"),
                btn -> {
                    PacketDistributor.sendToServer(new CryptoDataRequestPacket());
                })
                .bounds(x + 170, y, 80, 16)
                .build());
        y += 22;

        // ===== КНОПКА НАЗАД - ПОД КНОПКОЙ КУПИТЬ! =====
        addRenderableWidget(Button.builder(
                Component.literal("← Назад"),
                btn -> {
                    menu.setCurrentApp(0);
                    PacketDistributor.sendToServer(new PhoneAppSwitchPacket(0));
                    Minecraft.getInstance().setScreen(new PhoneScreen(menu, playerInventory, Component.literal("Телефон")));
                })
                .bounds(x, y, 60, 14)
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
        renderTooltip(gui, mouseX, mouseY);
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
            PacketDistributor.sendToServer(new PhoneAppSwitchPacket(0));
            Minecraft.getInstance().setScreen(new PhoneScreen(menu, playerInventory, Component.literal("Телефон")));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void updateData(List<CryptoCurrencyData> currencies, int balance, double portfolio) {
        this.currencies = currencies;
        this.bankBalance = balance;
        this.totalPortfolio = portfolio;
        init();
    }

    public static class CryptoCurrencyData {
        public String name;
        public double price;
        public double change24h;
        public String icon;
        public String color;
        public boolean isFake;
        public double holdings;

        public CryptoCurrencyData(String name, double price, double change24h, String icon, String color, boolean isFake, double holdings) {
            this.name = name;
            this.price = price;
            this.change24h = change24h;
            this.icon = icon;
            this.color = color;
            this.isFake = isFake;
            this.holdings = holdings;
        }

        public String getFormattedPrice() {
            if (price >= 1000) return String.format("%.0f", price);
            else if (price >= 1) return String.format("%.2f", price);
            else return String.format("%.4f", price);
        }
    }
}