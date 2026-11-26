package com.mendi.russianmoneymod.police.search;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import com.mendi.russianmoneymod.police.search.*;

import java.util.*;

public class SearchManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_search";

    // Храним изъятые предметы: UUID игрока -> список предметов с ID
    private final Map<UUID, List<SeizedItem>> seizedItems = new HashMap<>();
    // Храним кто изъял: UUID игрока -> UUID полицейского
    private final Map<UUID, UUID> seizedBy = new HashMap<>();

    public Map<UUID, List<SeizedItem>> getSeizedItemsMap() {
        return seizedItems;
    }

    public void clearSeizedItems(UUID playerId) {
        seizedItems.remove(playerId);
        seizedBy.remove(playerId);
        setDirty();
    }

    public static class SeizedItem {
        public final String id; // уникальный ID предмета
        public final ItemStack stack;
        public final long seizedAt;
        public final String seizedBy;

        public SeizedItem(ItemStack stack, String seizedBy) {
            this.id = UUID.randomUUID().toString().substring(0, 8);
            this.stack = stack.copy();
            this.seizedAt = System.currentTimeMillis();
            this.seizedBy = seizedBy;
        }

        public SeizedItem(CompoundTag tag, HolderLookup.Provider provider) {
            this.id = tag.getString("id");
            this.stack = ItemStack.parse(provider, tag.getCompound("stack")).orElse(ItemStack.EMPTY);
            this.seizedAt = tag.getLong("seizedAt");
            this.seizedBy = tag.getString("seizedBy");
        }

        public CompoundTag save(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", id);
            tag.put("stack", stack.save(provider));
            tag.putLong("seizedAt", seizedAt);
            tag.putString("seizedBy", seizedBy);
            return tag;
        }
    }

    public static SearchManager get(Level level) {
        if (level.isClientSide) return new SearchManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                SearchManager::new,
                SearchManager::load
            ),
            DATA_NAME
        );
    }

    // ===== СОХРАНЕНИЕ ИЗЪЯТЫХ ПРЕДМЕТОВ =====

    public void seizeItems(ServerPlayer officer, ServerPlayer suspect, List<ItemStack> items) {
        UUID suspectId = suspect.getUUID();
        List<SeizedItem> list = seizedItems.computeIfAbsent(suspectId, k -> new ArrayList<>());
        seizedBy.put(suspectId, officer.getUUID());

        for (ItemStack item : items) {
            if (!item.isEmpty()) {
                list.add(new SeizedItem(item, officer.getName().getString()));
            }
        }
        setDirty();

        officer.sendSystemMessage(Component.literal("§a✓ Изъято " + items.size() + " предметов у §e" + suspect.getName().getString()));
        suspect.sendSystemMessage(Component.literal("§c✖ У вас изъято " + items.size() + " предметов полицией!"));
    }

    public List<SeizedItem> getSeizedItems(UUID playerId) {
        return seizedItems.getOrDefault(playerId, Collections.emptyList());
    }

    public boolean hasSeizedItems(UUID playerId) {
        return seizedItems.containsKey(playerId) && !seizedItems.get(playerId).isEmpty();
    }

    public SeizedItem getSeizedItem(UUID playerId, String itemId) {
        List<SeizedItem> items = seizedItems.get(playerId);
        if (items == null) return null;
        for (SeizedItem item : items) {
            if (item.id.equals(itemId)) {
                return item;
            }
        }
        return null;
    }

    // ===== ВОЗВРАТ ПРЕДМЕТОВ =====

    public boolean returnItem(ServerPlayer admin, UUID playerId, String itemId) {
        List<SeizedItem> items = seizedItems.get(playerId);
        if (items == null) return false;

        SeizedItem target = null;
        for (SeizedItem item : items) {
            if (item.id.equals(itemId)) {
                target = item;
                break;
            }
        }

        if (target == null) return false;

        items.remove(target);
        if (items.isEmpty()) {
            seizedItems.remove(playerId);
            seizedBy.remove(playerId);
        }
        setDirty();

        // Возвращаем предмет в инвентарь игрока
        ServerPlayer player = getPlayer(playerId);
        if (player != null) {
            if (!player.getInventory().add(target.stack)) {
                player.drop(target.stack, false);
            }
            player.sendSystemMessage(Component.literal("§a✓ Вам возвращён предмет: " + target.stack.getDisplayName().getString()));
        }

        admin.sendSystemMessage(Component.literal("§a✓ Предмет возвращён игроку " + getPlayerName(playerId)));
        return true;
    }

    public boolean returnAllItems(ServerPlayer admin, UUID playerId) {
        List<SeizedItem> items = seizedItems.remove(playerId);
        if (items == null || items.isEmpty()) {
            admin.sendSystemMessage(Component.literal("§c✖ У игрока нет изъятых предметов!"));
            return false;
        }

        seizedBy.remove(playerId);
        ServerPlayer player = getPlayer(playerId);
        for (SeizedItem item : items) {
            if (player != null) {
                if (!player.getInventory().add(item.stack)) {
                    player.drop(item.stack, false);
                }
            }
        }
        setDirty();

        admin.sendSystemMessage(Component.literal("§a✓ Все предметы возвращены игроку " + getPlayerName(playerId)));
        if (player != null) {
            player.sendSystemMessage(Component.literal("§a✓ Вам возвращены все изъятые предметы!"));
        }
        return true;
    }

    // ===== АДМИН КОМАНДЫ =====

    public String getSeizedList(UUID playerId) {
        List<SeizedItem> items = seizedItems.get(playerId);
        if (items == null || items.isEmpty()) {
            return "§7У игрока нет изъятых предметов";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("§6§l╔═══════════════════════════════════════════════╗\n");
        sb.append("§6§l║        ИЗЪЯТЫЕ ПРЕДМЕТЫ                     ║\n");
        sb.append("§6§l╚═══════════════════════════════════════════════╝\n");
        sb.append("§f┌─────────────────────────────────────────────────┐\n");
        sb.append("§f│ §7Игрок: §e").append(getPlayerName(playerId)).append("\n");
        sb.append("§f│ §7Изъял: §e").append(seizedBy.containsKey(playerId) ? 
            getPlayerName(seizedBy.get(playerId)) : "Неизвестно").append("\n");
        sb.append("§f├─────────────────────────────────────────────────┤\n");

        int i = 1;
        for (SeizedItem item : items) {
            String name = item.stack.getDisplayName().getString();
            if (name.length() > 30) name = name.substring(0, 27) + "...";
            sb.append("§f│ ").append(i++).append(". ")
              .append(name)
              .append(" §7x").append(item.stack.getCount())
              .append(" §7(ID: §e").append(item.id).append("§7)\n");
        }

        sb.append("§f└─────────────────────────────────────────────────┘\n");
        sb.append("§7Для возврата: §e/returnitem <ID>");
        return sb.toString();
    }

    public String getAllSeizedList() {
        if (seizedItems.isEmpty()) {
            return "§7Нет изъятых предметов";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("§6§l╔═══════════════════════════════════════════════╗\n");
        sb.append("§6§l║        ВСЕ ИЗЪЯТЫЕ ПРЕДМЕТЫ                 ║\n");
        sb.append("§6§l╚═══════════════════════════════════════════════╝\n");

        for (Map.Entry<UUID, List<SeizedItem>> entry : seizedItems.entrySet()) {
            UUID playerId = entry.getKey();
            List<SeizedItem> items = entry.getValue();
            sb.append("§f┌─────────────────────────────────────────────────┐\n");
            sb.append("§f│ §7Игрок: §e").append(getPlayerName(playerId)).append("\n");
            sb.append("§f│ §7Изъял: §e").append(seizedBy.containsKey(playerId) ? 
                getPlayerName(seizedBy.get(playerId)) : "Неизвестно").append("\n");
            sb.append("§f│ §7Предметов: §e").append(items.size()).append("\n");
            sb.append("§f└─────────────────────────────────────────────────┘\n");
        }

        return sb.toString();
    }

    // ===== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ =====

    private ServerPlayer getPlayer(UUID uuid) {
        if (RussianMoneyMod.getServer() == null) return null;
        return RussianMoneyMod.getServer().getPlayerList().getPlayer(uuid);
    }

    private String getPlayerName(UUID uuid) {
        if (RussianMoneyMod.getServer() == null) return "Неизвестно";
        ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(uuid);
        if (player != null) return player.getName().getString();
        // Проверяем оффлайн кэш
        var profile = RussianMoneyMod.getServer().getProfileCache().get(uuid);
        return profile.map(p -> p.getName()).orElse("Неизвестно");
    }

    // ===== СОХРАНЕНИЕ =====

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag data = new CompoundTag();
        
        for (Map.Entry<UUID, List<SeizedItem>> entry : seizedItems.entrySet()) {
            ListTag list = new ListTag();
            for (SeizedItem item : entry.getValue()) {
                list.add(item.save(provider));
            }
            data.put(entry.getKey().toString(), list);
        }
        tag.put("seizedItems", data);

        CompoundTag byTag = new CompoundTag();
        for (Map.Entry<UUID, UUID> entry : seizedBy.entrySet()) {
            byTag.putUUID(entry.getKey().toString(), entry.getValue());
        }
        tag.put("seizedBy", byTag);

        return tag;
    }

    public static SearchManager load(CompoundTag tag, HolderLookup.Provider provider) {
        SearchManager sm = new SearchManager();
        if (tag.contains("seizedItems")) {
            CompoundTag data = tag.getCompound("seizedItems");
            for (String key : data.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(key);
                    ListTag list = data.getList(key, Tag.TAG_COMPOUND);
                    List<SeizedItem> items = new ArrayList<>();
                    for (Tag t : list) {
                        items.add(new SeizedItem((CompoundTag) t, provider));
                    }
                    sm.seizedItems.put(playerId, items);
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("seizedBy")) {
            CompoundTag byTag = tag.getCompound("seizedBy");
            for (String key : byTag.getAllKeys()) {
                try {
                    sm.seizedBy.put(UUID.fromString(key), byTag.getUUID(key));
                } catch (Exception ignored) {}
            }
        }

        return sm;
    }
}