package com.mendi.russianmoneymod.police.handcuff;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.jail.item.LockpickItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class HandcuffManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_handcuffs";

    private final Map<UUID, CuffedInfo> cuffedMap = new HashMap<>();
    private final Map<UUID, UUID> followingMap = new HashMap<>();
    private final Map<UUID, PickpocketSession> activePickpockets = new HashMap<>();

    // ===== ХРАНИЛИЩЕ ИНВЕНТАРЕЙ =====
    private static final Map<UUID, StoredInventory> storedInventories = new HashMap<>();

    public static class StoredInventory {
        public final List<ItemStack> mainInventory = new ArrayList<>();
        public final List<ItemStack> armorInventory = new ArrayList<>();
        public final List<ItemStack> offhandInventory = new ArrayList<>();
        public int selectedSlot;

        public StoredInventory(ServerPlayer player) {
            // Сохраняем основной инвентарь (36 слотов)
            for (int i = 0; i < 36; i++) {
                mainInventory.add(player.getInventory().getItem(i).copy());
            }
            // Сохраняем броню (4 слота)
            for (int i = 0; i < 4; i++) {
                armorInventory.add(player.getInventory().armor.get(i).copy());
            }
            // Сохраняем оффхенд
            offhandInventory.add(player.getInventory().offhand.get(0).copy());
            selectedSlot = player.getInventory().selected;
        }

        public void restore(ServerPlayer player) {
            // Очищаем инвентарь перед восстановлением
            player.getInventory().clearContent();
            
            // Восстанавливаем основной инвентарь
            for (int i = 0; i < Math.min(36, mainInventory.size()); i++) {
                player.getInventory().setItem(i, mainInventory.get(i).copy());
            }
            // Восстанавливаем броню
            for (int i = 0; i < Math.min(4, armorInventory.size()); i++) {
                player.getInventory().armor.set(i, armorInventory.get(i).copy());
            }
            // Восстанавливаем оффхенд
            if (!offhandInventory.isEmpty()) {
                player.getInventory().offhand.set(0, offhandInventory.get(0).copy());
            }
            player.getInventory().selected = selectedSlot;
        }
    }

    public static HandcuffManager get(Level level) {
        if (level.isClientSide) return new HandcuffManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(
                        HandcuffManager::new,
                        (tag, provider) -> {
                            HandcuffManager hm = new HandcuffManager();
                            hm.load(tag);
                            return hm;
                        }
                ),
                DATA_NAME
        );
    }

    public static class CuffedInfo {
        public final UUID suspectId;
        public final UUID officerId;
        public final long cuffedAt;
        public boolean isFollowing = false;

        public CuffedInfo(UUID suspectId, UUID officerId) {
            this.suspectId = suspectId;
            this.officerId = officerId;
            this.cuffedAt = System.currentTimeMillis();
        }
    }

    public static class PickpocketSession {
        public final UUID thiefId;
        public final UUID targetId;
        public final long startTime;

        public PickpocketSession(UUID thiefId, UUID targetId) {
            this.thiefId = thiefId;
            this.targetId = targetId;
            this.startTime = System.currentTimeMillis();
        }

        public int getElapsedSeconds() {
            return (int) ((System.currentTimeMillis() - startTime) / 1000);
        }
    }

    private static void lockPosition(ServerPlayer player) {
        player.getPersistentData().putDouble("rm_restraint_lock_x", player.getX());
        player.getPersistentData().putDouble("rm_restraint_lock_y", player.getY());
        player.getPersistentData().putDouble("rm_restraint_lock_z", player.getZ());
        player.getPersistentData().putBoolean("rm_restraint_moved", false);
    }

    private static void clearLockPosition(ServerPlayer player) {
        player.getPersistentData().remove("rm_restraint_lock_x");
        player.getPersistentData().remove("rm_restraint_lock_y");
        player.getPersistentData().remove("rm_restraint_lock_z");
        player.getPersistentData().remove("rm_restraint_moved");
    }

    // ===== ОСНОВНЫЕ МЕТОДЫ =====

    public static boolean canUseHandcuffs(ServerPlayer player) {
        if (player.hasPermissions(2)) return true;
        if (!com.mendi.russianmoneymod.police.entity.PoliceNPC.isOnDuty(player)) return false;
        return com.mendi.russianmoneymod.police.data.PoliceRankManager
                .get(player.level()).getOfficer(player.getUUID()) != null;
    }

    public static void cuffSuspect(ServerPlayer officer, ServerPlayer suspect) {
        if (!canUseHandcuffs(officer)) {
            officer.sendSystemMessage(Component.literal("§c✖ Наручники доступны только полицейскому на смене или администратору."));
            return;
        }

        HandcuffManager manager = get(officer.level());
        
        // Если уже в наручниках - сначала освобождаем
        if (manager.cuffedMap.containsKey(suspect.getUUID())) {
            releaseSuspect(suspect);
        }

        // Закрываем открытый инвентарь и очищаем carried/cursor stack.
        // Иначе предмет, который игрок держал на курсоре после ЛКМ, переживает надевание наручников.
        suspect.closeContainer();
        suspect.containerMenu.setCarried(ItemStack.EMPTY);

        // ===== СОХРАНЯЕМ ИНВЕНТАРЬ =====
        StoredInventory stored = new StoredInventory(suspect);
        storedInventories.put(suspect.getUUID(), stored);
        
        // ===== ОЧИЩАЕМ ИНВЕНТАРЬ (КРОМЕ БРОНИ) =====
        clearInventory(suspect);

        // ===== СОХРАНЯЕМ СОСТОЯНИЕ =====
        manager.cuffedMap.put(suspect.getUUID(), new CuffedInfo(suspect.getUUID(), officer.getUUID()));
        manager.setDirty();

        // ===== ЭФФЕКТЫ =====
        suspect.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Integer.MAX_VALUE, 10, false, false, false));
        suspect.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, Integer.MAX_VALUE, 10, false, false, false));

        suspect.getPersistentData().putBoolean("rm_cuffed", true);
        suspect.getPersistentData().putBoolean("rm_can_interact", false);
        suspect.getPersistentData().putBoolean("rm_is_restrained", true);
        lockPosition(suspect);

        // ===== СООБЩЕНИЯ =====
        officer.sendSystemMessage(Component.literal("§a✓ Наручники надеты на §e" + suspect.getName().getString()));
        suspect.sendSystemMessage(Component.literal("§c§l⚠ НА ВАС НАДЕТЫ НАРУЧНИКИ!"));
        suspect.sendSystemMessage(Component.literal("§7Ваш инвентарь временно изъят."));

        officer.level().playSound(null, officer.blockPosition(),
                net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_CHAIN.value(),
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        
        RussianMoneyMod.LOGGER.info("Игрок {} надел наручники на {}", 
            officer.getName().getString(), suspect.getName().getString());
    }

    // ===== ОЧИСТКА ИНВЕНТАРЯ (ОСТАВЛЯЕМ БРОНЮ) =====
    private static void clearInventory(ServerPlayer player) {
        // Очищаем основной инвентарь (36 слотов)
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, ItemStack.EMPTY);
        }
        // Очищаем оффхенд
        player.getInventory().offhand.set(0, ItemStack.EMPTY);
        // Сбрасываем выбранный слот
        player.getInventory().selected = 0;
        
        RussianMoneyMod.LOGGER.info("Инвентарь игрока {} очищен", player.getName().getString());
    }

    // ===== ВОССТАНОВЛЕНИЕ ИНВЕНТАРЯ =====
    private static void restoreInventory(ServerPlayer player) {
        StoredInventory stored = storedInventories.remove(player.getUUID());
        if (stored != null) {
            stored.restore(player);
            player.sendSystemMessage(Component.literal("§a✓ Ваш инвентарь возвращён."));
            RussianMoneyMod.LOGGER.info("Инвентарь игрока {} восстановлен", player.getName().getString());
        } else {
            RussianMoneyMod.LOGGER.warn("Не найдено сохранение инвентаря для {}", player.getName().getString());
        }
    }

    public static void releaseSuspect(ServerPlayer suspect) {
        HandcuffManager manager = get(suspect.level());
        CuffedInfo info = manager.cuffedMap.remove(suspect.getUUID());
        
        // Удаляем из списка следования
        manager.followingMap.remove(suspect.getUUID());
        
        // Очищаем эффекты
        clearCuffedState(suspect);

        // Очищаем NBT данные
        suspect.getPersistentData().remove("rm_cuffed");
        suspect.getPersistentData().remove("rm_can_interact");
        suspect.getPersistentData().remove("rm_following_officer");
        suspect.getPersistentData().remove("rm_is_restrained");
        clearLockPosition(suspect);

        // ===== ВОССТАНАВЛИВАЕМ ИНВЕНТАРЬ =====
        restoreInventory(suspect);

        // ===== СООБЩЕНИЯ =====
        if (info != null) {
            ServerPlayer officer = suspect.getServer().getPlayerList().getPlayer(info.officerId);
            if (officer != null) {
                officer.sendSystemMessage(Component.literal("§c§l⚠ Наручники сняты с §e" + suspect.getName().getString()));
            }
        }

        suspect.level().playSound(null, suspect.blockPosition(),
                net.minecraft.sounds.SoundEvents.CHAIN_BREAK,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);

        manager.setDirty();
        RussianMoneyMod.LOGGER.info("Наручники сняты с {}", suspect.getName().getString());
    }

    private static void clearCuffedState(ServerPlayer player) {
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.DIG_SLOWDOWN);
    }

    public static void startFollowing(ServerPlayer officer, ServerPlayer suspect) {
        HandcuffManager manager = get(officer.level());
        CuffedInfo info = manager.cuffedMap.get(suspect.getUUID());
        if (info == null || !info.officerId.equals(officer.getUUID())) {
            officer.sendSystemMessage(Component.literal("§c✖ Вы не можете вести этого игрока!"));
            return;
        }
        info.isFollowing = true;
        manager.followingMap.put(suspect.getUUID(), officer.getUUID());
        suspect.getPersistentData().putBoolean("rm_following_officer", true);
        clearLockPosition(suspect);
        manager.setDirty();

        officer.sendSystemMessage(Component.literal("§a✓ Вы ведёте §e" + suspect.getName().getString()));
        suspect.sendSystemMessage(Component.literal("§7Вас ведёт §e" + officer.getName().getString()));
        officer.level().playSound(null, officer.blockPosition(),
                net.minecraft.sounds.SoundEvents.LEASH_KNOT_PLACE,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void stopFollowing(ServerPlayer officer, ServerPlayer suspect) {
        HandcuffManager manager = get(officer.level());
        CuffedInfo info = manager.cuffedMap.get(suspect.getUUID());
        if (info != null) info.isFollowing = false;
        manager.followingMap.remove(suspect.getUUID());
        suspect.getPersistentData().remove("rm_following_officer");
        lockPosition(suspect);
        manager.setDirty();

        officer.sendSystemMessage(Component.literal("§7Вы перестали вести §e" + suspect.getName().getString()));
    }

    public static boolean isCuffed(ServerPlayer player) {
        HandcuffManager manager = get(player.level());
        return manager.cuffedMap.containsKey(player.getUUID());
    }

    public static boolean isFollowing(ServerPlayer player) {
        HandcuffManager manager = get(player.level());
        return manager.followingMap.containsKey(player.getUUID());
    }

    public static UUID getCuffingOfficer(ServerPlayer suspect) {
        HandcuffManager manager = get(suspect.level());
        CuffedInfo info = manager.cuffedMap.get(suspect.getUUID());
        return info != null ? info.officerId : null;
    }

    // ===== ВЗЛОМ ОТМЫЧКОЙ =====

    public static boolean startPickpocket(ServerPlayer thief, ServerPlayer target) {
        if (thief.equals(target)) {
            thief.sendSystemMessage(Component.literal("§c✖ Нельзя взломать самого себя!"));
            return false;
        }
        if (!isCuffed(target)) {
            thief.sendSystemMessage(Component.literal("§c✖ На игроке нет наручников!"));
            return false;
        }
        HandcuffManager manager = get(thief.level());
        if (manager.activePickpockets.containsKey(thief.getUUID())) {
            thief.sendSystemMessage(Component.literal("§c✖ Вы уже взламываете наручники!"));
            return false;
        }
        if (thief.distanceTo(target) > 3.0) {
            thief.sendSystemMessage(Component.literal("§c✖ Подойдите ближе к игроку!"));
            return false;
        }

        PickpocketSession session = new PickpocketSession(thief.getUUID(), target.getUUID());
        manager.activePickpockets.put(thief.getUUID(), session);
        manager.setDirty();

        thief.sendSystemMessage(Component.literal("§e⚡ Начинается взлом наручников... Не отходите!"));
        target.sendSystemMessage(Component.literal("§c⚠ Кто-то пытается взломать ваши наручники!"));

        return true;
    }

    private void tickPickpockets() {
        if (activePickpockets.isEmpty()) return;

        List<UUID> toRemove = new ArrayList<>();

        for (Map.Entry<UUID, PickpocketSession> entry : activePickpockets.entrySet()) {
            UUID thiefId = entry.getKey();
            PickpocketSession session = entry.getValue();

            ServerPlayer thief = getPlayer(thiefId);
            ServerPlayer target = getPlayer(session.targetId);

            if (thief == null || target == null || !target.isAlive()) {
                toRemove.add(thiefId);
                continue;
            }

            if (thief.distanceTo(target) > 3.0) {
                thief.sendSystemMessage(Component.literal("§c✖ Вы отошли от цели! Взлом прерван."));
                target.sendSystemMessage(Component.literal("§c✖ Взлом наручников прерван."));
                toRemove.add(thiefId);
                continue;
            }

            if (!isCuffed(target)) {
                thief.sendSystemMessage(Component.literal("§c✖ Наручники уже сняты!"));
                toRemove.add(thiefId);
                continue;
            }

            int elapsed = session.getElapsedSeconds();
            int maxTime = ServerConfig.COMMON.handcuffs.pickpocketTimeSeconds.get();

            int remaining = maxTime - elapsed;
            if (remaining > 0) {
                thief.displayClientMessage(
                        Component.literal("§e⏳ Взлом наручников: §a" + remaining + " сек"),
                        true
                );
                target.displayClientMessage(
                        Component.literal("§c⏳ Взлом ваших наручников: §e" + remaining + " сек"),
                        true
                );
            }

            if (elapsed >= maxTime) {
                boolean success = Math.random() * 100 < ServerConfig.COMMON.handcuffs.pickpocketChancePercent.get();
                if (success) {
                    releaseSuspect(target);
                    thief.sendSystemMessage(Component.literal("§a§l✓ ВЫ ВЗЛОМАЛИ НАРУЧНИКИ!"));
                    target.sendSystemMessage(Component.literal("§a✓ Наручники взломаны!"));
                } else {
                    thief.sendSystemMessage(Component.literal("§c✖ Взлом не удался!"));
                    target.sendSystemMessage(Component.literal("§c✖ Попытка взлома провалилась."));
                }

                if (ServerConfig.COMMON.handcuffs.removeLockpickOnPickpocket.get()) {
                    ItemStack lockpick = findLockpick(thief);
                    if (!lockpick.isEmpty()) {
                        lockpick.shrink(1);
                    }
                }

                toRemove.add(thiefId);
            }
        }

        for (UUID id : toRemove) {
            activePickpockets.remove(id);
        }
        if (!toRemove.isEmpty()) setDirty();
    }

    private static ItemStack findLockpick(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof LockpickItem && LockpickItem.isValidLockpick(stack, player)) {
                return stack;
            }
        }
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof LockpickItem && LockpickItem.isValidLockpick(main, player)) {
            return main;
        }
        return ItemStack.EMPTY;
    }

    private static ServerPlayer getPlayer(UUID uuid) {
        if (RussianMoneyMod.getServer() == null) return null;
        return RussianMoneyMod.getServer().getPlayerList().getPlayer(uuid);
    }

    // ===== СЛЕДОВАНИЕ =====

    public void tickFollowing(ServerPlayer player) {
        if (!followingMap.containsKey(player.getUUID())) {
            return;
        }

        UUID officerId = followingMap.get(player.getUUID());
        ServerPlayer officer = getPlayer(officerId);

        if (officer == null || !officer.isAlive()) {
            followingMap.remove(player.getUUID());
            player.getPersistentData().remove("rm_following_officer");

            CuffedInfo info = cuffedMap.get(player.getUUID());
            if (info != null) {
                info.isFollowing = false;
            }

            player.sendSystemMessage(Component.literal("§cВас перестали вести"));
            setDirty();
            return;
        }

        double distance = player.distanceTo(officer);
        double teleportDist = ServerConfig.COMMON.handcuffs.followTeleportDistance.get();

        if (distance > teleportDist) {
            player.teleportTo(officer.getX(), officer.getY(), officer.getZ());
            player.setDeltaMovement(officer.getDeltaMovement().x, 0.0D, officer.getDeltaMovement().z);
            player.sendSystemMessage(Component.literal("§c⚠ Не отставайте!"));
            return;
        }

        if (distance <= 2.2D) {
            Vec3 velocity = player.getDeltaMovement();
            player.setDeltaMovement(velocity.x * 0.5D, velocity.y, velocity.z * 0.5D);
            return;
        }

        double dx = officer.getX() - player.getX();
        double dz = officer.getZ() - player.getZ();
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);

        if (horizontalDistance < 0.001D) {
            return;
        }

        dx /= horizontalDistance;
        dz /= horizontalDistance;

        double speed = 0.5D;
        if (officer.getDeltaMovement().horizontalDistance() > 0.25D) {
            speed = 0.55D;
        }

        double vertical = player.getDeltaMovement().y;
        if (officer.getDeltaMovement().y > 0.1D) {
            vertical = officer.getDeltaMovement().y * 0.8D;
        } else if (officer.getDeltaMovement().y < -0.1D) {
            vertical = officer.getDeltaMovement().y;
        }

        player.setDeltaMovement(dx * speed, vertical, dz * speed);
        player.hurtMarked = true;
    }

    // ===== TICK =====

    public static void tickAll(ServerLevel level) {
        HandcuffManager manager = get(level);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (!isCuffed(player)) continue;
            if (manager.followingMap.containsKey(player.getUUID())) {
                manager.tickFollowing(player);
            } else {
                player.setOnGround(true);
                player.setDeltaMovement(0D, 0D, 0D);
            }
        }
        manager.tickPickpockets();
    }

    // ===== PENDING JAIL =====

    public static CompoundTag loadPendingJail(UUID playerId) {
        try {
            Path modDir = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("pending_jail");
            Path filePath = modDir.resolve(playerId.toString() + ".dat");
            if (Files.exists(filePath)) {
                return NbtIo.readCompressed(filePath, NbtAccounter.unlimitedHeap());
            }
        } catch (IOException e) {
            RussianMoneyMod.LOGGER.error("Ошибка загрузки данных о тюрьме для {}: {}", playerId, e.getMessage());
        }
        return null;
    }

    public static void deletePendingJail(UUID playerId) {
        try {
            Path modDir = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("pending_jail");
            Path filePath = modDir.resolve(playerId.toString() + ".dat");
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            RussianMoneyMod.LOGGER.error("Ошибка удаления pending-файла для {}: {}", playerId, e.getMessage());
        }
    }

    public static void savePendingJail(ServerPlayer player, int minutes, String reason) {
        try {
            Path modDir = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("pending_jail");
            Files.createDirectories(modDir);
            
            Path filePath = modDir.resolve(player.getUUID().toString() + ".dat");
            
            CompoundTag jailData = new CompoundTag();
            jailData.putString("playerName", player.getName().getString());
            
            var jail = com.mendi.russianmoneymod.jail.data.JailSystem.get(player.level());
            var cell = jail.getBestCell();
            String cellId = cell != null ? cell.id : "cell_1";
            
            jailData.putString("cellId", cellId);
            jailData.putInt("minutes", minutes);
            jailData.putString("reason", reason);
            jailData.putString("jailedBy", "Система");
            
            NbtIo.writeCompressed(jailData, filePath);
            
            RussianMoneyMod.LOGGER.info("Сохранены данные о тюрьме для {}: {} мин", player.getUUID(), minutes);
        } catch (IOException e) {
            RussianMoneyMod.LOGGER.error("Ошибка сохранения данных о тюрьме: {}", e.getMessage());
        }
    }

    // ===== СОХРАНЕНИЕ =====

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag cuffedTag = new CompoundTag();
        for (Map.Entry<UUID, CuffedInfo> entry : cuffedMap.entrySet()) {
            CompoundTag ct = new CompoundTag();
            ct.putUUID("officer", entry.getValue().officerId);
            ct.putBoolean("following", entry.getValue().isFollowing);
            cuffedTag.put(entry.getKey().toString(), ct);
        }
        tag.put("cuffed", cuffedTag);

        CompoundTag followTag = new CompoundTag();
        for (Map.Entry<UUID, UUID> entry : followingMap.entrySet()) {
            followTag.putUUID(entry.getKey().toString(), entry.getValue());
        }
        tag.put("following", followTag);

        return tag;
    }

    public void load(CompoundTag tag) {
        cuffedMap.clear();
        followingMap.clear();
        activePickpockets.clear();

        if (tag.contains("cuffed")) {
            CompoundTag cuffedTag = tag.getCompound("cuffed");
            for (String key : cuffedTag.getAllKeys()) {
                try {
                    CompoundTag ct = cuffedTag.getCompound(key);
                    UUID suspectId = UUID.fromString(key);
                    UUID officerId = ct.getUUID("officer");
                    CuffedInfo info = new CuffedInfo(suspectId, officerId);
                    info.isFollowing = ct.getBoolean("following");
                    cuffedMap.put(suspectId, info);
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("following")) {
            CompoundTag followTag = tag.getCompound("following");
            for (String key : followTag.getAllKeys()) {
                try {
                    followingMap.put(UUID.fromString(key), followTag.getUUID(key));
                } catch (Exception ignored) {}
            }
        }
    }
    public static StoredInventory getStoredInventory(UUID playerId) {
        return storedInventories.get(playerId);
    }

    public static void removeItemFromStored(UUID playerId, int slot) {
        StoredInventory stored = storedInventories.get(playerId);
        if (stored != null && slot >= 0 && slot < stored.mainInventory.size()) {
            stored.mainInventory.set(slot, ItemStack.EMPTY);
        }
    }

    public static void removeItemsFromStored(UUID playerId, List<Integer> slots) {
        StoredInventory stored = storedInventories.get(playerId);
        if (stored != null) {
            for (int slot : slots) {
                if (slot >= 0 && slot < stored.mainInventory.size()) {
                    stored.mainInventory.set(slot, ItemStack.EMPTY);
                }
            }
        }
    }
}