package com.mendi.russianmoneymod.faction.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.util.EconomyUtils;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class FactionSystem extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_factions";
    private final Map<String, Faction> factions = new HashMap<>();
    private final Map<UUID, String> playerFaction = new HashMap<>();
    private final Map<String, Set<UUID>> invites = new HashMap<>();

    // Геттеры для доступа из других классов
    public Map<String, Faction> getFactions() {
        return factions;
    }
    
    public int getFactionCount() {
        return factions.size();
    }
    
    public Faction getFaction(String name) {
        return factions.get(name);
    }
    
    public String getPlayerFaction(UUID playerId) {
        return playerFaction.get(playerId);
    }
    
    public boolean hasInvite(UUID playerId, String factionName) {
        Set<UUID> inv = invites.get(factionName);
        return inv != null && inv.contains(playerId);
    }

    public static FactionSystem get(Level level) {
        if (level.isClientSide) return new FactionSystem();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                FactionSystem::new,
                (tag, provider) -> {
                    FactionSystem fs = new FactionSystem();
                    fs.load(tag);
                    return fs;
                }
            ),
            DATA_NAME
        );
    }

    public FactionSystem() {}

    public FactionSystem(CompoundTag tag) {
        load(tag);
        RussianMoneyMod.LOGGER.info("FactionSystem загружен из NBT");
    }

    public static class Faction {
        public String name;
        public int salary;
        public final Set<UUID> members = new HashSet<>();
        public long createdAt;
        public String createdBy;
        public UUID leader;
        
        public Faction(String name, int salary, ServerPlayer creator) {
            this.name = name;
            this.salary = salary;
            this.createdAt = System.currentTimeMillis();
            this.createdBy = creator != null ? creator.getName().getString() : "Unknown";
        }
        
        public String getFormattedInfo() {
            StringBuilder sb = new StringBuilder();
            sb.append("§6§l╔══════════════════════════╗\n");
            sb.append("§6§l║     ИНФОРМАЦИЯ О ФРАКЦИИ  ║\n");
            sb.append("§6§l╚══════════════════════════╝\n");
            sb.append("§f┌────────────────────────────┐\n");
            sb.append("§f│ §7Название: §e").append(name).append("\n");
            sb.append("§f│ §7Зарплата: §a").append(salary).append("₽\n");
            sb.append("§f│ §7Участников: §b").append(members.size()).append("\n");
            sb.append("§f│ §7Создана: §7").append(createdBy).append("\n");
            sb.append("§f└────────────────────────────┘\n");
            return sb.toString();
        }
    }

    // ====== АДМИН КОМАНДЫ ======
    
    public boolean createFaction(String name, int salary, ServerPlayer creator) {
        if (factions.containsKey(name)) {
            creator.sendSystemMessage(Component.literal(" §c✖ Фракция с таким названием уже существует!"));
            return false;
        }
        
        factions.put(name, new Faction(name, salary, creator));
        setDirty();
        
        // Красивое сообщение о создании
        creator.sendSystemMessage(Component.literal(""));
        creator.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
        creator.sendSystemMessage(Component.literal("§a§l║     ФРАКЦИЯ СОЗДАНА!     ║"));
        creator.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
        creator.sendSystemMessage(Component.literal(" §fНазвание: §e" + name));
        creator.sendSystemMessage(Component.literal(" §fЗарплата: §a" + salary + "₽"));
        creator.sendSystemMessage(Component.literal(""));
        
        RussianMoneyMod.LOGGER.info("Фракция {} создана администратором {}", name, creator.getName().getString());
        return true;
    }

    public boolean deleteFaction(String name) {
        Faction f = factions.remove(name);
        if (f == null) return false;
        
        // Оповещаем всех участников
        for (UUID uid : f.members) {
            playerFaction.remove(uid);
            ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(uid);
            if (player != null) {
                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
                player.sendSystemMessage(Component.literal("§c§l║     ФРАКЦИЯ РАСПУЩЕНА    ║"));
                player.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
                player.sendSystemMessage(Component.literal(" §7Фракция §c" + name + " §7была распущена"));
                player.sendSystemMessage(Component.literal(""));
            }
        }
        
        invites.remove(name);
        setDirty();
        return true;
    }

    public boolean invitePlayer(ServerPlayer inviter, String factionName, ServerPlayer target) {
        if (!factions.containsKey(factionName)) {
            inviter.sendSystemMessage(Component.literal(" §c✖ Фракция не найдена!"));
            return false;
        }
        
        invites.computeIfAbsent(factionName, k -> new HashSet<>()).add(target.getUUID());
        setDirty();
        
        // Красивое приглашение
        inviter.sendSystemMessage(Component.literal(""));
        inviter.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
        inviter.sendSystemMessage(Component.literal("§a§l║     ПРИГЛАШЕНИЕ          ║"));
        inviter.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
        inviter.sendSystemMessage(Component.literal(" §fИгрок: §e" + target.getName().getString()));
        inviter.sendSystemMessage(Component.literal(" §fФракция: §e" + factionName));
        inviter.sendSystemMessage(Component.literal(" §a✓ Приглашение отправлено!"));
        inviter.sendSystemMessage(Component.literal(""));
        
        target.sendSystemMessage(Component.literal(""));
        target.sendSystemMessage(Component.literal("§e§l╔══════════════════════════╗"));
        target.sendSystemMessage(Component.literal("§e§l║     ПРИГЛАШЕНИЕ ВО ФРАКЦИЮ║"));
        target.sendSystemMessage(Component.literal("§e§l╚══════════════════════════╝"));
        target.sendSystemMessage(Component.literal(" §fВас пригласили в §e" + factionName));
        target.sendSystemMessage(Component.literal(" §fЗарплата: §a" + factions.get(factionName).salary + "₽"));
        target.sendSystemMessage(Component.literal(""));
        target.sendSystemMessage(Component.literal(" §a/f join " + factionName + " §7- принять"));
        target.sendSystemMessage(Component.literal(" §7Приглашение действует 5 минут"));
        target.sendSystemMessage(Component.literal(""));
        
        return true;
    }

    public boolean kickPlayer(ServerPlayer kicker, String factionName, ServerPlayer target) {
        Faction f = factions.get(factionName);
        if (f == null) {
            kicker.sendSystemMessage(Component.literal(" §c✖ Фракция не найдена!"));
            return false;
        }
        
        if (!f.members.contains(target.getUUID())) {
            kicker.sendSystemMessage(Component.literal(" §c✖ Игрок не состоит во фракции!"));
            return false;
        }
        
        f.members.remove(target.getUUID());
        playerFaction.remove(target.getUUID());
        setDirty();
        
        kicker.sendSystemMessage(Component.literal(" §a✓ Игрок §e" + target.getName().getString() + " §aисключён"));
        
        target.sendSystemMessage(Component.literal(""));
        target.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
        target.sendSystemMessage(Component.literal("§c§l║     ИСКЛЮЧЕНИЕ ИЗ ФРАКЦИИ ║"));
        target.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
        target.sendSystemMessage(Component.literal(" §fВас исключили из §c" + factionName));
        target.sendSystemMessage(Component.literal(""));
        
        return true;
    }

    public boolean setSalary(String factionName, int salary) {
        Faction f = factions.get(factionName);
        if (f == null) return false;
        
        int oldSalary = f.salary;
        f.salary = salary;
        setDirty();
        
        // Оповещаем участников
        for (UUID uid : f.members) {
            ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(uid);
            if (player != null) {
                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("§e§l╔══════════════════════════╗"));
                player.sendSystemMessage(Component.literal("§e§l║     ИЗМЕНЕНИЕ ЗАРПЛАТЫ    ║"));
                player.sendSystemMessage(Component.literal("§e§l╚══════════════════════════╝"));
                player.sendSystemMessage(Component.literal(" §fФракция: §e" + factionName));
                player.sendSystemMessage(Component.literal(" §fБыло: §7" + oldSalary + "₽"));
                player.sendSystemMessage(Component.literal(" §fСтало: §a" + salary + "₽"));
                player.sendSystemMessage(Component.literal(""));
            }
        }
        
        return true;
    }

    // ====== ИГРОК КОМАНДЫ ======

    public boolean joinFaction(ServerPlayer player, String factionName) {
        Set<UUID> inv = invites.get(factionName);
        if (inv == null || !inv.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal(" §c✖ У вас нет приглашения в эту фракцию!"));
            return false;
        }
        
        Faction f = factions.get(factionName);
        if (f == null) {
            player.sendSystemMessage(Component.literal(" §c✖ Фракция больше не существует!"));
            return false;
        }
        
        leaveFaction(player);
        f.members.add(player.getUUID());
        playerFaction.put(player.getUUID(), factionName);
        inv.remove(player.getUUID());
        setDirty();
        
        // Красивое сообщение о вступлении
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§a§l║     ВЫ ВСТУПИЛИ ВО ФРАКЦИЮ║"));
        player.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
        player.sendSystemMessage(Component.literal(" §fНазвание: §e" + factionName));
        player.sendSystemMessage(Component.literal(" §fЗарплата: §a" + f.salary + "₽"));
        player.sendSystemMessage(Component.literal(""));
        
        // Оповещаем остальных участников
        for (UUID uid : f.members) {
            if (!uid.equals(player.getUUID())) {
                ServerPlayer member = RussianMoneyMod.getServer().getPlayerList().getPlayer(uid);
                if (member != null) {
                    member.sendSystemMessage(Component.literal(" §a✓ Игрок §e" + player.getName().getString() + " §aприсоединился к фракции!"));
                }
            }
        }
        
        return true;
    }

    public boolean leaveFaction(ServerPlayer player) {
        String fname = playerFaction.remove(player.getUUID());
        if (fname == null) {
            player.sendSystemMessage(Component.literal(" §c✖ Вы не состоите во фракции!"));
            return false;
        }
        
        Faction f = factions.get(fname);
        if (f != null) {
            f.members.remove(player.getUUID());
            setDirty();
            
            // Оповещаем остальных
            for (UUID uid : f.members) {
                ServerPlayer member = RussianMoneyMod.getServer().getPlayerList().getPlayer(uid);
                if (member != null) {
                    member.sendSystemMessage(Component.literal(" §c✖ Игрок §e" + player.getName().getString() + " §cпокинул фракцию"));
                }
            }
        }
        
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§c§l║     ВЫ ПОКИНУЛИ ФРАКЦИЮ   ║"));
        player.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
        player.sendSystemMessage(Component.literal(" §fВы покинули §c" + fname));
        player.sendSystemMessage(Component.literal(""));
        
        return true;
    }

    // ====== ЗАРПЛАТЫ ======

    public int paySalaries() {
        int count = 0;
        int totalPaid = 0;
        
        for (Faction f : factions.values()) {
            if (f.salary <= 0) continue;
            
            for (UUID uid : f.members) {
                ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(uid);
                if (player != null) {
                    EconomyUtils.depositToBank(player, f.salary);
                    count++;
                    totalPaid += f.salary;
                    
                    player.sendSystemMessage(Component.literal(""));
                    player.sendSystemMessage(Component.literal("§e§l╔══════════════════════════╗"));
                    player.sendSystemMessage(Component.literal("§e§l║     НАЧИСЛЕНИЕ ЗАРПЛАТЫ   ║"));
                    player.sendSystemMessage(Component.literal("§e§l╚══════════════════════════╝"));
                    player.sendSystemMessage(Component.literal(" §fФракция: §e" + f.name));
                    player.sendSystemMessage(Component.literal(" §fСумма: §a+" + f.salary + "₽"));
                    player.sendSystemMessage(Component.literal(""));
                }
            }
        }
        
        if (count > 0) {
            RussianMoneyMod.LOGGER.info("Выплачено зарплат: {} игрокам на сумму {}₽", count, totalPaid);
            setDirty();
        }
        
        return count;
    }

    // ====== ИНФОРМАЦИЯ ======

    public String getFactionsList() {
        if (factions.isEmpty()) {
            return "§7На сервере пока нет фракций";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("§6§l╔══════════════════════════╗\n");
        sb.append("§6§l║     СПИСОК ФРАКЦИЙ       ║\n");
        sb.append("§6§l╚══════════════════════════╝\n");
        
        int i = 1;
        for (Faction f : factions.values()) {
            sb.append("§f┌────────────────────────────┐\n");
            sb.append("§f│ §7").append(i++).append(". §e").append(f.name).append("\n");
            sb.append("§f│   §7Зарплата: §a").append(f.salary).append("₽\n");
            sb.append("§f│   §7Участников: §b").append(f.members.size()).append("\n");
            sb.append("§f└────────────────────────────┘\n");
        }
        
        return sb.toString();
    }

    public String getFactionInfo(String name) {
        Faction f = factions.get(name);
        if (f == null) return "§cФракция не найдена";
        
        StringBuilder sb = new StringBuilder();
        sb.append("§6§l╔══════════════════════════╗\n");
        sb.append("§6§l║     ИНФОРМАЦИЯ О ФРАКЦИИ  ║\n");
        sb.append("§6§l╚══════════════════════════╝\n");
        sb.append("§f┌────────────────────────────┐\n");
        sb.append("§f│ §7Название: §e").append(f.name).append("\n");
        sb.append("§f│ §7Зарплата: §a").append(f.salary).append("₽\n");
        sb.append("§f│ §7Создатель: §7").append(f.createdBy).append("\n");
        sb.append("§f├────────────────────────────┤\n");
        sb.append("§f│ §7Участников: §b").append(f.members.size()).append("\n");
        
        if (!f.members.isEmpty()) {
            sb.append("§f├────────────────────────────┤\n");
            sb.append("§f│ §7Состав:\n");
            int i = 1;
            for (UUID uid : f.members) {
                ServerPlayer player = RussianMoneyMod.getServer() != null ? 
                    RussianMoneyMod.getServer().getPlayerList().getPlayer(uid) : null;
                if (player != null) {
                    sb.append("§f│   ").append(i++).append(". §e").append(player.getName().getString()).append("\n");
                } else {
                    sb.append("§f│   ").append(i++).append(". §7Офлайн игрок\n");
                }
            }
        }
        
        sb.append("§f└────────────────────────────┘\n");
        
        return sb.toString();
    }

    public String getMyFaction(ServerPlayer player) {
        String fname = playerFaction.get(player.getUUID());
        if (fname == null) {
            return "§7Вы не состоите во фракции";
        }
        
        Faction f = factions.get(fname);
        if (f == null) return "§cОшибка: фракция не найдена";
        
        return f.getFormattedInfo();
    }

    // ====== СОХРАНЕНИЕ/ЗАГРУЗКА ======

    public void load(CompoundTag tag) {
        factions.clear(); 
        playerFaction.clear(); 
        invites.clear();
        
        // Загружаем фракции
        if (tag.contains("factions")) {
            CompoundTag fTag = tag.getCompound("factions");
            for (String key : fTag.getAllKeys()) {
                CompoundTag ft = fTag.getCompound(key);
                
                // Создаем фракцию с заглушкой creator (он не важен при загрузке)
                Faction f = new Faction(key, ft.getInt("salary"), null);
                
                // Загружаем дополнительные поля
                if (ft.contains("createdAt")) {
                    f.createdAt = ft.getLong("createdAt");
                }
                if (ft.contains("createdBy")) {
                    f.createdBy = ft.getString("createdBy");
                }
                
                // Загружаем участников
                if (ft.contains("members")) {
                    ListTag membersList = ft.getList("members", Tag.TAG_STRING);
                    for (Tag t : membersList) {
                        try {
                            UUID uid = UUID.fromString(t.getAsString());
                            f.members.add(uid);
                        } catch (Exception e) {
                            RussianMoneyMod.LOGGER.error("Ошибка загрузки UUID участника: {}", t.getAsString());
                        }
                    }
                }
                
                factions.put(key, f);
            }
        }
        
        // Загружаем привязку игроков к фракциям
        if (tag.contains("playerFaction")) {
            CompoundTag pTag = tag.getCompound("playerFaction");
            for (String key : pTag.getAllKeys()) {
                try {
                    UUID uid = UUID.fromString(key);
                    String fname = pTag.getString(key);
                    playerFaction.put(uid, fname);
                } catch (Exception e) {
                    RussianMoneyMod.LOGGER.error("Ошибка загрузки playerFaction: {}", key);
                }
            }
        }
        
        // Загружаем приглашения
        if (tag.contains("invites")) {
            CompoundTag iTag = tag.getCompound("invites");
            for (String key : iTag.getAllKeys()) {
                ListTag list = iTag.getList(key, Tag.TAG_STRING);
                Set<UUID> set = new HashSet<>();
                for (Tag t : list) {
                    try {
                        set.add(UUID.fromString(t.getAsString()));
                    } catch (Exception e) {
                        RussianMoneyMod.LOGGER.error("Ошибка загрузки invite: {}", t.getAsString());
                    }
                }
                invites.put(key, set);
            }
        }
        
        // Восстанавливаем playerFaction из members если нужно
        if (playerFaction.isEmpty()) {
            for (Faction f : factions.values()) {
                for (UUID uid : f.members) {
                    playerFaction.put(uid, f.name);
                }
            }
        }
        
        RussianMoneyMod.LOGGER.info("Загружено фракций: {}", factions.size());
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag fTag = new CompoundTag();
        
        for (Faction f : factions.values()) {
            CompoundTag ft = new CompoundTag();
            ft.putInt("salary", f.salary);
            ft.putLong("createdAt", f.createdAt);
            ft.putString("createdBy", f.createdBy != null ? f.createdBy : "");
            
            // Сохраняем участников
            ListTag membersList = new ListTag();
            for (UUID uid : f.members) {
                membersList.add(StringTag.valueOf(uid.toString()));
            }
            ft.put("members", membersList);
            
            fTag.put(f.name, ft);
        }
        tag.put("factions", fTag);

        // Сохраняем приглашения
        CompoundTag iTag = new CompoundTag();
        for (Map.Entry<String, Set<UUID>> entry : invites.entrySet()) {
            ListTag invitesList = new ListTag();
            for (UUID uid : entry.getValue()) {
                invitesList.add(StringTag.valueOf(uid.toString()));
            }
            iTag.put(entry.getKey(), invitesList);
        }
        tag.put("invites", iTag);
        
        // Сохраняем привязку игроков к фракциям
        CompoundTag pTag = new CompoundTag();
        for (Map.Entry<UUID, String> entry : playerFaction.entrySet()) {
            pTag.putString(entry.getKey().toString(), entry.getValue());
        }
        tag.put("playerFaction", pTag);
        
        // Логируем для отладки
        RussianMoneyMod.LOGGER.info("Сохранено фракций: {}", factions.size());
        
        return tag;
    }
}