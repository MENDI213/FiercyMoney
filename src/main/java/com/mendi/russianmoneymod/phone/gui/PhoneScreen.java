package com.mendi.russianmoneymod.phone.gui;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.market.MarketScreen;
import com.mendi.russianmoneymod.phone.PhoneMenu;
import com.mendi.russianmoneymod.phone.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class PhoneScreen extends AbstractContainerScreen<PhoneMenu> {
    private static final ResourceLocation PHONE_BG = ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "textures/gui/phone_bg.png");
    private static final int PHONE_WIDTH = 180;
    private static final int PHONE_HEIGHT = 250;

    // ===== СОХРАНЯЕМ ИНВЕНТАРЬ =====
    private final Inventory playerInventory;

    private static int cachedBalance = 0;
    private static int cachedOffshoreBalance = 0;
    private static String cachedAccountNumber = "Нет счета";
    private static boolean cachedFrozen = false;
    private static boolean cachedHasOffshore = false;
    private static boolean cachedHasStandart = false;
    private static boolean cachedHasGold = false;
    private static boolean cachedHasPlatinum = false;
    private static List<PhoneDataSyncPacket.TaxEntryData> cachedTaxes = new ArrayList<>();
    private static boolean cachedHasAccount = false;

    private EditBox amountField;
    private EditBox targetPlayerField;
    private EditBox offshoreAmountField;

    private boolean isPlayerListVisible = false;
    private List<String> onlinePlayers = new ArrayList<>();
    private int selectedPlayerIndex = 0;

    public PhoneScreen(PhoneMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.playerInventory = inv; // <--- СОХРАНЯЕМ
        this.imageWidth = PHONE_WIDTH;
        this.imageHeight = PHONE_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        this.leftPos = screenWidth - PHONE_WIDTH - 10;
        this.topPos = screenHeight - PHONE_HEIGHT - 10;

        clearWidgets();
        int app = menu.getCurrentApp();
        if (app == 0) initMainScreen();
        else if (app == 1) initBankApp();
        else if (app == 2) initOffshoreApp();
        else if (app == 3) {
            // Криптовалюта
            //Minecraft.getInstance().setScreen(new com.mendi.russianmoneymod.bank.crypto.CryptoScreen(menu, this.playerInventory, Component.literal("Криптовалюта")));
        }
        else if (app == 4) {
            // Маркетплейс
            Minecraft.getInstance().setScreen(new MarketScreen(menu, this.playerInventory, Component.literal("Маркетплейс")));
        }
        else if (app == 5) initTaxApp();
        else if (app == 6) initSettingsApp();
    }

    // ===== КЛАВИАТУРА =====
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 259 || keyCode == 261 || keyCode == 262 || keyCode == 263 ||
            keyCode == 264 || keyCode == 265 || keyCode == 268 || keyCode == 269) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == 258) {
            if (!onlinePlayers.isEmpty()) {
                selectedPlayerIndex = (selectedPlayerIndex + 1) % onlinePlayers.size();
                targetPlayerField.setValue(onlinePlayers.get(selectedPlayerIndex));
                return true;
            }
            return true;
        }
        if (keyCode == 256) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        return true;
    }

    // ===== ГЛАВНЫЙ ЭКРАН =====
    private void initMainScreen() {
        int iconSize = 34;
        int spacing = 5;
        int totalWidth = 3 * iconSize + 2 * spacing;
        int startX = leftPos + (PHONE_WIDTH - totalWidth) / 2;
        int startY = topPos + 154;

        String[] apps = {"Банк", "Офшор", "Крипто", "Маркет", "Налоги", "Настр."};
        int[] ids = {1, 2, 3, 4, 5, 6};
        for (int i = 0; i < ids.length; i++) {
            final int id = ids[i];
            int col = i % 3;
            int row = i / 3;
            addRenderableWidget(Button.builder(Component.literal(apps[i]), btn -> {
                menu.setCurrentApp(id);
                PacketDistributor.sendToServer(new PhoneAppSwitchPacket(id));
                init();
            }).bounds(startX + col * (iconSize + spacing), startY + row * (iconSize + spacing), iconSize, iconSize).build());
        }
    }

    // ===== БАНКОВСКОЕ ПРИЛОЖЕНИЕ =====
    /**
     * Обновляет выбранного игрока при ручном вводе имени.
     * Нужно для setResponder(EditBox), чтобы ссылка метода существовала
     * и список игроков синхронизировался с введённым именем.
     */
    private void onPlayerNameChange(String value) {
        if (onlinePlayers == null || onlinePlayers.isEmpty()) {
            selectedPlayerIndex = 0;
            return;
        }

        for (int i = 0; i < onlinePlayers.size(); i++) {
            if (onlinePlayers.get(i).equalsIgnoreCase(value)) {
                selectedPlayerIndex = i;
                return;
            }
        }

        selectedPlayerIndex = 0;
    }

    private void initBankApp() {
        int x = leftPos + 10;
        int y = topPos + 8;
        int w = 160;

        addRenderableWidget(Button.builder(Component.literal("БАНК"), btn -> {})
                .bounds(x, y, w, 18).build());
        y += 20;

        if (!cachedHasAccount) {
            addRenderableWidget(Button.builder(Component.literal("Нет банковского счёта"), btn -> {})
                    .bounds(x, y, w, 18).build());
            y += 22;
            addRenderableWidget(Button.builder(Component.literal("Создать счёт"),
                    btn -> PacketDistributor.sendToServer(new CreateAccountPacket()))
                    .bounds(x + 25, y, 110, 18).build());
            y += 24;
        } else {
            String cardDisplay = cachedHasPlatinum ? "Платиновая" : cachedHasGold ? "Золотая" : cachedHasStandart ? "Обычная" : "Нет карты";
            addRenderableWidget(Button.builder(Component.literal("Карта: " + cardDisplay), btn -> {})
                    .bounds(x, y, w, 16).build());
            y += 18;
            String balanceStr = cachedFrozen ? "ЗАБЛОКИРОВАН" : cachedBalance + "р";
            addRenderableWidget(Button.builder(Component.literal("Баланс: " + balanceStr), btn -> {})
                    .bounds(x, y, w, 16).build());
            y += 18;
            addRenderableWidget(Button.builder(Component.literal("Счёт: " + cachedAccountNumber), btn -> {})
                    .bounds(x, y, w, 16).build());
            y += 20;

            amountField = new EditBox(font, x + 35, y, 52, 16, Component.literal("Сумма"));
            amountField.setMaxLength(8);
            amountField.setFilter(v -> v.matches("\\d*"));
            addRenderableWidget(amountField);
            targetPlayerField = new EditBox(font, x + 92, y, 68, 16, Component.literal("Игрок"));
            targetPlayerField.setMaxLength(16);
            targetPlayerField.setResponder(this::onPlayerNameChange);
            addRenderableWidget(targetPlayerField);
            y += 20;

            addRenderableWidget(Button.builder(Component.literal("Перевести"), btn -> {
                try {
                    int amount = Integer.parseInt(amountField.getValue());
                    String target = targetPlayerField.getValue();
                    if (amount > 0 && !target.isBlank()) PacketDistributor.sendToServer(new PhoneTransferPacket(target, amount));
                } catch (NumberFormatException ignored) {}
            }).bounds(x + 40, y, 80, 18).build());
            y += 22;

            addRenderableWidget(Button.builder(Component.literal("КАРТЫ"), btn -> {})
                    .bounds(x, y, w, 16).build());
            y += 18;
            addRenderableWidget(Button.builder(Component.literal(cachedHasStandart ? "✓ Обычная" : "Обычная 0р"), btn -> {
                if (!cachedHasStandart && !cachedHasGold && !cachedHasPlatinum) PacketDistributor.sendToServer(new PhoneBuyCardPacket("Standart"));
            }).bounds(x, y, 50, 18).build());
            addRenderableWidget(Button.builder(Component.literal(cachedHasGold ? "✓ Золотая" : "Золотая 5000р"), btn -> {
                if (!cachedHasGold && !cachedHasPlatinum) PacketDistributor.sendToServer(new PhoneBuyCardPacket("Gold"));
            }).bounds(x + 54, y, 52, 18).build());
            addRenderableWidget(Button.builder(Component.literal(cachedHasPlatinum ? "✓ Платина" : "Платина 15000р"), btn -> {
                if (!cachedHasPlatinum) PacketDistributor.sendToServer(new PhoneBuyCardPacket("Platinum"));
            }).bounds(x + 110, y, 50, 18).build());
            y += 22;
        }

        addRenderableWidget(Button.builder(Component.literal("< Назад"), btn -> {
            menu.setCurrentApp(0);
            PacketDistributor.sendToServer(new PhoneAppSwitchPacket(0));
            init();
        }).bounds(x, Math.min(y, topPos + PHONE_HEIGHT - 22), 52, 18).build());
    }

    // ===== ОФШОРНОЕ ПРИЛОЖЕНИЕ =====
    private void initOffshoreApp() {
        int x = leftPos + 10;
        int y = topPos + 8;
        int w = 160;
        addRenderableWidget(Button.builder(Component.literal("ОФШОР"), btn -> {})
                .bounds(x, y, w, 18).build());
        y += 22;
        if (!cachedHasOffshore) {
            addRenderableWidget(Button.builder(Component.literal("Нет офшорного счёта"), btn -> {})
                    .bounds(x, y, w, 18).build());
            y += 22;
            addRenderableWidget(Button.builder(Component.literal("Создать за 20000р"),
                    btn -> PacketDistributor.sendToServer(new PhoneCreateOffshorePacket()))
                    .bounds(x + 25, y, 110, 18).build());
            y += 24;
        } else {
            addRenderableWidget(Button.builder(Component.literal("Баланс: " + cachedOffshoreBalance + "р"), btn -> {})
                    .bounds(x, y, w, 18).build());
            y += 20;
            offshoreAmountField = new EditBox(font, x + 50, y, 110, 16, Component.literal("Сумма"));
            offshoreAmountField.setMaxLength(8);
            offshoreAmountField.setFilter(v -> v.matches("\\d*"));
            addRenderableWidget(offshoreAmountField);
            y += 20;
            addRenderableWidget(Button.builder(Component.literal("Пополнить"), btn -> {
                try {
                    int amount = Integer.parseInt(offshoreAmountField.getValue());
                    if (amount > 0) PacketDistributor.sendToServer(new PhoneOffshoreDepositPacket(amount));
                } catch (NumberFormatException ignored) {}
            }).bounds(x, y, 78, 18).build());
            addRenderableWidget(Button.builder(Component.literal("Вывести"), btn -> {
                try {
                    int amount = Integer.parseInt(offshoreAmountField.getValue());
                    if (amount > 0) PacketDistributor.sendToServer(new PhoneOffshoreWithdrawPacket(amount));
                } catch (NumberFormatException ignored) {}
            }).bounds(x + 82, y, 78, 18).build());
            y += 22;
        }
        addRenderableWidget(Button.builder(Component.literal("< Назад"), btn -> {
            menu.setCurrentApp(0);
            PacketDistributor.sendToServer(new PhoneAppSwitchPacket(0));
            init();
        }).bounds(x, Math.min(y, topPos + PHONE_HEIGHT - 22), 52, 18).build());
    }

    // ===== ПРИЛОЖЕНИЕ НАЛОГИ =====
    private void initTaxApp() {
        int x = leftPos + 10;
        int y = topPos + 8;
        int w = 160;
        addRenderableWidget(Button.builder(Component.literal("НАЛОГИ"), btn -> {})
                .bounds(x, y, w, 18).build());
        y += 20;
        addRenderableWidget(Button.builder(Component.literal("Баланс: " + (cachedFrozen ? "ЗАБЛОКИРОВАН" : cachedBalance + "р")), btn -> {})
                .bounds(x, y, w, 16).build());
        y += 20;
        if (cachedTaxes == null || cachedTaxes.isEmpty()) {
            addRenderableWidget(Button.builder(Component.literal("Нет активных налогов"), btn -> {})
                    .bounds(x + 20, y, 120, 18).build());
            y += 22;
        } else {
            for (PhoneDataSyncPacket.TaxEntryData tax : cachedTaxes) {
                String status = tax.paid ? "✓ " + tax.timeLeft : "НЕТ";
                addRenderableWidget(Button.builder(Component.literal(tax.name + " " + tax.amount + "р"), btn -> {})
                         .bounds(x, y, 82, 16).build());
                addRenderableWidget(Button.builder(Component.literal(status), btn -> {})
                        .bounds(x + 86, y, 34, 16).build());
                if (!tax.paid) {
                    final String taxId = tax.id;
                    addRenderableWidget(Button.builder(Component.literal("Опл."), btn -> PacketDistributor.sendToServer(new PhonePayTaxPacket(taxId)))
                            .bounds(x + 124, y, 36, 16).build());
                }
                y += 18;
                if (y > topPos + PHONE_HEIGHT - 54) break;
            }
        }
        int totalUnpaid = 0;
        if (cachedTaxes != null) for (PhoneDataSyncPacket.TaxEntryData tax : cachedTaxes) if (!tax.paid) totalUnpaid += tax.amount;
        final int total = totalUnpaid;
        addRenderableWidget(Button.builder(Component.literal(total > 0 ? "Оплатить всё (" + total + "р)" : "Все оплачено"),
                btn -> { if (total > 0) PacketDistributor.sendToServer(new PhonePayAllTaxesPacket()); })
                .bounds(x + 25, topPos + PHONE_HEIGHT - 44, 110, 18).build());
        addRenderableWidget(Button.builder(Component.literal("< Назад"), btn -> {
            menu.setCurrentApp(0);
            PacketDistributor.sendToServer(new PhoneAppSwitchPacket(0));
            init();
        }).bounds(x, topPos + PHONE_HEIGHT - 22, 52, 18).build());
    }

    // ===== НАСТРОЙКИ =====
    private void initSettingsApp() {
        int x = leftPos + 10;
        int y = topPos + 8;
        addRenderableWidget(Button.builder(Component.literal("НАСТРОЙКИ"), btn -> {})
                .bounds(x, y, 160, 18).build());
        addRenderableWidget(Button.builder(Component.literal("В разработке..."), btn -> {})
                .bounds(x + 30, y + 35, 100, 18).build());
        addRenderableWidget(Button.builder(Component.literal("< Назад"), btn -> {
            menu.setCurrentApp(0);
            PacketDistributor.sendToServer(new PhoneAppSwitchPacket(0));
            init();
        }).bounds(x, topPos + PHONE_HEIGHT - 22, 52, 18).build());
    }

    // ===== РИСОВАНИЕ =====
    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        gui.blit(PHONE_BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui, mouseX, mouseY, partialTick);
        super.render(gui, mouseX, mouseY, partialTick);
        
        if (isPlayerListVisible && !onlinePlayers.isEmpty()) {
            renderPlayerList(gui);
        }
        
        renderTooltip(gui, mouseX, mouseY);
    }

    private void renderPlayerList(GuiGraphics gui) {
        int x = leftPos + 100;
        int y = topPos + 68;
        int width = 60;
        int maxHeight = Math.min(onlinePlayers.size() * 12 + 4, 60);
        
        gui.fill(x - 2, y - 2, x + width + 2, y + maxHeight + 2, 0xCC000000);
        gui.fill(x - 1, y - 1, x + width + 1, y + maxHeight + 1, 0xCC222222);
        
        int idx = 0;
        for (String playerName : onlinePlayers) {
            int py = y + idx * 12;
            gui.drawString(font, Component.literal(playerName), x + 2, py, 0xFFFFFF, false);
            idx++;
            if (idx * 12 > maxHeight) break;
        }
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isPlayerListVisible) {
            int x = leftPos + 100;
            int y = topPos + 68;
            int width = 60;
            int height = Math.min(onlinePlayers.size() * 12 + 4, 60);
            if (mouseX < x || mouseX > x + width || mouseY < y || mouseY > y + height) {
                isPlayerListVisible = false;
                onlinePlayers.clear();
            } else {
                int idx = (int) ((mouseY - y) / 12);
                if (idx >= 0 && idx < onlinePlayers.size()) {
                    String name = onlinePlayers.get(idx);
                    targetPlayerField.setValue(name);
                    isPlayerListVisible = false;
                    onlinePlayers.clear();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public static void setData(int balance, int offshoreBalance, String accountNumber, boolean frozen,
                               boolean hasOffshore, boolean hasStandart, boolean hasGold, boolean hasPlatinum,
                               List<PhoneDataSyncPacket.TaxEntryData> taxes, boolean hasAccount) {
        cachedBalance = balance;
        cachedOffshoreBalance = offshoreBalance;
        cachedAccountNumber = accountNumber;
        cachedFrozen = frozen;
        cachedHasOffshore = hasOffshore;
        cachedHasStandart = hasStandart;
        cachedHasGold = hasGold;
        cachedHasPlatinum = hasPlatinum;
        cachedTaxes = taxes != null ? taxes : new ArrayList<>();
        cachedHasAccount = hasAccount;
    }

    public void updatePlayerList(List<String> players) {
        this.onlinePlayers = players;
        this.isPlayerListVisible = !players.isEmpty();
        if (isPlayerListVisible) selectedPlayerIndex = 0;
    }
}