package com.mendi.russianmoneymod.advent;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.config.AdventCalendarConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.TimeUnit;

public class AdventCalendarManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_advent";
    private final Map<UUID, AdventCalendarPlayerData> playerDataMap = new HashMap<>();
    private List<AdventCalendarReward> globalRewards = new ArrayList<>();

    public static AdventCalendarManager get(Level level) {
        if (level.isClientSide) return new AdventCalendarManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                AdventCalendarManager::new,
                (tag, provider) -> {
                    AdventCalendarManager mgr = new AdventCalendarManager();
                    mgr.load(tag);
                    return mgr;
                }
            ),
            DATA_NAME
        );
    }

    public void loadConfigRewards() {
        if (!AdventCalendarConfig.isLoaded()) {
            // Конфиг ещё не готов – используем заглушку
            globalRewards = getDefaultRewards();
            return;
        }
        globalRewards.clear();
        List<? extends String> rewardStrings = AdventCalendarConfig.COMMON.rewards.get();
        for (String str : rewardStrings) {
            if (str == null || str.isEmpty()) continue;
            globalRewards.add(AdventCalendarReward.fromString(str));
        }
        while (globalRewards.size() < 30) {
            globalRewards.add(AdventCalendarReward.fromString("minecraft:stick:1"));
        }
        setDirty();
    }

    private List<AdventCalendarReward> getDefaultRewards() {
        List<AdventCalendarReward> def = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            def.add(AdventCalendarReward.fromString("minecraft:stick:1:День " + i));
        }
        return def;
    }

    public List<AdventCalendarReward> getShuffledRewards(UUID playerId) {
        if (globalRewards.isEmpty()) {
            loadConfigRewards();
        }
        List<AdventCalendarReward> copy = new ArrayList<>(globalRewards);
        Random rnd = new Random(playerId.hashCode());
        Collections.shuffle(copy, rnd);
        return copy;
    }

    public AdventCalendarPlayerData getOrCreatePlayerData(UUID playerId) {
        return playerDataMap.computeIfAbsent(playerId, AdventCalendarPlayerData::new);
    }

    public boolean canOpenDay(ServerPlayer player, int dayIndex) {
        if (!AdventCalendarConfig.isLoaded()) return false;
        if (!AdventCalendarConfig.COMMON.enabled.get()) return false;
        AdventCalendarPlayerData data = getOrCreatePlayerData(player.getUUID());
        if (data.isOpened(dayIndex)) return false;
        if (dayIndex != data.getNextDayIndex()) return false;
        long last = data.getLastOpenTime();
        long requiredMillis = TimeUnit.HOURS.toMillis(AdventCalendarConfig.COMMON.requiredOnlineHours.get());
        if (last == 0) return true;
        return System.currentTimeMillis() - last >= requiredMillis;
    }

    public boolean openDay(ServerPlayer player, int dayIndex) {
        if (!canOpenDay(player, dayIndex)) return false;
        AdventCalendarPlayerData data = getOrCreatePlayerData(player.getUUID());
        List<AdventCalendarReward> shuffled = getShuffledRewards(player.getUUID());
        if (dayIndex >= shuffled.size()) return false;
        AdventCalendarReward reward = shuffled.get(dayIndex);
        ItemStack stack = reward.createStack();
        boolean added = player.getInventory().add(stack);
        if (!added) {
            player.drop(stack, false);
        }
        data.setOpened(dayIndex);
        setDirty();

        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
            "§a🎁 Вы открыли день " + (dayIndex+1) + "! Получено: " + stack.getHoverName().getString()
        ));
        return true;
    }

    public List<Boolean> getOpenedStatus(UUID playerId) {
        AdventCalendarPlayerData data = getOrCreatePlayerData(playerId);
        List<Boolean> status = new ArrayList<>(30);
        for (int i = 0; i < 30; i++) {
            status.add(data.isOpened(i));
        }
        return status;
    }

    public long getRemainingMillisForNext(UUID playerId) {
        if (!AdventCalendarConfig.isLoaded()) return 0;
        AdventCalendarPlayerData data = getOrCreatePlayerData(playerId);
        if (!data.canOpenNext()) return 0;
        if (data.getLastOpenTime() == 0) return 0;
        long required = TimeUnit.HOURS.toMillis(AdventCalendarConfig.COMMON.requiredOnlineHours.get());
        long passed = System.currentTimeMillis() - data.getLastOpenTime();
        long remaining = required - passed;
        return remaining > 0 ? remaining : 0;
    }

    public void resetPlayer(UUID playerId) {
        playerDataMap.remove(playerId);
        setDirty();
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, AdventCalendarPlayerData> entry : playerDataMap.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putUUID("uuid", entry.getKey());
            entryTag.put("data", entry.getValue().serialize());
            list.add(entryTag);
        }
        tag.put("players", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        playerDataMap.clear();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entryTag = list.getCompound(i);
            UUID uuid = entryTag.getUUID("uuid");
            CompoundTag dataTag = entryTag.getCompound("data");
            AdventCalendarPlayerData data = AdventCalendarPlayerData.deserialize(uuid, dataTag);
            playerDataMap.put(uuid, data);
        }
        loadConfigRewards();
    }
}