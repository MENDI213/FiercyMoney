package com.mendi.russianmoneymod.market;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.notification.NotificationSystem;
import com.mendi.russianmoneymod.notification.NotificationType;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarketManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_market";
    private static final double COMMISSION_PERCENT = 5.0;
    private static final int MAX_LOTS_PER_PLAYER = 10;

    private final Map<UUID, MarketItem> items = new ConcurrentHashMap<>();
    private final Set<UUID> blockedSellers = ConcurrentHashMap.newKeySet();

    public static MarketManager get(Level level) {
        if (level.isClientSide) return new MarketManager();
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                MarketManager::new,
                (tag, provider) -> {
                    MarketManager mm = new MarketManager();
                    mm.load(tag);
                    return mm;
                }
            ),
            DATA_NAME
        );
    }

    public boolean addItem(ServerPlayer seller, ItemStack item, int price, int amount) {
        // Проверка на блокировку
        if (blockedSellers.contains(seller.getUUID())) {
            seller.sendSystemMessage(Component.literal("§c✖ Вам запрещено выставлять товары!"));
            NotificationSystem.notifySellerBlocked(seller);
            return false;
        }

        if (item.isEmpty()) {
            seller.sendSystemMessage(Component.literal("§c✖ В руке ничего нет!"));
            return false;
        }

        int maxAmount = item.getCount();
        if (amount > maxAmount) {
            seller.sendSystemMessage(Component.literal("§c✖ У вас только " + maxAmount + " предметов!"));
            return false;
        }

        if (amount <= 0) {
            seller.sendSystemMessage(Component.literal("§c✖ Количество должно быть больше 0!"));
            return false;
        }

        // Проверка лимита лотов - ИСПРАВЛЕНО
        int lotCount = 0;
        synchronized (items) {
            for (MarketItem mi : items.values()) {
                if (mi.sellerUUID.equals(seller.getUUID()) && mi.isActive) lotCount++;
            }
        }
        if (lotCount >= MAX_LOTS_PER_PLAYER) {
            seller.sendSystemMessage(Component.literal("§c✖ Максимум " + MAX_LOTS_PER_PLAYER + " лотов!"));
            return false;
        }

        ItemStack itemToSell = item.copy();
        itemToSell.setCount(amount);

        MarketItem marketItem = new MarketItem(
            seller.getUUID(),
            seller.getName().getString(),
            itemToSell,
            price,
            amount
        );
        items.put(marketItem.itemId, marketItem);
        setDirty();

        item.shrink(amount);

        String itemName = itemToSell.getDisplayName().getString();

        // УВЕДОМЛЕНИЕ О ВЫСТАВЛЕНИИ ТОВАРА
        NotificationSystem.notifyItemListed(seller, itemName, amount, price);

        seller.sendSystemMessage(Component.literal("§a✓ " + amount + " " + itemName + " выставлены за §a" + price + "₽ §7(за весь лот)!"));
        seller.sendSystemMessage(Component.literal("§7Комиссия при продаже: §c" + COMMISSION_PERCENT + "%"));

        sendMarketListToAll(seller.level());
        return true;
    }

    // ===== ПОКУПКА =====
    public boolean buyItem(ServerPlayer buyer, UUID itemId) {
        MarketItem item = items.get(itemId);
        if (item == null || !item.isActive) {
            buyer.sendSystemMessage(Component.literal("§c✖ Товар уже продан!"));
            return false;
        }

        if (buyer.getUUID().equals(item.sellerUUID)) {
            buyer.sendSystemMessage(Component.literal("§c✖ Нельзя купить свой товар!"));
            return false;
        }

        // ===== ИСПРАВЛЕНО: цена за весь лот, НЕ за штуку =====
        int totalPrice = item.price;
        long commission = Math.round(totalPrice * COMMISSION_PERCENT / 100.0);
        int sellerGets = (int) (totalPrice - commission);

        var bank = BankSystem.get(buyer.level());
        var buyerAccount = bank.getAccount(buyer.getUUID());
        if (buyerAccount == null || buyerAccount.getBalance() < totalPrice) {
            buyer.sendSystemMessage(Component.literal("§c✖ Недостаточно средств! Нужно: " + totalPrice + "₽"));
            NotificationSystem.notifyInsufficientFunds(buyer, totalPrice);
            return false;
        }

        if (buyerAccount.isFrozen()) {
            buyer.sendSystemMessage(Component.literal("§c✖ Ваш счет заморожен!"));
            String info = buyerAccount.getFrozenInfo();
            if (info != null) {
                String[] lines = info.split("\n");
                for (String line : lines) {
                    buyer.sendSystemMessage(Component.literal(line));
                }
            }
            return false;
        }

        if (!buyerAccount.withdrawPayment(buyer, totalPrice)) {
            buyer.sendSystemMessage(Component.literal("§c✖ Ошибка списания!"));
            return false;
        }
        bank.setDirty();

        ItemStack boughtItem = item.itemStack.copy();
        boughtItem.setCount(item.amount);

        if (!buyer.getInventory().add(boughtItem)) {
            buyer.drop(boughtItem, false);
        }

        var sellerAccount = bank.getAccount(item.sellerUUID);
        if (sellerAccount != null) {
            sellerAccount.deposit(sellerGets);
            bank.setDirty();
        }

        item.isActive = false;
        items.remove(itemId);
        setDirty();

        String itemName = item.itemStack.getDisplayName().getString();

        // ===== УВЕДОМЛЕНИЕ ПОКУПАТЕЛЮ =====
        NotificationSystem.notifyItemBought(buyer, itemName, item.amount, totalPrice);

        buyer.sendSystemMessage(Component.literal("§a✓ Вы купили " + item.amount + " " + itemName + " за §a" + totalPrice + "₽"));

        // ===== УВЕДОМЛЕНИЕ ПРОДАВЦУ =====
        ServerPlayer seller = buyer.getServer().getPlayerList().getPlayer(item.sellerUUID);
        if (seller != null) {
            NotificationSystem.notifyItemSold(seller, itemName, item.amount, sellerGets);
            seller.sendSystemMessage(Component.literal("§a✓ Ваш товар продан! +§a" + sellerGets + "₽ §7(комиссия §c" + commission + "₽§7)"));
            seller.sendSystemMessage(Component.literal("§7Продано: §e" + item.amount + " шт."));
        }

        sendMarketListToAll(buyer.level());
        return true;
    }

    // ===== СНЯТИЕ ТОВАРА =====
    public boolean removeItem(ServerPlayer player, UUID itemId) {
        MarketItem item = items.get(itemId);
        if (item == null || !item.isActive) {
            player.sendSystemMessage(Component.literal("§c✖ Товар не найден!"));
            return false;
        }

        if (!player.getUUID().equals(item.sellerUUID) && !player.hasPermissions(2)) {
            player.sendSystemMessage(Component.literal("§c✖ Это не ваш товар!"));
            return false;
        }

        String itemName = item.itemStack.getDisplayName().getString();

        if (player.getUUID().equals(item.sellerUUID)) {
            ItemStack returnedItem = item.itemStack.copy();
            returnedItem.setCount(item.amount);
            if (!player.getInventory().add(returnedItem)) {
                player.drop(returnedItem, false);
            }
        }

        items.remove(itemId);
        setDirty();
        sendMarketListToAll(player.level());

        NotificationSystem.notifyItemRemoved(player, itemName);

        player.sendSystemMessage(Component.literal("§a✓ Товар снят с продажи"));
        return true;
    }

    // ===== ПОЛУЧЕНИЕ СПИСКА =====
    public List<MarketItem> getActiveItems() {
        List<MarketItem> result = new ArrayList<>();
        synchronized (items) {
            for (MarketItem item : items.values()) {
                if (item.isActive) result.add(item);
            }
        }
        return result;
    }

    public List<MarketItem> getPlayerItems(UUID playerId) {
        List<MarketItem> result = new ArrayList<>();
        synchronized (items) {
            for (MarketItem item : items.values()) {
                if (item.isActive && item.sellerUUID.equals(playerId)) {
                    result.add(item);
                }
            }
        }
        return result;
    }

    // ===== АДМИН =====
    public void blockSeller(UUID playerId) {
        blockedSellers.add(playerId);
        setDirty();

        ServerPlayer player = getPlayer(playerId);
        if (player != null) {
            NotificationSystem.notifySellerBlocked(player);
        }
    }

    public void unblockSeller(UUID playerId) {
        blockedSellers.remove(playerId);
        setDirty();

        ServerPlayer player = getPlayer(playerId);
        if (player != null) {
            NotificationSystem.notifySellerUnblocked(player);
        }
    }

    public boolean isSellerBlocked(UUID playerId) {
        return blockedSellers.contains(playerId);
    }

    public void adminRemoveItem(UUID itemId) {
        MarketItem item = items.get(itemId);
        if (item != null) {
            String itemName = item.itemStack.getDisplayName().getString();
            items.remove(itemId);
            setDirty();
            ServerPlayer seller = getPlayer(item.sellerUUID);
            if (seller != null) {
                NotificationSystem.sendNotification(seller,
                    "📤 Товар удален администратором",
                    "§e" + itemName + " §7снят с продажи",
                    NotificationType.ERROR, 100
                );
            }
            sendMarketListToAll(null);
        }
    }

    public void clearAll() {
        for (MarketItem item : items.values()) {
            if (item.isActive) {
                ServerPlayer seller = getPlayer(item.sellerUUID);
                if (seller != null) {
                    NotificationSystem.sendNotification(seller,
                        "📤 Все товары удалены",
                        "Администратор очистил маркетплейс",
                        NotificationType.ERROR, 100
                    );
                }
            }
        }
        items.clear();
        setDirty();
        sendMarketListToAll(null);
    }

    // ===== ОТПРАВКА СПИСКА =====
    public void sendMarketListToAll(Level level) {
        if (level == null) {
            if (RussianMoneyMod.getServer() == null) return;
            for (ServerPlayer player : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
                sendMarketListToPlayer(player);
            }
            return;
        }
        if (level.getServer() != null) {
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                sendMarketListToPlayer(player);
            }
        }
    }

    private void sendMarketListToPlayer(ServerPlayer player) {
        List<MarketListPacket.MarketItemData> dataList = new ArrayList<>();
        for (MarketItem item : getActiveItems()) {
            dataList.add(new MarketListPacket.MarketItemData(
                item.itemId,
                item.sellerUUID,
                item.sellerName,
                item.itemStack,
                item.price,
                item.amount
            ));
        }
        PacketDistributor.sendToPlayer(player, new MarketListPacket(dataList));
    }

    // ===== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ =====

    private ServerPlayer getPlayer(UUID uuid) {
        if (RussianMoneyMod.getServer() == null) return null;
        return RussianMoneyMod.getServer().getPlayerList().getPlayer(uuid);
    }

    // ===== СОХРАНЕНИЕ =====
    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag itemsList = new ListTag();
        for (MarketItem item : items.values()) {
            if (item.isActive) itemsList.add(item.save());
        }
        tag.put("items", itemsList);

        ListTag blockedList = new ListTag();
        for (UUID uuid : blockedSellers) {
            CompoundTag ct = new CompoundTag();
            ct.putUUID("id", uuid);
            blockedList.add(ct);
        }
        tag.put("blockedSellers", blockedList);
        return tag;
    }

    public void load(CompoundTag tag) {
        items.clear();
        blockedSellers.clear();

        if (tag.contains("items")) {
            ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                try {
                    MarketItem item = MarketItem.load((CompoundTag) t);
                    if (item.isActive) items.put(item.itemId, item);
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("blockedSellers")) {
            ListTag list = tag.getList("blockedSellers", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                try {
                    blockedSellers.add(((CompoundTag) t).getUUID("id"));
                } catch (Exception ignored) {}
            }
        }

        RussianMoneyMod.LOGGER.info("Загружено товаров: {}, заблокированных продавцов: {}", items.size(), blockedSellers.size());
    }
}