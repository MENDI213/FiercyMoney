package com.mendi.russianmoneymod.core.config;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PrisonConfig extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_prison_config";

    // Настройки по умолчанию
    private int clicksNeeded = 20;       // количество кликов для разрушения стены
    private int baseChance = 20;         // базовый шанс выпадения отмычки (%)
    private int maxChance = 60;          // максимальный шанс (%)
    private int cooldownMs = 300;        // задержка между кликами (античит)

    // Статистика игроков (побеги)
    private final Map<UUID, Integer> escapeCounter = new HashMap<>();

    public static PrisonConfig get(Level level) {
        if (level.isClientSide) return new PrisonConfig();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new Factory<>(
                PrisonConfig::new,
                (tag, provider) -> {
                    PrisonConfig pc = new PrisonConfig();
                    pc.load(tag);
                    return pc;
                }
            ),
            DATA_NAME
        );
    }

    public PrisonConfig() {}

    // Геттеры и сеттеры
    public int getClicksNeeded() { return clicksNeeded; }
    public void setClicksNeeded(int clicks) {
        this.clicksNeeded = Math.max(1, Math.min(1000, clicks));
        setDirty();
    }

    public int getBaseChance() { return baseChance; }
    public void setBaseChance(int chance) {
        this.baseChance = Math.max(1, Math.min(100, chance));
        setDirty();
    }

    public int getMaxChance() { return maxChance; }
    public void setMaxChance(int chance) {
        this.maxChance = Math.max(baseChance, Math.min(100, chance));
        setDirty();
    }

    public int getCooldownMs() { return cooldownMs; }
    public void setCooldownMs(int ms) {
        this.cooldownMs = Math.max(50, Math.min(5000, ms));
        setDirty();
    }

    // Статистика побегов
    public int getPlayerEscapes(UUID playerId) {
        return escapeCounter.getOrDefault(playerId, 0);
    }

    public void addPlayerEscape(UUID playerId) {
        escapeCounter.put(playerId, getPlayerEscapes(playerId) + 1);
        setDirty();
    }

    public void resetPlayerStats(UUID playerId) {
        escapeCounter.remove(playerId);
        setDirty();
    }

    // Индивидуальный шанс игрока
    public int getPlayerChance(UUID playerId) {
        int escapes = getPlayerEscapes(playerId);
        return Math.min(baseChance + escapes, maxChance);
    }

    // Сохранение/загрузка
    public void load(CompoundTag tag) {
        this.clicksNeeded = tag.getInt("clicksNeeded");
        this.baseChance = tag.getInt("baseChance");
        this.maxChance = tag.getInt("maxChance");
        this.cooldownMs = tag.getInt("cooldownMs");

        if (tag.contains("escapeCounter")) {
            CompoundTag escapeTag = tag.getCompound("escapeCounter");
            for (String key : escapeTag.getAllKeys()) {
                try {
                    escapeCounter.put(UUID.fromString(key), escapeTag.getInt(key));
                } catch (Exception ignored) {}
            }
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("clicksNeeded", clicksNeeded);
        tag.putInt("baseChance", baseChance);
        tag.putInt("maxChance", maxChance);
        tag.putInt("cooldownMs", cooldownMs);

        CompoundTag escapeTag = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : escapeCounter.entrySet()) {
            escapeTag.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put("escapeCounter", escapeTag);

        return tag;
    }
}