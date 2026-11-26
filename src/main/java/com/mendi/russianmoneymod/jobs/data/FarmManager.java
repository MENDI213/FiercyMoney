package com.mendi.russianmoneymod.jobs.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class FarmManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_farm";
    private static final int MAX_FARM_GOAL = 500;

    private final List<BlockPos> cropSpots = new ArrayList<>();
    private final List<BlockPos> millSpots = new ArrayList<>();
    private int currentHarvest = 0;
    private int totalHarvested = 0;
    private final Map<UUID, ActiveFarmTask> activeTasks = new HashMap<>();
    // ---- Храним заработанные деньги за смену ----
    private final Map<UUID, Integer> earnedMoney = new HashMap<>();

    public static FarmManager get(Level level) {
        if (level.isClientSide) return new FarmManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(
                        FarmManager::new,
                        (tag, provider) -> {
                            FarmManager m = new FarmManager();
                            m.load(tag);
                            return m;
                        }
                ),
                DATA_NAME
        );
    }

    public static class ActiveFarmTask {
        public final UUID playerId;
        public BlockPos targetCropSpot;
        public BlockPos targetMillSpot;
        public int amountCollected;
        public boolean hasCrop;
        public long taskStartTime;
        public boolean cropSpotReached = false; // флаг что дошли до точки сбора
        public boolean millSpotReached = false; // флаг что дошли до мельницы

        public ActiveFarmTask(UUID playerId) {
            this.playerId = playerId;
            this.amountCollected = 0;
            this.hasCrop = false;
            this.taskStartTime = System.currentTimeMillis();
            this.cropSpotReached = false;
            this.millSpotReached = false;
        }
    }

    public boolean addCropSpot(BlockPos pos) {
        cropSpots.add(pos);
        setDirty();
        return true;
    }

    public boolean addMillSpot(BlockPos pos) {
        millSpots.add(pos);
        setDirty();
        return true;
    }

    public boolean removeCropSpot(int index) {
        if (index >= 0 && index < cropSpots.size()) {
            cropSpots.remove(index);
            setDirty();
            return true;
        }
        return false;
    }

    public boolean removeMillSpot(int index) {
        if (index >= 0 && index < millSpots.size()) {
            millSpots.remove(index);
            setDirty();
            return true;
        }
        return false;
    }

    public List<BlockPos> getCropSpots() { return cropSpots; }
    public List<BlockPos> getMillSpots() { return millSpots; }

    public int getCurrentHarvest() { return currentHarvest; }
    public int getTotalHarvested() { return totalHarvested; }
    public int getMaxHarvestGoal() { return MAX_FARM_GOAL; }

    public BlockPos getRandomCropSpot() {
        if (cropSpots.isEmpty()) return null;
        return cropSpots.get(new Random().nextInt(cropSpots.size()));
    }

    public BlockPos getRandomMillSpot() {
        if (millSpots.isEmpty()) return null;
        return millSpots.get(new Random().nextInt(millSpots.size()));
    }

    // ---- Добавление урожая (ДЕНЬГИ НЕ ВЫДАЁМ, ТОЛЬКО КОПИМ) ----
    public void addHarvest(int amount, UUID playerId) {
        currentHarvest += amount;
        totalHarvested += amount;

        // Копим деньги игроку (выдадутся при завершении)
        int reward = amount * ServerConfig.COMMON.farm.rewardPerCrop.get();
        earnedMoney.put(playerId, earnedMoney.getOrDefault(playerId, 0) + reward);

        if (currentHarvest >= MAX_FARM_GOAL) {
            currentHarvest = 0;
            String message = "§6§l╔═══════════════════════════════════╗\n" +
                    "§6§l║        ФЕРМА ГОТОВА К ВЫВОЗУ!      ║\n" +
                    "§6§l╚═══════════════════════════════════╝\n" +
                    " §fСобрано §e" + MAX_FARM_GOAL + " §fурожая!\n" +
                    " §aДальнобойщики могут забрать груз!";
            // Оповещаем всех
            if (RussianMoneyMod.getServer() != null) {
                for (ServerPlayer p : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
                    p.sendSystemMessage(Component.literal(message));
                    p.level().playSound(null, p.blockPosition(),
                            net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                }
            }
        }

        setDirty();
    }

    // ---- Получить заработанные деньги и очистить ----
    public int getAndClearEarnedMoney(UUID playerId) {
        int money = earnedMoney.getOrDefault(playerId, 0);
        earnedMoney.remove(playerId);
        return money;
    }

    public int getEarnedMoney(UUID playerId) {
        return earnedMoney.getOrDefault(playerId, 0);
    }

    // ---- Забрать урожай (для дальнобойщика) ----
    public int takeHarvestForTransport() {
        if (currentHarvest < MAX_FARM_GOAL) return 0;
        int harvest = currentHarvest;
        currentHarvest = 0;
        setDirty();
        return harvest;
    }

    // ---- Активные задания ----
    public ActiveFarmTask getActiveTask(UUID playerId) {
        return activeTasks.get(playerId);
    }

    public boolean startTask(UUID playerId) {
        if (activeTasks.containsKey(playerId)) return false;
        if (cropSpots.isEmpty() || millSpots.isEmpty()) return false;

        ActiveFarmTask task = new ActiveFarmTask(playerId);
        task.targetCropSpot = getRandomCropSpot();
        task.targetMillSpot = getRandomMillSpot();

        activeTasks.put(playerId, task);
        setDirty();
        return true;
    }

    public void completeTask(UUID playerId) {
        activeTasks.remove(playerId);
        setDirty();
    }

    public void cancelTask(UUID playerId) {
        activeTasks.remove(playerId);
        earnedMoney.remove(playerId);
        setDirty();
    }

    // ---- Сохранение/загрузка ----
    public void load(CompoundTag tag) {
        cropSpots.clear();
        millSpots.clear();
        activeTasks.clear();
        earnedMoney.clear();

        if (tag.contains("cropSpots")) {
            ListTag list = tag.getList("cropSpots", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                cropSpots.add(BlockPos.of(((CompoundTag) t).getLong("pos")));
            }
        }

        if (tag.contains("millSpots")) {
            ListTag list = tag.getList("millSpots", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                millSpots.add(BlockPos.of(((CompoundTag) t).getLong("pos")));
            }
        }

        currentHarvest = tag.getInt("currentHarvest");
        totalHarvested = tag.getInt("totalHarvested");

        if (tag.contains("earnedMoney")) {
            CompoundTag emTag = tag.getCompound("earnedMoney");
            for (String key : emTag.getAllKeys()) {
                try {
                    earnedMoney.put(UUID.fromString(key), emTag.getInt(key));
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("activeTasks")) {
            CompoundTag tasksTag = tag.getCompound("activeTasks");
            for (String key : tasksTag.getAllKeys()) {
                try {
                    CompoundTag ct = tasksTag.getCompound(key);
                    UUID playerId = UUID.fromString(key);
                    ActiveFarmTask task = new ActiveFarmTask(playerId);
                    task.targetCropSpot = BlockPos.of(ct.getLong("cropSpot"));
                    task.targetMillSpot = BlockPos.of(ct.getLong("millSpot"));
                    task.amountCollected = ct.getInt("amountCollected");
                    task.hasCrop = ct.getBoolean("hasCrop");
                    task.taskStartTime = ct.getLong("taskStartTime");
                    task.cropSpotReached = ct.getBoolean("cropSpotReached");
                    task.millSpotReached = ct.getBoolean("millSpotReached");
                    activeTasks.put(playerId, task);
                } catch (Exception ignored) {}
            }
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag cropList = new ListTag();
        for (BlockPos pos : cropSpots) {
            CompoundTag ct = new CompoundTag();
            ct.putLong("pos", pos.asLong());
            cropList.add(ct);
        }
        tag.put("cropSpots", cropList);

        ListTag millList = new ListTag();
        for (BlockPos pos : millSpots) {
            CompoundTag ct = new CompoundTag();
            ct.putLong("pos", pos.asLong());
            millList.add(ct);
        }
        tag.put("millSpots", millList);

        tag.putInt("currentHarvest", currentHarvest);
        tag.putInt("totalHarvested", totalHarvested);

        CompoundTag emTag = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : earnedMoney.entrySet()) {
            emTag.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put("earnedMoney", emTag);

        CompoundTag tasksTag = new CompoundTag();
        for (Map.Entry<UUID, ActiveFarmTask> entry : activeTasks.entrySet()) {
            CompoundTag ct = new CompoundTag();
            ct.putLong("cropSpot", entry.getValue().targetCropSpot.asLong());
            ct.putLong("millSpot", entry.getValue().targetMillSpot.asLong());
            ct.putInt("amountCollected", entry.getValue().amountCollected);
            ct.putBoolean("hasCrop", entry.getValue().hasCrop);
            ct.putLong("taskStartTime", entry.getValue().taskStartTime);
            ct.putBoolean("cropSpotReached", entry.getValue().cropSpotReached);
            ct.putBoolean("millSpotReached", entry.getValue().millSpotReached);
            tasksTag.put(entry.getKey().toString(), ct);
        }
        tag.put("activeTasks", tasksTag);

        return tag;
    }
}