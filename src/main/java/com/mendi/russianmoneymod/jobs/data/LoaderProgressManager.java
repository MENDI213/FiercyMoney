package com.mendi.russianmoneymod.jobs.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LoaderProgressManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_loader_progress";
    private final Map<UUID, LoaderProgress> progressMap = new HashMap<>();

    public static LoaderProgressManager get(Level level) {
        if (level.isClientSide) return new LoaderProgressManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(
                        LoaderProgressManager::new,
                        (tag, provider) -> {
                            LoaderProgressManager m = new LoaderProgressManager();
                            m.load(tag);
                            return m;
                        }
                ),
                DATA_NAME
        );
    }

    public LoaderProgress getOrCreate(UUID playerId) {
        return progressMap.computeIfAbsent(playerId, k -> new LoaderProgress());
    }

    public int getLevel(UUID playerId) {
        return getOrCreate(playerId).currentLevel;
    }

    public int getBoxesInLevel(UUID playerId) {
        return getOrCreate(playerId).boxesDelivered;
    }

    // ----- НОВЫЙ МЕТОД: установка уровня вручную -----
    public void setLevel(UUID playerId, int newLevel) {
        int maxLevel = ServerConfig.COMMON.loader.maxLevel.get();
        LoaderProgress prog = getOrCreate(playerId);
        prog.currentLevel = Math.max(1, Math.min(newLevel, maxLevel));
        prog.boxesDelivered = 0; // сброс прогресса для нового уровня
        setDirty();
        RussianMoneyMod.LOGGER.info("Игроку {} установлен уровень грузчика {}", playerId, prog.currentLevel);
    }

    public int addDeliveredBox(UUID playerId) {
        LoaderProgress prog = getOrCreate(playerId);
        prog.boxesDelivered++;
        int currentLevel = prog.currentLevel;
        List<? extends Integer> requirements = ServerConfig.COMMON.loader.levelUpRequirements.get();
        int maxLevel = ServerConfig.COMMON.loader.maxLevel.get();

        boolean leveledUp = false;

        if (currentLevel < maxLevel && currentLevel - 1 < requirements.size()) {
            int needed = requirements.get(currentLevel - 1);
            if (prog.boxesDelivered >= needed) {
                prog.currentLevel++;
                prog.boxesDelivered = 0;
                leveledUp = true;
            }
        }

        setDirty();

        if (leveledUp && prog.currentLevel == 3) {
            return -3; // специальный код для уведомления
        }

        List<? extends Integer> rewards = ServerConfig.COMMON.loader.levelRewards.get();
        int rewardIndex = Math.min(prog.currentLevel - 1, rewards.size() - 1);
        return rewards.get(rewardIndex);
    }

    public void load(CompoundTag tag) {
        progressMap.clear();
        CompoundTag all = tag.getCompound("data");
        for (String key : all.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                CompoundTag pt = all.getCompound(key);
                progressMap.put(uuid, LoaderProgress.load(pt));
            } catch (Exception ignored) {}
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag all = new CompoundTag();
        for (Map.Entry<UUID, LoaderProgress> entry : progressMap.entrySet()) {
            all.put(entry.getKey().toString(), entry.getValue().save());
        }
        tag.put("data", all);
        return tag;
    }
}