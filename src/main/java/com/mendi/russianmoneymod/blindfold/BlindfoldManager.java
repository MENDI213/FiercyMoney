package com.mendi.russianmoneymod.blindfold;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.network.BlindfoldSyncPacket;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class BlindfoldManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_blindfolds";
    private final Map<UUID, BlindfoldInfo> blindfolded = new HashMap<>();
    private final Map<UUID, RemovalSession> removals = new HashMap<>();

    public static BlindfoldManager get(Level level) {
        if (level.isClientSide()) return new BlindfoldManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(
                        BlindfoldManager::new,
                        (tag, provider) -> {
                            BlindfoldManager manager = new BlindfoldManager();
                            manager.load(tag);
                            return manager;
                        }
                ),
                DATA_NAME
        );
    }

    public static class BlindfoldInfo {
        public final UUID wearerId;
        public final UUID ownerId;
        public final long equippedAt;

        public BlindfoldInfo(UUID wearerId, UUID ownerId) {
            this.wearerId = wearerId;
            this.ownerId = ownerId;
            this.equippedAt = System.currentTimeMillis();
        }
    }

    public static class RemovalSession {
        public final UUID removerId;
        public final long startTime;

        public RemovalSession(UUID removerId) {
            this.removerId = removerId;
            this.startTime = System.currentTimeMillis();
        }

        public int getElapsedSeconds() {
            return (int) ((System.currentTimeMillis() - startTime) / 1000L);
        }
    }

    public static boolean isBlindfolded(ServerPlayer player) {
        return get(player.level()).blindfolded.containsKey(player.getUUID());
    }

    public static boolean equip(ServerPlayer owner, ServerPlayer victim) {
        if (owner.equals(victim)) return false;
        if (owner.distanceTo(victim) > 3.0D) return false;

        BlindfoldManager manager = get(owner.level());
        if (manager.blindfolded.containsKey(victim.getUUID())) {
            owner.sendSystemMessage(Component.translatable("message.blindfold.already"));
            return false;
        }

        manager.blindfolded.put(victim.getUUID(),
                new BlindfoldInfo(victim.getUUID(), owner.getUUID()));
        manager.setDirty();
        sync(victim, true);

        owner.sendSystemMessage(Component.translatable(
                "message.blindfold.equipped", victim.getName()));
        victim.sendSystemMessage(Component.translatable("message.blindfold.self"));
        return true;
    }

    public static boolean startRemoval(ServerPlayer remover, ServerPlayer victim) {
        if (!isBlindfolded(victim)) {
            remover.sendSystemMessage(Component.translatable("message.blindfold.not_wearing"));
            return false;
        }
        if (remover.equals(victim)) {
            // Жертва тоже может снять мешок сама, если удерживает ПКМ 5 секунд.
        }
        if (remover.distanceTo(victim) > 3.0D) {
            remover.sendSystemMessage(Component.translatable("message.blindfold.distance"));
            return false;
        }

        BlindfoldManager manager = get(remover.level());
        RemovalSession old = manager.removals.get(victim.getUUID());
        if (old != null && old.removerId.equals(remover.getUUID())) return true;

        manager.removals.put(victim.getUUID(), new RemovalSession(remover.getUUID()));
        manager.setDirty();
        remover.sendSystemMessage(Component.translatable(
                "message.blindfold.removing", 5));
        return true;
    }

    private void tickRemovals() {
        if (removals.isEmpty()) return;

        List<UUID> remove = new ArrayList<>();
        for (Map.Entry<UUID, RemovalSession> entry : removals.entrySet()) {
            UUID victimId = entry.getKey();
            RemovalSession session = entry.getValue();

            ServerPlayer victim = getPlayer(victimId);
            ServerPlayer remover = getPlayer(session.removerId);

            if (victim == null || remover == null || !victim.isAlive()
                    || !isBlindfolded(victim) || remover.distanceTo(victim) > 3.0D
                    || isMoving(remover)) {
                remove.add(victimId);
                continue;
            }

            int remaining = Math.max(0, 5 - session.getElapsedSeconds());
            remover.displayClientMessage(Component.translatable(
                    "message.blindfold.removing", remaining), true);

            if (session.getElapsedSeconds() >= 5) {
                remove(victim);
                remover.sendSystemMessage(Component.translatable(
                        "message.blindfold.removed"));
                remove.add(victimId);
            }
        }

        for (UUID id : remove) removals.remove(id);
    }

    public static void remove(ServerPlayer victim) {
        BlindfoldManager manager = get(victim.level());
        manager.blindfolded.remove(victim.getUUID());
        manager.removals.remove(victim.getUUID());
        manager.setDirty();
        sync(victim, false);
        victim.sendSystemMessage(Component.translatable("message.blindfold.removed_self"));
    }

    public static void sync(ServerPlayer player, boolean blinded) {
        PacketDistributor.sendToPlayer(player, new BlindfoldSyncPacket(blinded));
    }

    public static void syncOnLogin(ServerPlayer player) {
        sync(player, isBlindfolded(player));
    }

    private static boolean isMoving(ServerPlayer player) {
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        return dx * dx + dz * dz > 0.001D;
    }

    private static ServerPlayer getPlayer(UUID uuid) {
        if (RussianMoneyMod.getServer() == null) return null;
        return RussianMoneyMod.getServer().getPlayerList().getPlayer(uuid);
    }

    public static void tickAll(ServerLevel level) {
        BlindfoldManager manager = get(level);
        manager.tickRemovals();
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag data = new CompoundTag();
        for (Map.Entry<UUID, BlindfoldInfo> entry : blindfolded.entrySet()) {
            CompoundTag info = new CompoundTag();
            info.putUUID("owner", entry.getValue().ownerId);
            info.putLong("equipped_at", entry.getValue().equippedAt);
            data.put(entry.getKey().toString(), info);
        }
        tag.put("blindfolded", data);
        return tag;
    }

    public void load(CompoundTag tag) {
        blindfolded.clear();
        removals.clear();

        if (!tag.contains("blindfolded")) return;
        CompoundTag data = tag.getCompound("blindfolded");

        for (String key : data.getAllKeys()) {
            try {
                UUID wearer = UUID.fromString(key);
                CompoundTag info = data.getCompound(key);
                blindfolded.put(wearer, new BlindfoldInfo(wearer, info.getUUID("owner")));
            } catch (Exception ignored) {}
        }
    }
}
