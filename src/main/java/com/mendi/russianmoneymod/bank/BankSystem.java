package com.mendi.russianmoneymod.bank;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.economy.EconomyUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class BankSystem extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_bank";
    private final Map<UUID, BankAccount> accounts = new HashMap<>();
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

    // Перегрузка для обратной совместимости (для CasinoSystem)
    public boolean transferMoney(UUID fromId, UUID toId, long amountRub) {
        return transferMoney(fromId, toId, amountRub, null);
    }

    public boolean transferMoney(UUID fromId, UUID toId, long amountRub, ServerPlayer fromPlayer) {
        if (amountRub <= 0) return false;
        
        BankAccount from = accounts.get(fromId);
        BankAccount to = accounts.get(toId);
        
        if (from == null) {
            if (fromPlayer != null) {
                fromPlayer.sendSystemMessage(
                    net.minecraft.network.chat.Component.literal("§c✖ У вас нет банковского счета!")
                );
            }
            return false;
        }
        
        // Автоматически создаем счет получателю, если его нет
        if (to == null) {
            to = new BankAccount(toId);
            accounts.put(toId, to);
            RussianMoneyMod.LOGGER.info("Автоматически создан счет для получателя: {}", toId);
            setDirty();
        }
        
        if (from.getBalance() < amountRub) {
            if (fromPlayer != null) {
                fromPlayer.sendSystemMessage(
                    net.minecraft.network.chat.Component.literal(
                        String.format("§c✖ Недостаточно средств! Баланс: %,d₽", from.getBalance())
                    )
                );
            }
            return false;
        }

        if (!from.withdraw(amountRub)) return false;
        if (!to.deposit(amountRub)) {
            // Rollback
            from.deposit(amountRub);
            return false;
        }
        
        setDirty();
        
        // Сохраняем информацию о переводе для оффлайн игрока
        if (fromPlayer != null) {
            savePendingTransfer(toId, fromId, amountRub, fromPlayer.getName().getString());
        } else {
            // Если fromPlayer null, пытаемся получить имя из кэша
            String fromName = getPlayerName(fromId);
            savePendingTransfer(toId, fromId, amountRub, fromName);
        }
        
        RussianMoneyMod.LOGGER.info("Перевод {}₽ от {} к {}", amountRub, fromId, toId);
        return true;
    }

    private void savePendingTransfer(UUID toId, UUID fromId, long amount, String fromName) {
        String fileName = "pending_transfers_" + toId.toString() + ".dat";
        Path modDir = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("transfers");
        Path filePath = modDir.resolve(fileName);
        
        try {
            Files.createDirectories(modDir);
            
            CompoundTag transfers = new CompoundTag();
            ListTag list = new ListTag();
            
            if (Files.exists(filePath)) {
                transfers = NbtIo.readCompressed(filePath, NbtAccounter.unlimitedHeap());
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
            
            NbtIo.writeCompressed(transfers, filePath);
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
            
            CompoundTag tag = NbtIo.readCompressed(filePath, NbtAccounter.unlimitedHeap());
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

    public List<Map.Entry<UUID, Long>> getTopPlayers(int limit) {
        Map<UUID, Long> totalWealth = new HashMap<>();
        
        // Собираем банковские счета
        for (Map.Entry<UUID, BankAccount> entry : accounts.entrySet()) {
            totalWealth.put(entry.getKey(), entry.getValue().getBalance());
        }
        
        return totalWealth.entrySet().stream()
                .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    public String getPlayerName(UUID uuid) {
        if (serverInstance == null) return "Неизвестно";
        
        // Пробуем получить онлайн игрока
        ServerPlayer player = serverInstance.getPlayerList().getPlayer(uuid);
        if (player != null) return player.getName().getString();
        
        // Пробуем получить из кэша/файлов игроков
        Optional<com.mojang.authlib.GameProfile> profile = serverInstance.getProfileCache().get(uuid);
        return profile.map(com.mojang.authlib.GameProfile::getName).orElse("Неизвестно");
    }

    public boolean setBalanceOffline(String playerName, long newBalance, ServerPlayer admin) {
        if (serverInstance == null) return false;
        
        // Ищем профиль игрока по нику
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

    public void load(CompoundTag tag) {
        accounts.clear();
        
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
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (BankAccount acc : accounts.values()) {
            list.add(acc.save());
        }
        tag.put("accounts", list);
        RussianMoneyMod.LOGGER.info("Сохранено банковских счетов: {}", list.size());
        return tag;
    }

    // Вспомогательный класс для хранения информации о переводе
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
}