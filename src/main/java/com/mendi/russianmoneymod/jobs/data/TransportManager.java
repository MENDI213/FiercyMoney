package com.mendi.russianmoneymod.jobs.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class TransportManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_transport";
    private BlockPos loadZonePos = null;
    private final Map<String, DeliveryPoint> deliveryPoints = new HashMap<>();
    private final Map<UUID, TransportOrder> activeOrders = new HashMap<>();
    
    // ---- КД: UUID игрока → время окончания КД (мс) ----
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private static final long COOLDOWN_MS = 15 * 60 * 1000; // 15 минут

    public static TransportManager get(Level level) {
        if (level.isClientSide) return new TransportManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(
                        TransportManager::new,
                        (tag, provider) -> {
                            TransportManager m = new TransportManager();
                            m.load(tag);
                            return m;
                        }
                ),
                DATA_NAME
        );
    }

    // ---- КД методы ----
    public void setCooldown(UUID playerId) {
        cooldowns.put(playerId, System.currentTimeMillis() + COOLDOWN_MS);
        setDirty();
    }

    public void removeCooldown(UUID playerId) {
        cooldowns.remove(playerId);
        setDirty();
    }

    public boolean hasCooldown(UUID playerId) {
        Long until = cooldowns.get(playerId);
        if (until == null) return false;
        if (System.currentTimeMillis() >= until) {
            cooldowns.remove(playerId);
            setDirty();
            return false;
        }
        return true;
    }

    public long getCooldownRemaining(UUID playerId) {
        Long until = cooldowns.get(playerId);
        if (until == null) return 0;
        long remaining = (until - System.currentTimeMillis()) / 1000;
        return Math.max(0, remaining);
    }

    public void setLoadZone(BlockPos pos) {
        this.loadZonePos = pos;
        setDirty();
    }

    public BlockPos getLoadZone() {
        return loadZonePos;
    }

    public boolean isInLoadZone(double x, double y, double z) {
        return loadZonePos != null && distanceSq(x, y, z, loadZonePos) <= 5 * 5;
    }

    public boolean addDeliveryPoint(String name, BlockPos pos, int reward) {
        if (deliveryPoints.containsKey(name)) return false;
        deliveryPoints.put(name, new DeliveryPoint(name, pos, reward));
        setDirty();
        return true;
    }

    public boolean removeDeliveryPoint(String name) {
        if (deliveryPoints.remove(name) != null) {
            setDirty();
            return true;
        }
        return false;
    }

    public Collection<DeliveryPoint> getDeliveryPoints() {
        return deliveryPoints.values();
    }

    public DeliveryPoint getDeliveryPoint(String name) {
        return deliveryPoints.get(name);
    }

    public DeliveryPoint getRandomDeliveryPoint() {
        if (deliveryPoints.isEmpty()) return null;
        List<DeliveryPoint> list = new ArrayList<>(deliveryPoints.values());
        return list.get(new Random().nextInt(list.size()));
    }

    public boolean isInDeliveryZone(String name, double x, double y, double z) {
        DeliveryPoint dp = deliveryPoints.get(name);
        return dp != null && distanceSq(x, y, z, dp.pos) <= 5 * 5;
    }

    public boolean hasActiveOrder(UUID playerId) {
        return activeOrders.containsKey(playerId);
    }

    public TransportOrder getActiveOrder(UUID playerId) {
        return activeOrders.get(playerId);
    }

    public boolean startOrder(UUID playerId, String pointName) {
        if (activeOrders.containsKey(playerId)) return false;
        DeliveryPoint dp = deliveryPoints.get(pointName);
        if (dp == null) return false;
        activeOrders.put(playerId, new TransportOrder(playerId, pointName));
        setDirty();
        return true;
    }

    public void updateOrderStage(UUID playerId, TransportOrder.Stage newStage) {
        TransportOrder order = activeOrders.get(playerId);
        if (order != null) {
            order.stage = newStage;
            order.stageStartTime = System.currentTimeMillis();
            order.wasMoving = false;
            setDirty();
        }
    }

    public void completeOrder(UUID playerId) {
        activeOrders.remove(playerId);
        setDirty();
    }

    public void cancelOrder(UUID playerId) {
        activeOrders.remove(playerId);
        // КД при отмене
        setCooldown(playerId);
        setDirty();
    }

    public void load(CompoundTag tag) {
        loadZonePos = tag.contains("loadZone") ? BlockPos.of(tag.getLong("loadZone")) : null;

        deliveryPoints.clear();
        ListTag dpList = tag.getList("deliveryPoints", Tag.TAG_COMPOUND);
        for (Tag t : dpList) {
            CompoundTag ct = (CompoundTag) t;
            String name = ct.getString("name");
            BlockPos pos = BlockPos.of(ct.getLong("pos"));
            int reward = ct.getInt("reward");
            deliveryPoints.put(name, new DeliveryPoint(name, pos, reward));
        }

        activeOrders.clear();
        ListTag orderList = tag.getList("activeOrders", Tag.TAG_COMPOUND);
        for (Tag t : orderList) {
            CompoundTag ct = (CompoundTag) t;
            UUID player = ct.getUUID("player");
            String point = ct.getString("point");
            TransportOrder order = new TransportOrder(player, point);
            order.stage = TransportOrder.Stage.valueOf(ct.getString("stage"));
            order.stageStartTime = ct.getLong("startTime");
            order.loadStarted = ct.getBoolean("loadStarted");
            activeOrders.put(player, order);
        }

        // ---- Загрузка КД ----
        cooldowns.clear();
        if (tag.contains("cooldowns")) {
            CompoundTag cdTag = tag.getCompound("cooldowns");
            for (String key : cdTag.getAllKeys()) {
                try {
                    cooldowns.put(UUID.fromString(key), cdTag.getLong(key));
                } catch (Exception ignored) {}
            }
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        if (loadZonePos != null) tag.putLong("loadZone", loadZonePos.asLong());

        ListTag dpList = new ListTag();
        for (DeliveryPoint dp : deliveryPoints.values()) {
            CompoundTag ct = new CompoundTag();
            ct.putString("name", dp.name);
            ct.putLong("pos", dp.pos.asLong());
            ct.putInt("reward", dp.reward);
            dpList.add(ct);
        }
        tag.put("deliveryPoints", dpList);

        ListTag orderList = new ListTag();
        for (TransportOrder order : activeOrders.values()) {
            CompoundTag ct = new CompoundTag();
            ct.putUUID("player", order.playerId);
            ct.putString("point", order.deliveryPointName);
            ct.putString("stage", order.stage.name());
            ct.putLong("startTime", order.stageStartTime);
            ct.putBoolean("loadStarted", order.loadStarted);
            orderList.add(ct);
        }
        tag.put("activeOrders", orderList);

        // ---- Сохранение КД ----
        CompoundTag cdTag = new CompoundTag();
        for (Map.Entry<UUID, Long> entry : cooldowns.entrySet()) {
            cdTag.putLong(entry.getKey().toString(), entry.getValue());
        }
        tag.put("cooldowns", cdTag);

        return tag;
    }

    private static double distanceSq(double x, double y, double z, BlockPos pos) {
        double dx = x - (pos.getX() + 0.5);
        double dy = y - (pos.getY() + 0.5);
        double dz = z - (pos.getZ() + 0.5);
        return dx * dx + dy * dy + dz * dz;
    }
}