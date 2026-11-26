package com.mendi.russianmoneymod.bandit;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class BanditManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_bandits";

    private final Map<UUID, BanditInfo> tiedPlayers = new HashMap<>();
    private final Map<UUID, UUID> leadingMap = new HashMap<>();
    public final Map<UUID, UntieSession> activeUntie = new HashMap<>();
    private final Map<UUID, ScissorsUntieSession> activeScissorsUntie = new HashMap<>();

    private static final Map<UUID, StoredInventory> storedInventories = new HashMap<>();

    private static final Map<UUID, Long> lastClickTime = new HashMap<>();
    private static final Map<UUID, Integer> suspiciousClicks = new HashMap<>();
    private static final Map<UUID, Long> banUntil = new HashMap<>();

    public static class StoredInventory {
        public final List<ItemStack> mainInventory = new ArrayList<>();
        public final List<ItemStack> armorInventory = new ArrayList<>();
        public final List<ItemStack> offhandInventory = new ArrayList<>();
        public int selectedSlot;

        public StoredInventory(ServerPlayer player) {
            for (int i = 0; i < 36; i++) {
                mainInventory.add(player.getInventory().getItem(i).copy());
            }
            for (int i = 0; i < 4; i++) {
                armorInventory.add(player.getInventory().armor.get(i).copy());
            }
            offhandInventory.add(player.getInventory().offhand.get(0).copy());
            selectedSlot = player.getInventory().selected;
        }

        public void restore(ServerPlayer player) {
            player.getInventory().clearContent();
            for (int i = 0; i < Math.min(36, mainInventory.size()); i++) {
                player.getInventory().setItem(i, mainInventory.get(i).copy());
            }
            for (int i = 0; i < Math.min(4, armorInventory.size()); i++) {
                player.getInventory().armor.set(i, armorInventory.get(i).copy());
            }
            if (!offhandInventory.isEmpty()) {
                player.getInventory().offhand.set(0, offhandInventory.get(0).copy());
            }
            player.getInventory().selected = selectedSlot;
        }
    }

    public static BanditManager get(Level level) {
        if (level.isClientSide) return new BanditManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(
                        BanditManager::new,
                        (tag, provider) -> {
                            BanditManager bm = new BanditManager();
                            bm.load(tag);
                            return bm;
                        }
                ),
                DATA_NAME
        );
    }

    public static class BanditInfo {
        public final UUID victimId;
        public final UUID banditId;
        public final long tiedAt;
        public boolean isLeading = false;

        public BanditInfo(UUID victimId, UUID banditId) {
            this.victimId = victimId;
            this.banditId = banditId;
            this.tiedAt = System.currentTimeMillis();
        }
    }

    public static class UntieSession {
        public final UUID victimId;
        public int progress;
        public long lastClickTime;
        public long sessionStartTime;

        public UntieSession(UUID victimId) {
            this.victimId = victimId;
            this.progress = 0;
            this.lastClickTime = 0;
            this.sessionStartTime = System.currentTimeMillis();
        }
    }

    public static class ScissorsUntieSession {
        public final UUID victimId;
        public final UUID rescuerId;
        public final long startTime;
        public boolean isMoving = false;

        public ScissorsUntieSession(UUID victimId, UUID rescuerId) {
            this.victimId = victimId;
            this.rescuerId = rescuerId;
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

    private static void clearInventory(ServerPlayer player) {
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, ItemStack.EMPTY);
        }
        player.getInventory().offhand.set(0, ItemStack.EMPTY);
        player.getInventory().selected = 0;
    }

    private static void restoreInventory(ServerPlayer player) {
        StoredInventory stored = storedInventories.remove(player.getUUID());
        if (stored != null) {
            stored.restore(player);
            player.sendSystemMessage(Component.literal("§a✓ Ваш инвентарь возвращён."));
        }
    }

    // ==========================================
    // СТАТИЧЕСКИЕ МЕТОДЫ
    // ==========================================

    public static boolean isTied(ServerPlayer player) {
        BanditManager manager = get(player.level());
        return manager.tiedPlayers.containsKey(player.getUUID());
    }

    public static boolean isFollowing(ServerPlayer player) {
        BanditManager manager = get(player.level());
        return manager.leadingMap.containsKey(player.getUUID());
    }

    public static UUID getTyingBandit(ServerPlayer victim) {
        BanditManager manager = get(victim.level());
        BanditInfo info = manager.tiedPlayers.get(victim.getUUID());
        return info != null ? info.banditId : null;
    }

    public static void startLeading(ServerPlayer bandit, ServerPlayer victim) {
        BanditManager manager = get(bandit.level());
        BanditInfo info = manager.tiedPlayers.get(victim.getUUID());
        if (info == null || !info.banditId.equals(bandit.getUUID())) {
            bandit.sendSystemMessage(Component.literal("§c✖ Вы не можете вести этого игрока!"));
            return;
        }
        info.isLeading = true;
        manager.leadingMap.put(victim.getUUID(), bandit.getUUID());
        victim.getPersistentData().putBoolean("rm_tied_following_bandit", true);
        clearLockPosition(victim);
        manager.setDirty();

        bandit.sendSystemMessage(Component.literal("§a✓ Вы ведёте §e" + victim.getName().getString()));
        victim.sendSystemMessage(Component.literal("§7Вас ведёт §e" + bandit.getName().getString()));
    }

    public static void stopLeading(ServerPlayer bandit, ServerPlayer victim) {
        BanditManager manager = get(bandit.level());
        BanditInfo info = manager.tiedPlayers.get(victim.getUUID());
        if (info != null) info.isLeading = false;
        manager.leadingMap.remove(victim.getUUID());
        victim.getPersistentData().remove("rm_tied_following_bandit");
        lockPosition(victim);
        manager.setDirty();

        bandit.sendSystemMessage(Component.literal("§7Вы перестали вести §e" + victim.getName().getString()));
    }

    public static void tiePlayer(ServerPlayer bandit, ServerPlayer victim) {
        BanditManager manager = get(bandit.level());
        
        if (manager.tiedPlayers.containsKey(victim.getUUID())) {
            untiePlayer(victim);
        }

        StoredInventory stored = new StoredInventory(victim);
        storedInventories.put(victim.getUUID(), stored);
        clearInventory(victim);

        manager.tiedPlayers.put(victim.getUUID(), new BanditInfo(victim.getUUID(), bandit.getUUID()));
        manager.setDirty();

        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 5, false, false, false));
        victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Integer.MAX_VALUE, 5, false, false, false));

        victim.getPersistentData().putBoolean("rm_tied", true);
        victim.getPersistentData().putBoolean("rm_tied_can_interact", false);
        victim.getPersistentData().putBoolean("rm_is_restrained", true);
        lockPosition(victim);

        bandit.sendSystemMessage(Component.literal("§a✓ Игрок §e" + victim.getName().getString() + " §aсвязан!"));
        victim.sendSystemMessage(Component.literal("§c§l⚠ ВАС СВЯЗАЛИ!"));
        victim.sendSystemMessage(Component.literal("§7Ваш инвентарь временно изъят."));
        
        int maxTime = ServerConfig.COMMON.bandit.untieTimeSeconds.get();
        int clicksPerSec = ServerConfig.COMMON.bandit.clicksPerSecond.get();
        int totalClicks = maxTime * clicksPerSec;
        //victim.sendSystemMessage(Component.literal("§7Для освобождения кликайте ЛКМ! Нужно " + totalClicks + " кликов (≈" + maxTime + " сек)"));

        bandit.level().playSound(null, bandit.blockPosition(),
                net.minecraft.sounds.SoundEvents.LEASH_KNOT_PLACE,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void untiePlayer(ServerPlayer victim) {
        BanditManager manager = get(victim.level());
        BanditInfo info = manager.tiedPlayers.remove(victim.getUUID());
        
        manager.leadingMap.remove(victim.getUUID());
        clearTiedState(victim);

        victim.getPersistentData().remove("rm_tied");
        victim.getPersistentData().remove("rm_tied_can_interact");
        victim.getPersistentData().remove("rm_tied_following_bandit");
        victim.getPersistentData().remove("rm_is_restrained");
        clearLockPosition(victim);

        manager.activeUntie.remove(victim.getUUID());
        lastClickTime.remove(victim.getUUID());
        suspiciousClicks.remove(victim.getUUID());
        banUntil.remove(victim.getUUID());

        restoreInventory(victim);

        if (info != null) {
            ServerPlayer bandit = victim.getServer().getPlayerList().getPlayer(info.banditId);
            if (bandit != null) {
                bandit.sendSystemMessage(Component.literal("§c§l⚠ Игрок §e" + victim.getName().getString() + " §cосвободился!"));
            }
        }

        victim.level().playSound(null, victim.blockPosition(),
                net.minecraft.sounds.SoundEvents.CHAIN_BREAK,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);

        manager.setDirty();
    }

    private static void clearTiedState(ServerPlayer player) {
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.WEAKNESS);
    }

    // ==========================================
    // ОСВОБОЖДЕНИЕ ЧЕРЕЗ ЛКМ
    // ==========================================

    public static boolean processUntieClick(ServerPlayer player) {
        RussianMoneyMod.LOGGER.info("processUntieClick вызван для {}", player.getName().getString());
        
        if (!isTied(player)) {
            RussianMoneyMod.LOGGER.info("Игрок НЕ связан!");
            player.displayClientMessage(Component.literal("§c✖ Вы не связаны!"), true);
            return false;
        }

        RussianMoneyMod.LOGGER.info("Игрок связан, продолжаем...");

        UUID playerId = player.getUUID();
        long currentTime = System.currentTimeMillis();

        // ===== АНТИЧИТ =====
        if (banUntil.containsKey(playerId)) {
            long banTime = banUntil.get(playerId);
            if (currentTime < banTime) {
                long remaining = (banTime - currentTime) / 1000;
                player.displayClientMessage(
                    Component.literal("§c§l⚠ ВЫ ЗАБЛОКИРОВАНЫ НА " + remaining + " СЕК!"),
                    true
                );
                return false;
            } else {
                banUntil.remove(playerId);
                suspiciousClicks.remove(playerId);
            }
        }

        int cooldownMs = 80;

        if (lastClickTime.containsKey(playerId)) {
            long timeSinceLastClick = currentTime - lastClickTime.get(playerId);
            if (timeSinceLastClick < cooldownMs) {
                int sus = suspiciousClicks.getOrDefault(playerId, 0) + 1;
                suspiciousClicks.put(playerId, sus);
                
                if (sus >= 10) {
                    banUntil.put(playerId, currentTime + 30000);
                    suspiciousClicks.remove(playerId);
                    player.sendSystemMessage(Component.literal("§c§l⚠ АВТОКЛИКЕР! БАН 30 СЕК!"));
                    return false;
                }
                player.displayClientMessage(
                    Component.literal("§c⚠ Слишком быстро! (" + sus + "/10)"),
                    true
                );
                return false;
            }
        }

        lastClickTime.put(playerId, currentTime);
        int sus = suspiciousClicks.getOrDefault(playerId, 0);
        if (sus > 0) suspiciousClicks.put(playerId, sus - 1);

        // ===== ПРОГРЕСС =====
        BanditManager manager = get(player.level());
        UntieSession session = manager.activeUntie.get(playerId);
        
        if (session == null) {
            session = new UntieSession(playerId);
            manager.activeUntie.put(playerId, session);
            manager.setDirty();
        }

        // Проверка движения
        if (isPlayerMoving(player)) {
            session.progress = Math.max(0, session.progress - 5);
            player.displayClientMessage(
                Component.literal("§c✖ Не двигайся! Прогресс: " + session.progress + "%"),
                true
            );
            return false;
        }

        // Сброс если долго не кликал
        long timeSinceLastProgress = currentTime - session.lastClickTime;
        if (session.lastClickTime > 0 && timeSinceLastProgress > 2000) {
            session.progress = 0;
            player.displayClientMessage(
                Component.literal("§c✖ Слишком долго! Прогресс сброшен."),
                true
            );
            return false;
        }
        session.lastClickTime = currentTime;

        // ===== РАСЧЁТ ПРОГРЕССА =====
        int maxTime = ServerConfig.COMMON.bandit.untieTimeSeconds.get();
        int clicksPerSec = ServerConfig.COMMON.bandit.clicksPerSecond.get();
        int totalClicks = maxTime * clicksPerSec;
        int increment = 100 / totalClicks;
        if (increment < 1) increment = 1;
        
        session.progress = Math.min(100, session.progress + increment);
        manager.setDirty();

        // Прогресс бар
        String progressBar = getProgressBar(session.progress);
        player.displayClientMessage(
            Component.literal("§e⛓ Освобождение: " + progressBar + " §7(" + session.progress + "%)"),
            true
        );

        // Звук и частицы
        player.level().playSound(null, player.blockPosition(),
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.3F, 1.0F);

        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(
                net.minecraft.core.particles.ParticleTypes.CRIT,
                player.getX(), player.getY() + 1, player.getZ(),
                3, 0.2, 0.2, 0.2, 0.1
            );
        }

        // Проверка на освобождение
        if (session.progress >= 100) {
            int chance = ServerConfig.COMMON.bandit.untieChancePercent.get();
            if (Math.random() * 100 < chance) {
                untiePlayer(player);
                player.sendSystemMessage(Component.literal("§a§l✓ ВЫ ОСВОБОДИЛИСЬ!"));
                player.level().playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                manager.activeUntie.remove(playerId);
            } else {
                session.progress = 0;
                session.sessionStartTime = System.currentTimeMillis();
                player.sendSystemMessage(Component.literal("§c✖ Освобождение не удалось! Начни заново."));
                player.level().playSound(null, player.blockPosition(),
                        net.minecraft.sounds.SoundEvents.VILLAGER_NO,
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            manager.setDirty();
            return true;
        }

        return true;
    }

    private static String getProgressBar(int progress) {
        int segments = 20;
        int filled = (progress * segments) / 100;
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < segments; i++) {
            bar.append(i < filled ? "§a█" : "§7█");
        }
        return bar.toString();
    }

    // ==========================================
    // НОЖНИЦЫ
    // ==========================================

    public static boolean startScissorsUntie(ServerPlayer rescuer, ServerPlayer victim) {
        if (!isTied(victim)) {
            rescuer.sendSystemMessage(Component.literal("§c✖ Игрок не связан!"));
            return false;
        }
        if (rescuer.equals(victim)) {
            rescuer.sendSystemMessage(Component.literal("§c✖ Нельзя освободить самого себя ножницами!"));
            return false;
        }
        BanditManager manager = get(rescuer.level());
        if (manager.activeScissorsUntie.containsKey(victim.getUUID())) {
            rescuer.sendSystemMessage(Component.literal("§c✖ Уже кто-то освобождает этого игрока!"));
            return false;
        }
        manager.activeScissorsUntie.put(victim.getUUID(), new ScissorsUntieSession(victim.getUUID(), rescuer.getUUID()));
        manager.setDirty();

        int time = ServerConfig.COMMON.bandit.scissorsUntieTimeSeconds.get();
        rescuer.sendSystemMessage(Component.literal("§e⏳ Освобождение ножницами... " + time + " сек. НЕ ДВИГАЙТЕСЬ!"));
        victim.sendSystemMessage(Component.literal("§e⏳ Вас освобождают ножницами... " + time + " сек."));
        return true;
    }

    // ==========================================
    // ВСПОМОГАТЕЛЬНЫЕ
    // ==========================================

    private static boolean isPlayerMoving(ServerPlayer player) {
        double hSpeed = player.getDeltaMovement().horizontalDistanceSqr();
        if (hSpeed > 0.001) return true;
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        return (dx * dx + dz * dz) > 0.001;
    }

    private static ServerPlayer getPlayer(UUID uuid) {
        if (RussianMoneyMod.getServer() == null) return null;
        return RussianMoneyMod.getServer().getPlayerList().getPlayer(uuid);
    }

    // ==========================================
    // TICK
    // ==========================================

    private void tickScissorsUntie() {
        if (activeScissorsUntie.isEmpty()) return;

        List<UUID> toRemove = new ArrayList<>();
        for (Map.Entry<UUID, ScissorsUntieSession> entry : activeScissorsUntie.entrySet()) {
            UUID victimId = entry.getKey();
            ScissorsUntieSession session = entry.getValue();

            ServerPlayer victim = getPlayer(victimId);
            ServerPlayer rescuer = getPlayer(session.rescuerId);
            if (victim == null || !victim.isAlive() || rescuer == null || !rescuer.isAlive()) {
                toRemove.add(victimId);
                continue;
            }

            if (!isTied(victim)) {
                rescuer.sendSystemMessage(Component.literal("§a✓ Игрок уже освободился!"));
                toRemove.add(victimId);
                continue;
            }

            if (rescuer.distanceTo(victim) > 3.0) {
                rescuer.sendSystemMessage(Component.literal("§c✖ Вы отошли от игрока!"));
                victim.sendSystemMessage(Component.literal("§c✖ Освобождение прервано."));
                toRemove.add(victimId);
                continue;
            }

            if (isPlayerMoving(rescuer) || isPlayerMoving(victim)) {
                session.isMoving = true;
            }

            if (session.isMoving) {
                rescuer.displayClientMessage(
                        Component.literal("§c✖ Не двигайтесь! Освобождение прервано."),
                        true
                );
                victim.displayClientMessage(
                        Component.literal("§c✖ Освобождение прервано."),
                        true
                );
                toRemove.add(victimId);
                continue;
            }

            int elapsed = session.getElapsedSeconds();
            int maxTime = ServerConfig.COMMON.bandit.scissorsUntieTimeSeconds.get();
            int remaining = maxTime - elapsed;

            if (remaining > 0) {
                rescuer.displayClientMessage(
                        Component.literal("§e⏳ Освобождение ножницами: §a" + remaining + " сек"),
                        true
                );
                victim.displayClientMessage(
                        Component.literal("§e⏳ Освобождение ножницами: §a" + remaining + " сек"),
                        true
                );
            }

            if (elapsed >= maxTime) {
                untiePlayer(victim);
                rescuer.sendSystemMessage(Component.literal("§a§l✓ ВЫ ОСВОБОДИЛИ ИГРОКА!"));
                victim.sendSystemMessage(Component.literal("§a✓ Вас освободили ножницами!"));
                toRemove.add(victimId);
            }
        }
        for (UUID id : toRemove) {
            activeScissorsUntie.remove(id);
        }
        if (!toRemove.isEmpty()) setDirty();
    }

    public void tickFollowing(ServerPlayer player) {
        if (!leadingMap.containsKey(player.getUUID())) {
            return;
        }

        UUID banditId = leadingMap.get(player.getUUID());
        ServerPlayer bandit = getPlayer(banditId);

        if (bandit == null || !bandit.isAlive()) {
            leadingMap.remove(player.getUUID());
            player.getPersistentData().remove("rm_tied_following_bandit");

            BanditInfo info = tiedPlayers.get(player.getUUID());
            if (info != null) {
                info.isLeading = false;
            }

            player.sendSystemMessage(Component.literal("§cВас перестали вести"));
            setDirty();
            return;
        }

        double distance = player.distanceTo(bandit);

        if (distance > 8.0D) {
            player.teleportTo(bandit.getX(), bandit.getY(), bandit.getZ());
            player.setDeltaMovement(bandit.getDeltaMovement().x, 0.0D, bandit.getDeltaMovement().z);
            player.sendSystemMessage(Component.literal("§c⚠ Не отставайте!"));
            return;
        }

        if (distance <= 2.2D) {
            Vec3 velocity = player.getDeltaMovement();
            player.setDeltaMovement(velocity.x * 0.5D, velocity.y, velocity.z * 0.5D);
            return;
        }

        double dx = bandit.getX() - player.getX();
        double dz = bandit.getZ() - player.getZ();
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);

        if (horizontalDistance < 0.001D) {
            return;
        }

        dx /= horizontalDistance;
        dz /= horizontalDistance;

        double speed = 0.5D;
        if (bandit.getDeltaMovement().horizontalDistance() > 0.25D) {
            speed = 0.55D;
        }

        double vertical = player.getDeltaMovement().y;
        if (bandit.getDeltaMovement().y > 0.1D) {
            vertical = bandit.getDeltaMovement().y * 0.8D;
        } else if (bandit.getDeltaMovement().y < -0.1D) {
            vertical = bandit.getDeltaMovement().y;
        }

        player.setDeltaMovement(dx * speed, vertical, dz * speed);
        player.hurtMarked = true;
    }

    public static void tickAll(ServerLevel level) {
        BanditManager manager = get(level);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (!isTied(player)) continue;
            if (player.getDeltaMovement().y > 0D) {
                player.setDeltaMovement(player.getDeltaMovement().x, 0D, player.getDeltaMovement().z);
            }
            if (manager.leadingMap.containsKey(player.getUUID())) {
                manager.tickFollowing(player);
            }
        }
        manager.tickScissorsUntie();
    }

    // ==========================================
    // СОХРАНЕНИЕ
    // ==========================================

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag tiedTag = new CompoundTag();
        for (Map.Entry<UUID, BanditInfo> entry : tiedPlayers.entrySet()) {
            CompoundTag ct = new CompoundTag();
            ct.putUUID("bandit", entry.getValue().banditId);
            ct.putBoolean("following", entry.getValue().isLeading);
            tiedTag.put(entry.getKey().toString(), ct);
        }
        tag.put("tied", tiedTag);

        CompoundTag leadingTag = new CompoundTag();
        for (Map.Entry<UUID, UUID> entry : leadingMap.entrySet()) {
            leadingTag.putUUID(entry.getKey().toString(), entry.getValue());
        }
        tag.put("leading", leadingTag);

        return tag;
    }

    public void load(CompoundTag tag) {
        tiedPlayers.clear();
        leadingMap.clear();
        activeUntie.clear();
        activeScissorsUntie.clear();

        if (tag.contains("tied")) {
            CompoundTag tiedTag = tag.getCompound("tied");
            for (String key : tiedTag.getAllKeys()) {
                try {
                    CompoundTag ct = tiedTag.getCompound(key);
                    UUID victimId = UUID.fromString(key);
                    UUID banditId = ct.getUUID("bandit");
                    BanditInfo info = new BanditInfo(victimId, banditId);
                    info.isLeading = ct.getBoolean("following");
                    tiedPlayers.put(victimId, info);
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("leading")) {
            CompoundTag leadingTag = tag.getCompound("leading");
            for (String key : leadingTag.getAllKeys()) {
                try {
                    leadingMap.put(UUID.fromString(key), leadingTag.getUUID(key));
                } catch (Exception ignored) {}
            }
        }
    }
}