package com.mendi.russianmoneymod.passport;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.jail.data.JailSystem;
import com.mendi.russianmoneymod.wanted.data.WantedSystem;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PassportManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_passports";

    private final Map<UUID, PassportData> passports = new HashMap<>();

    public static PassportManager get(Level level) {
        if (level.isClientSide) return new PassportManager();
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                PassportManager::new,
                (tag, provider) -> {
                    PassportManager pm = new PassportManager();
                    pm.load(tag);
                    return pm;
                }
            ),
            DATA_NAME
        );
    }

    // ===== ПОЛУЧЕНИЕ ПАСПОРТА =====
    public PassportData getOrCreate(UUID playerId, String playerName) {
        PassportData data = passports.get(playerId);
        if (data == null) {
            data = new PassportData(playerId, playerName);
            passports.put(playerId, data);
            setDirty();
        }
        return data;
    }

    public PassportData get(UUID playerId) {
        return passports.get(playerId);
    }

    public boolean hasPassport(UUID playerId) {
        return passports.containsKey(playerId);
    }

    // ===== ОБНОВЛЕНИЕ ВРЕМЕНИ =====
    public void updatePlayTime(ServerPlayer player) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        long now = System.currentTimeMillis();
        long diff = (now - data.getLastPlayTime()) / 1000;
        if (diff > 0) {
            data.addPlayTime(diff);
            data.setLastPlayTime(now);
            setDirty();
        }
    }

    public void resetPlayTime(ServerPlayer player) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        data.setLastPlayTime(System.currentTimeMillis());
        setDirty();
    }

    // ===== ЗАПИСЬ СОБЫТИЙ =====
    public void recordJail(ServerPlayer player, int minutes, String reason) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        data.incrementJailed();
        data.addJailTime(minutes * 60L);
        data.setInJail(true);
        data.addViolation(new Violation("Тюремное заключение", reason + " (" + minutes + " мин)", 0));
        setDirty();
    }

    public void recordRelease(ServerPlayer player, boolean byAdmin) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        data.setInJail(false);
        data.addViolation(new Violation("Освобождение", byAdmin ? "Досрочное освобождение" : "По окончанию срока", 0));
        setDirty();
    }

    public void recordWanted(ServerPlayer player, int stars, String reason) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        data.setWantedLevel(stars);
        data.addViolation(new Violation("Розыск", reason, stars));
        setDirty();
    }

    public void recordWantedRemoved(ServerPlayer player) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        data.setWantedLevel(0);
        data.addViolation(new Violation("Снятие розыска", "Розыск снят", 0));
        setDirty();
    }

    public void recordFine(ServerPlayer player, int amount, String reason) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        data.addFine(amount);
        data.addViolation(new Violation("Штраф", reason + " (" + amount + "₽)", 0));
        setDirty();
    }

    public void recordTaxViolation(ServerPlayer player, String reason) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        data.addViolation(new Violation("Неуплата налогов", reason, 0));
        setDirty();
    }

    // ===== СИНХРОНИЗАЦИЯ С ДРУГИМИ СИСТЕМАМИ =====
    public void syncFromSystems(ServerPlayer player) {
        PassportData data = getOrCreate(player.getUUID(), player.getName().getString());
        
        // Синхронизация розыска
        WantedSystem wanted = WantedSystem.get(player.level());
        if (wanted.isWanted(player.getUUID())) {
            var wantedPlayer = wanted.getWanted(player.getUUID());
            if (wantedPlayer != null) {
                data.setWantedLevel(wantedPlayer.level.getLevel());
            }
        } else {
            data.setWantedLevel(0);
        }

        // Синхронизация тюрьмы
        JailSystem jail = JailSystem.get(player.level());
        data.setInJail(jail.isInJail(player.getUUID()));

        setDirty();
    }

    // ===== АДМИН =====
    public void resetPassport(UUID playerId) {
        passports.remove(playerId);
        setDirty();
    }

    public void resetAllPassports() {
        passports.clear();
        setDirty();
    }

    // ===== СОХРАНЕНИЕ/ЗАГРУЗКА =====
    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (PassportData data : passports.values()) {
            list.add(data.save());
        }
        tag.put("passports", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        passports.clear();
        if (tag.contains("passports")) {
            ListTag list = tag.getList("passports", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                PassportData data = new PassportData((CompoundTag) t);
                passports.put(data.getPlayerId(), data);
            }
        }
    }
}