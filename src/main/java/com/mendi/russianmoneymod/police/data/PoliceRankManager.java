// Файл: PoliceRankManager.java
package com.mendi.russianmoneymod.police.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ConfigManager;
import com.mendi.russianmoneymod.core.util.EconomyUtils;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import net.minecraft.core.HolderLookup;

import java.util.*;

public class PoliceRankManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_police";
    
    private final Map<UUID, PoliceOfficer> officers = new HashMap<>();
    private final Map<UUID, Long> arrestCooldowns = new HashMap<>();
    private UUID chiefId = null;
    
    private final Map<Integer, Integer> rankSalaries = new HashMap<>();
    
    public PoliceRankManager() {
        rankSalaries.put(1, 500);
        rankSalaries.put(2, 1000);
        rankSalaries.put(3, 2000);
        rankSalaries.put(4, 3500);
        rankSalaries.put(5, 5000);
    }

    public static PoliceRankManager get(Level level) {
        if (level.isClientSide) return new PoliceRankManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                PoliceRankManager::new,
                (tag, provider) -> {
                    PoliceRankManager prm = new PoliceRankManager();
                    prm.load(tag);
                    return prm;
                }
            ),
            DATA_NAME
        );
    }

    public PoliceRankManager(CompoundTag tag) {
        this();
        load(tag);
    }

    public static class PoliceOfficer {
        public final UUID playerId;
        public String playerName;
        public PoliceRank rank;
        public long joinedAt;
        public int arrestsMade;
        public long totalSalaryPaid;
        
        public PoliceOfficer(UUID playerId, String playerName) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.rank = PoliceRank.PRIVATE;
            this.joinedAt = System.currentTimeMillis();
            this.arrestsMade = 0;
            this.totalSalaryPaid = 0;
        }
        
        public Component getFormattedInfo(PoliceRankManager manager) {
            StringBuilder sb = new StringBuilder();
            sb.append("§9§l╔══════════════════════════╗\n");
            sb.append("§9§l║   ПОЛИЦЕЙСКИЙ            ║\n");
            sb.append("§9§l╚══════════════════════════╝\n");
            sb.append("§f┌────────────────────────────┐\n");
            sb.append("§f│ §7Имя: §e").append(playerName).append("\n");
            sb.append("§f│ §7Ранг: ").append(rank.getDisplayName()).append("\n");
            sb.append("§f│ §7Арестов: §b").append(arrestsMade).append("\n");
            sb.append("§f│ §7Зарплата: §a").append(manager.getSalaryForRank(rank.getLevel())).append("₽\n");
            if (manager.isChief(playerId)) {
                sb.append("§f│ §6§l👮 НАЧАЛЬНИК ПОЛИЦИИ\n");
            }
            sb.append("§f└────────────────────────────┘\n");
            return Component.literal(sb.toString());
        }
        
        public boolean canArrest() {
            return true;
        }
    }

    // ====== УПРАВЛЕНИЕ ЗАРПЛАТАМИ ======

    public int getSalaryForRank(int rankLevel) {
        ensureLoaded();
        return rankSalaries.getOrDefault(rankLevel, ConfigManager.getBaseSalary());
    }
    
    public void setSalaryForRank(int rankLevel, int amount) {
        rankSalaries.put(rankLevel, amount);
        setDirty();
        
        for (PoliceOfficer officer : officers.values()) {
            if (officer.rank.getLevel() == rankLevel) {
                ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(officer.playerId);
                if (player != null) {
                    player.sendSystemMessage(Component.literal(
                        " §e⚡ Изменена зарплата для вашего ранга! Теперь: §a" + amount + "₽"
                    ));
                }
            }
        }
    }
    
    public String getSalariesList() {
        StringBuilder sb = new StringBuilder();
        sb.append("§6§l╔══════════════════════════╗\n");
        sb.append("§6§l║     ЗАРПЛАТЫ ПОЛИЦИИ     ║\n");
        sb.append("§6§l╚══════════════════════════╝\n");
        sb.append("§f┌────────────────────────────┐\n");
        
        for (int i = 1; i <= 5; i++) {
            PoliceRank rank = PoliceRank.getByLevel(i);
            sb.append("§f│ ").append(rank.getDisplayName()).append("§f: §a").append(getSalaryForRank(i)).append("₽\n");
        }
        
        sb.append("§f└────────────────────────────┘\n");
        return sb.toString();
    }

    // ====== УПРАВЛЕНИЕ СОСТАВОМ ======

    public boolean joinPolice(ServerPlayer player) {
        if (officers.containsKey(player.getUUID())) {
            player.sendSystemMessage(Component.literal("§c✖ Вы уже в полиции!"));
            return false;
        }
        
        PoliceOfficer officer = new PoliceOfficer(player.getUUID(), player.getName().getString());
        officers.put(player.getUUID(), officer);
        
        setDirty();
        
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§9§l║     ДОБРО ПОЖАЛОВАТЬ     ║"));
        player.sendSystemMessage(Component.literal("§9§l║     В ПОЛИЦИЮ!            ║"));
        player.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
        player.sendSystemMessage(officer.getFormattedInfo(this));
        player.sendSystemMessage(Component.literal(""));
        
        return true;
    }

    public boolean leavePolice(ServerPlayer player) {
        PoliceOfficer officer = officers.remove(player.getUUID());
        if (officer == null) {
            player.sendSystemMessage(Component.literal("§c✖ Вы не в полиции!"));
            return false;
        }
        
        setDirty();
        
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§c§l║     ВЫ ПОКИНУЛИ ПОЛИЦИЮ   ║"));
        player.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
        player.sendSystemMessage(Component.literal(""));
        
        return true;
    }

    // ====== НАЗНАЧЕНИЕ НАЧАЛЬНИКА ======

    public boolean setChief(ServerPlayer admin, ServerPlayer target) {
        PoliceOfficer officer = officers.get(target.getUUID());
        if (officer == null) {
            admin.sendSystemMessage(Component.literal("§c✖ Игрок не в полиции!"));
            return false;
        }
        
        if (chiefId != null) {
            PoliceOfficer oldChief = officers.get(chiefId);
            if (oldChief != null) {
                ServerPlayer oldChiefPlayer = admin.getServer().getPlayerList().getPlayer(chiefId);
                if (oldChiefPlayer != null) {
                    oldChiefPlayer.sendSystemMessage(Component.literal(" §c† Вы больше не начальник полиции"));
                }
            }
        }
        
        chiefId = target.getUUID();
        officer.rank = PoliceRank.GENERAL;
        setDirty();
        
        String message = 
            "§6§l╔══════════════════════════╗\n" +
            "§6§l║   НАЗНАЧЕН НАЧАЛЬНИК!    ║\n" +
            "§6§l╚══════════════════════════╝\n" +
            " §fНовый начальник полиции:\n" +
            " §e" + target.getName().getString() + " §f- " + officer.rank.getDisplayName();
        
        for (ServerPlayer p : admin.getServer().getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal(message));
        }
        
        target.sendSystemMessage(Component.literal(" §a✓ Вы назначены начальником полиции!"));
        
        return true;
    }

    // ====== ПОВЫШЕНИЕ/ПОНИЖЕНИЕ ======

    public boolean promote(ServerPlayer admin, ServerPlayer target) {
        PoliceOfficer officer = officers.get(target.getUUID());
        if (officer == null) {
            admin.sendSystemMessage(Component.literal("§c✖ Игрок не в полиции!"));
            return false;
        }
        
        if (!officer.rank.canPromote()) {
            admin.sendSystemMessage(Component.literal("§c✖ Это максимальный ранг!"));
            return false;
        }
        
        PoliceRank oldRank = officer.rank;
        officer.rank = officer.rank.getNext();
        setDirty();
        
        target.sendSystemMessage(Component.literal(""));
        target.sendSystemMessage(Component.literal("§e§l╔══════════════════════════╗"));
        target.sendSystemMessage(Component.literal("§e§l║        ПОВЫШЕНИЕ!         ║"));
        target.sendSystemMessage(Component.literal("§e§l╚══════════════════════════╝"));
        target.sendSystemMessage(Component.literal(" §f" + oldRank.getDisplayName() + " §f→ " + officer.rank.getDisplayName()));
        target.sendSystemMessage(Component.literal(" §fЗарплата: §a" + getSalaryForRank(officer.rank.getLevel()) + "₽"));
        target.sendSystemMessage(Component.literal(""));
        
        admin.sendSystemMessage(Component.literal(" §a✓ " + target.getName().getString() + " повышен до " + officer.rank.getDisplayName()));
        
        return true;
    }

    public boolean demote(ServerPlayer admin, ServerPlayer target) {
        PoliceOfficer officer = officers.get(target.getUUID());
        if (officer == null) {
            admin.sendSystemMessage(Component.literal("§c✖ Игрок не в полиции!"));
            return false;
        }
        
        if (target.getUUID().equals(chiefId)) {
            admin.sendSystemMessage(Component.literal("§c✖ Сначала снимите с должности начальника!"));
            return false;
        }
        
        if (officer.rank.getLevel() <= 1) {
            admin.sendSystemMessage(Component.literal("§c✖ Нельзя понизить рядового!"));
            return false;
        }
        
        PoliceRank oldRank = officer.rank;
        officer.rank = PoliceRank.getByLevel(officer.rank.getLevel() - 1);
        setDirty();
        
        target.sendSystemMessage(Component.literal(""));
        target.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
        target.sendSystemMessage(Component.literal("§c§l║        ПОНИЖЕНИЕ          ║"));
        target.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
        target.sendSystemMessage(Component.literal(" §f" + oldRank.getDisplayName() + " §f→ " + officer.rank.getDisplayName()));
        target.sendSystemMessage(Component.literal(" §fЗарплата: §a" + getSalaryForRank(officer.rank.getLevel()) + "₽"));
        target.sendSystemMessage(Component.literal(""));
        
        admin.sendSystemMessage(Component.literal(" §a✓ " + target.getName().getString() + " понижен до " + officer.rank.getDisplayName()));
        
        return true;
    }

    // ====== АРЕСТЫ ======

    public boolean canArrest(ServerPlayer officer) {
        PoliceOfficer pol = officers.get(officer.getUUID());
        if (pol == null) return false;
        
        Long lastArrest = arrestCooldowns.get(officer.getUUID());
        if (lastArrest != null) {
            long cooldown = 30 * 1000L;
            if (System.currentTimeMillis() - lastArrest < cooldown) {
                long remaining = (cooldown - (System.currentTimeMillis() - lastArrest)) / 1000;
                officer.sendSystemMessage(Component.literal(" §c⏳ Подождите " + remaining + " сек."));
                return false;
            }
        }
        
        return true;
    }

    public void registerArrest(ServerPlayer officer) {
        PoliceOfficer pol = officers.get(officer.getUUID());
        if (pol != null) {
            pol.arrestsMade++;
            arrestCooldowns.put(officer.getUUID(), System.currentTimeMillis());
            setDirty();
        }
    }

    // ====== ВЫПЛАТА ЗАРПЛАТ ======

    public int paySalaries() {
        int paid = 0;
        int totalAmount = 0;
        
        for (PoliceOfficer officer : officers.values()) {
            ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(officer.playerId);
            if (player != null) {
                int salary = getSalaryForRank(officer.rank.getLevel());
                EconomyUtils.depositToBank(player, salary);
                officer.totalSalaryPaid += salary;
                paid++;
                totalAmount += salary;
                
                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
                player.sendSystemMessage(Component.literal("§9§l║     ПОЛУЧЕНО ЖАЛОВАНЬЕ    ║"));
                player.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
                player.sendSystemMessage(Component.literal(" §fСумма: §a+" + salary + "₽"));
                player.sendSystemMessage(Component.literal(" §fРанг: " + officer.rank.getDisplayName()));
                player.sendSystemMessage(Component.literal(""));
            }
        }
        
        if (paid > 0) {
            setDirty();
            RussianMoneyMod.LOGGER.info("Выплачено жалованье {} полицейским на сумму {}₽", paid, totalAmount);
        }
        
        return paid;
    }

    // ====== ИНФОРМАЦИЯ ======

    public String getPoliceList() {
        if (officers.isEmpty()) {
            return "§7В полиции никого нет";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("§9§l╔═══════════════════════════════════╗\n");
        sb.append("§9§l║        ПОЛИЦИЯ СЕРВЕРА         ║\n");
        sb.append("§9§l╚═══════════════════════════════════╝\n");
        
        List<PoliceOfficer> sorted = officers.values().stream()
                .sorted((a, b) -> Integer.compare(b.rank.getLevel(), a.rank.getLevel()))
                .toList();
        
        for (PoliceOfficer officer : sorted) {
            String chiefMark = officer.playerId.equals(chiefId) ? " §6§l👮" : "";
            sb.append("§f┌────────────────────────────┐\n");
            sb.append("§f│ ").append(officer.rank.getDisplayName()).append(" §e").append(officer.playerName).append(chiefMark).append("\n");
            sb.append("§f│   §7Арестов: §b").append(officer.arrestsMade).append("\n");
            sb.append("§f│   §7Зарплата: §a").append(getSalaryForRank(officer.rank.getLevel())).append("₽\n");
            sb.append("§f└────────────────────────────┘\n");
        }
        
        return sb.toString();
    }

    public PoliceOfficer getOfficer(UUID playerId) {
        return officers.get(playerId);
    }

    public Collection<PoliceOfficer> getAllOfficers() {
        return officers.values();
    }

    public boolean isChief(UUID playerId) {
        return playerId.equals(chiefId);
    }

    // ====== СОХРАНЕНИЕ/ЗАГРУЗКА ======

    public void load(CompoundTag tag) {
        officers.clear();
        arrestCooldowns.clear();
        rankSalaries.clear();
        
        if (tag.contains("chief")) {
            try {
                chiefId = UUID.fromString(tag.getString("chief"));
            } catch (Exception e) {}
        }
        
        if (tag.contains("salaries")) {
            CompoundTag salTag = tag.getCompound("salaries");
            for (int i = 1; i <= 5; i++) {
                if (salTag.contains(String.valueOf(i))) {
                    rankSalaries.put(i, salTag.getInt(String.valueOf(i)));
                }
            }
        } else {
            rankSalaries.put(1, 500);
            rankSalaries.put(2, 1000);
            rankSalaries.put(3, 2000);
            rankSalaries.put(4, 3500);
            rankSalaries.put(5, 5000);
        }
        
        if (tag.contains("officers")) {
            CompoundTag offTag = tag.getCompound("officers");
            for (String key : offTag.getAllKeys()) {
                try {
                    CompoundTag ot = offTag.getCompound(key);
                    UUID uuid = UUID.fromString(key);
                    PoliceOfficer officer = new PoliceOfficer(
                        uuid,
                        ot.getString("name")
                    );
                    officer.rank = PoliceRank.getByLevel(ot.getInt("rank"));
                    officer.joinedAt = ot.getLong("joined");
                    officer.arrestsMade = ot.getInt("arrests");
                    officer.totalSalaryPaid = ot.getLong("salary_paid");
                    officers.put(uuid, officer);
                } catch (Exception e) {
                    RussianMoneyMod.LOGGER.error("Ошибка загрузки офицера: {}", e.getMessage());
                }
            }
        }
        
        if (tag.contains("cooldowns")) {
            CompoundTag cdTag = tag.getCompound("cooldowns");
            for (String key : cdTag.getAllKeys()) {
                try {
                    arrestCooldowns.put(UUID.fromString(key), cdTag.getLong(key));
                } catch (Exception e) {}
            }
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        if (chiefId != null) {
            tag.putString("chief", chiefId.toString());
        }

        CompoundTag salTag = new CompoundTag();
        for (Map.Entry<Integer, Integer> entry : rankSalaries.entrySet()) {
            salTag.putInt(String.valueOf(entry.getKey()), entry.getValue());
        }
        tag.put("salaries", salTag);

        CompoundTag offTag = new CompoundTag();
        for (Map.Entry<UUID, PoliceOfficer> entry : officers.entrySet()) {
            CompoundTag ot = new CompoundTag();
            PoliceOfficer o = entry.getValue();
            ot.putString("name", o.playerName);
            ot.putInt("rank", o.rank.getLevel());
            ot.putLong("joined", o.joinedAt);
            ot.putInt("arrests", o.arrestsMade);
            ot.putLong("salary_paid", o.totalSalaryPaid);
            offTag.put(entry.getKey().toString(), ot);
        }
        tag.put("officers", offTag);

        CompoundTag cdTag = new CompoundTag();
        for (Map.Entry<UUID, Long> entry : arrestCooldowns.entrySet()) {
            cdTag.putLong(entry.getKey().toString(), entry.getValue());
        }
        tag.put("cooldowns", cdTag);

        return tag;
    }

    public void addArrestBonus(ServerPlayer officer) {
        PoliceOfficer pol = officers.get(officer.getUUID());
        if (pol != null) {
            pol.arrestsMade++;
            
            int bonus = ConfigManager.getBonusPerArrest();
            int currentEarned = officer.getPersistentData().getInt("rm_police_shift_earned");
            officer.getPersistentData().putInt("rm_police_shift_earned", currentEarned + bonus);
            
            int arrests = officer.getPersistentData().getInt("rm_police_shift_arrests");
            officer.getPersistentData().putInt("rm_police_shift_arrests", arrests + 1);
            
            setDirty();
        }
    }

    private void ensureLoaded() {
        if (!ConfigManager.isLoaded()) {
            ConfigManager.loadConfigs();
        }
    }
}