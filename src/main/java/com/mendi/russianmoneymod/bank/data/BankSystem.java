package com.mendi.russianmoneymod.bank.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.item.BankCardItem;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.notification.NotificationSystem;
import com.mendi.russianmoneymod.notification.NotificationType;

import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class BankSystem extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_bank";

    private final Map<UUID, BankAccount> accounts = new HashMap<>();
    private final Map<UUID, OffshoreAccount> offshoreAccounts = new HashMap<>(); // <-- ДОБАВЛЕНО
    private static BankSystem CLIENT_INSTANCE;
    private static MinecraftServer serverInstance;

    public static BankSystem get(Level level) {
        if (level.isClientSide) {
            if (CLIENT_INSTANCE == null) CLIENT_INSTANCE = new BankSystem();
            return CLIENT_INSTANCE;
        }

        if (level.getServer() != null) {
            serverInstance = level.getServer();
        }

        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                BankSystem::new,
                (tag, provider) -> {
                    BankSystem bs = new BankSystem();
                    bs.load(tag);
                    return bs;
                }
            ),
            DATA_NAME
        );
    }

    public BankSystem() {}

    public BankSystem(CompoundTag tag) {
        load(tag);
    }

    // ===== БАНКОВСКИЕ СЧЕТА =====
    public BankAccount getOrCreateAccount(UUID playerId) {
        BankAccount acc = accounts.get(playerId);
        if (acc == null) {
            acc = new BankAccount(playerId);
            accounts.put(playerId, acc);
            setDirty();
            RussianMoneyMod.LOGGER.info("Создан новый банковский счет для игрока: {}", playerId);
        }
        return acc;
    }

    public BankAccount getAccount(UUID playerId) {
        return accounts.get(playerId);
    }

    public boolean hasAccount(UUID playerId) {
        return accounts.containsKey(playerId);
    }

    // ===== ОФШОРНЫЕ СЧЕТА =====
    public OffshoreAccount getOrCreateOffshoreAccount(UUID playerId) {
        OffshoreAccount acc = offshoreAccounts.get(playerId);
        if (acc == null) {
            acc = new OffshoreAccount(playerId);
            offshoreAccounts.put(playerId, acc);
            setDirty();
            RussianMoneyMod.LOGGER.info("Создан офшорный счёт для игрока: {}", playerId);
        }
        return acc;
    }

    public OffshoreAccount getOffshoreAccount(UUID playerId) {
        return offshoreAccounts.get(playerId);
    }

    public boolean hasOffshoreAccount(UUID playerId) {
        return offshoreAccounts.containsKey(playerId);
    }

    public boolean transferToOffshore(ServerPlayer player, long amount) {
        BankAccount bankAcc = getAccount(player.getUUID());
        OffshoreAccount offshoreAcc = getOrCreateOffshoreAccount(player.getUUID());

        if (bankAcc == null) {
            player.sendSystemMessage(Component.literal("§c✖ У вас нет банковского счёта!"));
            return false;
        }

        if (bankAcc.getBalance() < amount) {
            player.sendSystemMessage(Component.literal("§c✖ Недостаточно средств!"));
            return false;
        }

        double commissionPercent = getOffshoreCommission(player);
        long commission = (long) (amount * commissionPercent / 100.0);
        long transferAmount = amount - commission;

        if (!bankAcc.withdrawPayment(player, amount)) return false;
        if (!offshoreAcc.deposit(transferAmount)) {
            bankAcc.deposit(amount);
            return false;
        }

        setDirty();

        // УВЕДОМЛЕНИЕ
        NotificationSystem.notifyOffshoreDeposit(player, (int) transferAmount, (int) commission);

        player.sendSystemMessage(Component.literal(
            "§a✓ Переведено на офшор: §e" + transferAmount + "₽ §7(комиссия: §c" + commission + "₽§7)"));
        return true;
    }

    public boolean transferFromOffshore(ServerPlayer player, long amount) {
        OffshoreAccount offshoreAcc = getOffshoreAccount(player.getUUID());
        BankAccount bankAcc = getAccount(player.getUUID());

        if (offshoreAcc == null) {
            player.sendSystemMessage(Component.literal("§c✖ У вас нет офшорного счёта!"));
            return false;
        }

        if (offshoreAcc.getBalance() < amount) {
            player.sendSystemMessage(Component.literal("§c✖ Недостаточно средств на офшоре!"));
            return false;
        }

        if (bankAcc == null) {
            bankAcc = getOrCreateAccount(player.getUUID());
        }

        double commissionPercent = getOffshoreCommission(player);
        long commission = (long) (amount * commissionPercent / 100.0);
        long transferAmount = amount - commission;

        if (!offshoreAcc.withdraw(amount)) return false;
        if (!bankAcc.deposit(transferAmount)) {
            offshoreAcc.deposit(amount);
            return false;
        }

        setDirty();

        // УВЕДОМЛЕНИЕ
        NotificationSystem.notifyOffshoreWithdraw(player, (int) transferAmount, (int) commission);

        player.sendSystemMessage(Component.literal(
            "§a✓ Выведено с офшора: §e" + transferAmount + "₽ §7(комиссия: §c" + commission + "₽§7)"));
        return true;
    }

    public long getOffshoreBalance(UUID playerId) {
        OffshoreAccount acc = offshoreAccounts.get(playerId);
        return acc != null ? acc.getBalance() : 0;
    }

    // ===== ПЕРЕВОДЫ =====
    public boolean transferMoney(UUID fromId, UUID toId, long amountRub) {
        return transferMoney(fromId, toId, amountRub, null);
    }

    public boolean transferMoney(UUID fromId, UUID toId, long amountRub, ServerPlayer fromPlayer) {
        if (amountRub <= 0) return false;

        BankAccount from = accounts.get(fromId);
        BankAccount to = accounts.get(toId);

        if (from == null) {
            if (fromPlayer != null) {
                NotificationSystem.sendNotification(fromPlayer,
                    "❌ Ошибка перевода",
                    "У вас нет банковского счета!",
                    NotificationType.ERROR
                );
            }
            return false;
        }

        if (to == null) {
            to = new BankAccount(toId);
            accounts.put(toId, to);
            setDirty();
        }

        if (from.getBalance() < amountRub) {
            if (fromPlayer != null) {
                NotificationSystem.notifyInsufficientFunds(fromPlayer, (int) amountRub);
            }
            return false;
        }

        if (!from.withdrawPayment(fromPlayer, amountRub)) return false;
        if (!to.deposit(amountRub)) {
            from.deposit(amountRub);
            return false;
        }

        setDirty();

        // УВЕДОМЛЕНИЕ ОТПРАВИТЕЛЮ
        if (fromPlayer != null) {
            String targetName = getPlayerName(toId);
            NotificationSystem.notifyMoneySent(fromPlayer, (int) amountRub, targetName);
        }

        // УВЕДОМЛЕНИЕ ПОЛУЧАТЕЛЮ
        ServerPlayer targetPlayer = null;
        if (RussianMoneyMod.getServer() != null) {
            targetPlayer = RussianMoneyMod.getServer().getPlayerList().getPlayer(toId);
        }
        if (targetPlayer != null) {
            String fromName = fromPlayer != null ? fromPlayer.getName().getString() : getPlayerName(fromId);
            NotificationSystem.notifyMoneyReceived(targetPlayer, (int) amountRub, fromName);
        }

        // Сохраняем перевод для оффлайн игрока
        if (fromPlayer != null) {
            savePendingTransfer(toId, fromId, amountRub, fromPlayer.getName().getString());
        } else {
            String fromName = getPlayerName(fromId);
            savePendingTransfer(toId, fromId, amountRub, fromName);
        }

        RussianMoneyMod.LOGGER.info("Перевод {}₽ от {} к {}", amountRub, fromId, toId);
        return true;
    }

    // ===== PENDING TRANSFERS =====
    private void savePendingTransfer(UUID toId, UUID fromId, long amount, String fromName) {
        String fileName = "pending_transfers_" + toId.toString() + ".dat";
        Path modDir = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("transfers");
        Path filePath = modDir.resolve(fileName);

        try {
            Files.createDirectories(modDir);

            CompoundTag transfers = new CompoundTag();
            ListTag list = new ListTag();

            if (Files.exists(filePath)) {
                transfers = net.minecraft.nbt.NbtIo.readCompressed(filePath, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                if (transfers.contains("transfers")) {
                    list = transfers.getList("transfers", Tag.TAG_COMPOUND);
                }
            }

            CompoundTag transfer = new CompoundTag();
            transfer.putUUID("fromId", fromId);
            transfer.putLong("amount", amount);
            transfer.putLong("time", System.currentTimeMillis());
            transfer.putString("fromName", fromName);

            list.add(transfer);
            transfers.put("transfers", list);

            net.minecraft.nbt.NbtIo.writeCompressed(transfers, filePath);
            RussianMoneyMod.LOGGER.info("Сохранен перевод для оффлайн игрока {}: {}₽ от {}", toId, amount, fromName);

        } catch (Exception e) {
            RussianMoneyMod.LOGGER.error("Ошибка сохранения перевода: {}", e.getMessage());
        }
    }

    public List<PendingTransfer> getPendingTransfers(UUID playerId) {
        List<PendingTransfer> transfers = new ArrayList<>();
        String fileName = "pending_transfers_" + playerId.toString() + ".dat";
        Path filePath = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("transfers").resolve(fileName);

        try {
            if (!Files.exists(filePath)) return transfers;

            CompoundTag tag = net.minecraft.nbt.NbtIo.readCompressed(filePath, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            ListTag list = tag.getList("transfers", Tag.TAG_COMPOUND);

            for (Tag t : list) {
                CompoundTag ct = (CompoundTag) t;
                PendingTransfer transfer = new PendingTransfer(
                    ct.getUUID("fromId"),
                    ct.getString("fromName"),
                    ct.getLong("amount"),
                    ct.getLong("time")
                );
                transfers.add(transfer);
            }

            Files.delete(filePath);

        } catch (Exception e) {
            RussianMoneyMod.LOGGER.error("Ошибка чтения переводов: {}", e.getMessage());
        }

        return transfers;
    }

    // ===== ТОП ИГРОКОВ =====
    public List<Map.Entry<UUID, Long>> getTopPlayers(int limit) {
        Map<UUID, Long> totalWealth = new HashMap<>();

        for (Map.Entry<UUID, BankAccount> entry : accounts.entrySet()) {
            totalWealth.put(entry.getKey(), entry.getValue().getBalance());
        }

        return totalWealth.entrySet().stream()
                .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                .limit(limit)
                .collect(java.util.stream.Collectors.toList());
    }

    public String getPlayerName(UUID uuid) {
        if (serverInstance == null) return "Неизвестно";

        ServerPlayer player = serverInstance.getPlayerList().getPlayer(uuid);
        if (player != null) return player.getName().getString();

        Optional<com.mojang.authlib.GameProfile> profile = serverInstance.getProfileCache().get(uuid);
        return profile.map(com.mojang.authlib.GameProfile::getName).orElse("Неизвестно");
    }

    public boolean setBalanceOffline(String playerName, long newBalance, ServerPlayer admin) {
        if (serverInstance == null) return false;

        Optional<com.mojang.authlib.GameProfile> profile = serverInstance.getProfileCache().get(playerName);
        if (profile.isEmpty()) {
            admin.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                "§c✖ Игрок с ником '" + playerName + "' не найден!"
            ));
            return false;
        }

        UUID playerId = profile.get().getId();
        BankAccount acc = getOrCreateAccount(playerId);

        long oldBalance = acc.getBalance();
        acc.setBalance(newBalance);
        setDirty();

        admin.sendSystemMessage(net.minecraft.network.chat.Component.literal(""));
        admin.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a§l╔══════════════════════════╗"));
        admin.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a§l║     БАЛАНС ИЗМЕНЕН       ║"));
        admin.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a§l╚══════════════════════════╝"));
        admin.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            String.format(" §fИгрок: §e%s §7(оффлайн)", playerName)
        ));
        admin.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            String.format(" §fБыло: §c%,d₽", oldBalance)
        ));
        admin.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            String.format(" §fСтало: §a%,d₽", newBalance)
        ));
        admin.sendSystemMessage(net.minecraft.network.chat.Component.literal(""));

        RussianMoneyMod.LOGGER.info("Админ {} изменил баланс игрока {} с {} на {}",
            admin.getName().getString(), playerName, oldBalance, newBalance);

        return true;
    }

    // ===== СОХРАНЕНИЕ/ЗАГРУЗКА =====
    public void load(CompoundTag tag) {
        accounts.clear();
        offshoreAccounts.clear(); // <-- ДОБАВЛЕНО

        // Загрузка банковских счетов
        ListTag list = tag.getList("accounts", Tag.TAG_COMPOUND);
        RussianMoneyMod.LOGGER.info("Загрузка банковских счетов: {} счетов", list.size());

        for (Tag t : list) {
            try {
                CompoundTag ct = (CompoundTag) t;
                BankAccount acc = new BankAccount(ct);
                accounts.put(acc.getPlayerId(), acc);
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка загрузки банковского счета: {}", e.getMessage());
            }
        }

        // Загрузка офшорных счетов
        if (tag.contains("offshoreAccounts")) {
            ListTag offshoreList = tag.getList("offshoreAccounts", Tag.TAG_COMPOUND);
            RussianMoneyMod.LOGGER.info("Загрузка офшорных счетов: {} счетов", offshoreList.size());

            for (Tag t : offshoreList) {
                try {
                    CompoundTag ct = (CompoundTag) t;
                    OffshoreAccount acc = new OffshoreAccount(ct);
                    offshoreAccounts.put(acc.getPlayerId(), acc);
                } catch (Exception e) {
                    RussianMoneyMod.LOGGER.error("Ошибка загрузки офшорного счета: {}", e.getMessage());
                }
            }
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        // Сохранение банковских счетов
        ListTag list = new ListTag();
        for (BankAccount acc : accounts.values()) {
            list.add(acc.save());
        }
        tag.put("accounts", list);
        RussianMoneyMod.LOGGER.info("Сохранено банковских счетов: {}", list.size());

        // Сохранение офшорных счетов
        ListTag offshoreList = new ListTag();
        for (OffshoreAccount acc : offshoreAccounts.values()) {
            offshoreList.add(acc.save());
        }
        tag.put("offshoreAccounts", offshoreList);
        RussianMoneyMod.LOGGER.info("Сохранено офшорных счетов: {}", offshoreList.size());

        return tag;
    }

    // ===== PENDING TRANSFER =====
    public static class PendingTransfer {
        public final UUID fromId;
        public final String fromName;
        public final long amount;
        public final long time;

        public PendingTransfer(UUID fromId, String fromName, long amount, long time) {
            this.fromId = fromId;
            this.fromName = fromName;
            this.amount = amount;
            this.time = time;
        }

        public String getFormattedTime() {
            return new java.text.SimpleDateFormat("dd.MM HH:mm").format(new java.util.Date(time));
        }
    }
    private double getOffshoreCommission(ServerPlayer player) {
        // Проверяем карты игрока
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof BankCardItem) {
                UUID owner = BankCardItem.getOwner(stack);
                if (owner != null && owner.equals(player.getUUID())) {
                    String type = BankCardItem.getCardType(stack);
                    if ("Platinum".equals(type)) return 5.0;
                    if ("Gold".equals(type)) return 7.0;
                    if ("Standart".equals(type)) return 10.0;
                }
            }
        }
        // Если карты нет - стандартная комиссия из конфига
        return ServerConfig.COMMON.bank.offshoreCommission.get();
    }
}