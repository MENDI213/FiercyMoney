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

public class TaxiManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_taxi";

    private final Map<String, List<TaxiPoint>> routes = new HashMap<>();
    private final Map<UUID, ActiveTaxiTrip> activeTrips = new HashMap<>();
    private final Map<UUID, Integer> earnedMoney = new HashMap<>();

    public static TaxiManager get(Level level) {
        if (level.isClientSide) return new TaxiManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(
                        TaxiManager::new,
                        (tag, provider) -> {
                            TaxiManager m = new TaxiManager();
                            m.load(tag);
                            return m;
                        }
                ),
                DATA_NAME
        );
    }

    // ---- Точка маршрута (только навигационные, нет остановок) ----
    public static class TaxiPoint {
        public final BlockPos pos;
        public final String name;

        public TaxiPoint(BlockPos pos, String name) {
            this.pos = pos;
            this.name = name;
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("pos", pos.asLong());
            tag.putString("name", name);
            return tag;
        }

        public static TaxiPoint load(CompoundTag tag) {
            return new TaxiPoint(
                    BlockPos.of(tag.getLong("pos")),
                    tag.getString("name")
            );
        }
    }

    // ---- Активная поездка ----
    public static class ActiveTaxiTrip {
        public final UUID playerId;
        public final String routeName;
        public int currentPointIndex;
        public int totalPoints;
        public int pointsCompleted;
        public long lastPointTime;

        public ActiveTaxiTrip(UUID playerId, String routeName, int totalPoints) {
            this.playerId = playerId;
            this.routeName = routeName;
            this.totalPoints = totalPoints;
            this.currentPointIndex = 0;
            this.pointsCompleted = 0;
            this.lastPointTime = System.currentTimeMillis();
        }
    }

    // ---- Управление маршрутами ----
    public boolean createRoute(String name) {
        if (routes.containsKey(name)) return false;
        routes.put(name, new ArrayList<>());
        setDirty();
        return true;
    }

    public boolean deleteRoute(String name) {
        if (routes.remove(name) != null) {
            setDirty();
            return true;
        }
        return false;
    }

    public boolean addPoint(String routeName, BlockPos pos, String pointName) {
        List<TaxiPoint> points = routes.get(routeName);
        if (points == null) return false;
        points.add(new TaxiPoint(pos, pointName));
        setDirty();
        return true;
    }

    public boolean removePoint(String routeName, int index) {
        List<TaxiPoint> points = routes.get(routeName);
        if (points == null || index < 0 || index >= points.size()) return false;
        points.remove(index);
        setDirty();
        return true;
    }

    public TaxiPoint getPoint(String routeName, int index) {
        List<TaxiPoint> points = routes.get(routeName);
        if (points == null || index < 0 || index >= points.size()) return null;
        return points.get(index);
    }

    public int getPointCount(String routeName) {
        List<TaxiPoint> points = routes.get(routeName);
        return points != null ? points.size() : 0;
    }

    public Set<String> getRouteNames() {
        return routes.keySet();
    }

    public String getFirstRoute() {
        return routes.isEmpty() ? null : routes.keySet().iterator().next();
    }

    public List<TaxiPoint> getRoutePoints(String routeName) {
        return routes.get(routeName);
    }

    // ---- Активные поездки ----
    public boolean startTrip(UUID playerId) {
        if (activeTrips.containsKey(playerId)) return false;
        String routeName = getFirstRoute();
        if (routeName == null) return false;

        int totalPoints = getPointCount(routeName);
        if (totalPoints < 2) return false;

        activeTrips.put(playerId, new ActiveTaxiTrip(playerId, routeName, totalPoints));
        earnedMoney.put(playerId, 0);
        setDirty();
        return true;
    }

    public ActiveTaxiTrip getActiveTrip(UUID playerId) {
        return activeTrips.get(playerId);
    }

    public boolean hasActiveTrip(UUID playerId) {
        return activeTrips.containsKey(playerId);
    }

    public void cancelTrip(UUID playerId) {
        activeTrips.remove(playerId);
        earnedMoney.remove(playerId);
        setDirty();
    }

    public int getCompletedPoints(UUID playerId) {
        ActiveTaxiTrip trip = activeTrips.get(playerId);
        return trip != null ? trip.pointsCompleted : 0;
    }

    public int getEarnedMoney(UUID playerId) {
        return earnedMoney.getOrDefault(playerId, 0);
    }

    public void addEarnedMoney(UUID playerId, int amount) {
        earnedMoney.put(playerId, earnedMoney.getOrDefault(playerId, 0) + amount);
        setDirty();
    }

    // ---- Сохранение/загрузка ----
    public void load(CompoundTag tag) {
        routes.clear();
        activeTrips.clear();
        earnedMoney.clear();

        if (tag.contains("routes")) {
            CompoundTag routesTag = tag.getCompound("routes");
            for (String key : routesTag.getAllKeys()) {
                List<TaxiPoint> points = new ArrayList<>();
                ListTag pointsList = routesTag.getList(key, Tag.TAG_COMPOUND);
                for (Tag t : pointsList) {
                    points.add(TaxiPoint.load((CompoundTag) t));
                }
                routes.put(key, points);
            }
        }

        if (tag.contains("activeTrips")) {
            CompoundTag tripsTag = tag.getCompound("activeTrips");
            for (String key : tripsTag.getAllKeys()) {
                try {
                    CompoundTag ct = tripsTag.getCompound(key);
                    UUID playerId = UUID.fromString(key);
                    String routeName = ct.getString("route");
                    int totalPoints = ct.getInt("totalPoints");
                    ActiveTaxiTrip trip = new ActiveTaxiTrip(playerId, routeName, totalPoints);
                    trip.currentPointIndex = ct.getInt("pointIndex");
                    trip.pointsCompleted = ct.getInt("pointsCompleted");
                    trip.lastPointTime = ct.getLong("lastPointTime");
                    activeTrips.put(playerId, trip);
                    earnedMoney.put(playerId, ct.getInt("earnedMoney"));
                } catch (Exception ignored) {}
            }
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag routesTag = new CompoundTag();
        for (Map.Entry<String, List<TaxiPoint>> entry : routes.entrySet()) {
            ListTag pointsList = new ListTag();
            for (TaxiPoint point : entry.getValue()) {
                pointsList.add(point.save());
            }
            routesTag.put(entry.getKey(), pointsList);
        }
        tag.put("routes", routesTag);

        CompoundTag tripsTag = new CompoundTag();
        for (Map.Entry<UUID, ActiveTaxiTrip> entry : activeTrips.entrySet()) {
            CompoundTag ct = new CompoundTag();
            ct.putString("route", entry.getValue().routeName);
            ct.putInt("totalPoints", entry.getValue().totalPoints);
            ct.putInt("pointIndex", entry.getValue().currentPointIndex);
            ct.putInt("pointsCompleted", entry.getValue().pointsCompleted);
            ct.putLong("lastPointTime", entry.getValue().lastPointTime);
            ct.putInt("earnedMoney", earnedMoney.getOrDefault(entry.getKey(), 0));
            tripsTag.put(entry.getKey().toString(), ct);
        }
        tag.put("activeTrips", tripsTag);

        return tag;
    }
}