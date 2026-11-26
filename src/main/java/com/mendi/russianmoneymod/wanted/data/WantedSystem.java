// Файл: WantedSystem.java
package com.mendi.russianmoneymod.wanted.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ConfigManager;
import com.mendi.russianmoneymod.jail.data.JailSystem;
import com.mendi.russianmoneymod.passport.PassportManager;
import com.mendi.russianmoneymod.core.network.PacketHandler;
import com.mendi.russianmoneymod.wanted.network.WantedSyncPacket;
import com.mendi.russianmoneymod.police.data.PoliceRankManager;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.*;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class WantedSystem extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_wanted";

    private final Map<UUID, WantedPlayer> wantedPlayers = new HashMap<>();
    private final Map<UUID, Long> wantedExpireTimes = new HashMap<>();

    public static WantedSystem get(Level level) {
        if (level.isClientSide) return new WantedSystem();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                WantedSystem::new,
                (tag, provider) -> {
                    WantedSystem ws = new WantedSystem();
                    ws.load(tag);
                    return ws;
                }
            ),
            DATA_NAME
        );
    }

    public WantedSystem() {
    }

    public WantedSystem(CompoundTag tag) { load(tag); }

    public static class WantedPlayer {
        public final UUID playerId;
        public String playerName;
        public WantedLevel level;
        public long wantedSince;
        public String reason;
        public UUID addedBy;

        public WantedPlayer(UUID playerId, String playerName, WantedLevel level, String reason, UUID addedBy) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.level = level;
            this.wantedSince = System.currentTimeMillis();
            this.reason = reason;
            this.addedBy = addedBy;
        }

        public Component getFormattedInfo() {
            StringBuilder sb = new StringBuilder();
            sb.append("§c§l╔══════════════════════════╗\n");
            sb.append("§c§l║        В РОЗЫСКЕ         ║\n");
            sb.append("§c§l╚══════════════════════════╝\n");
            sb.append("§f┌────────────────────────────┐\n");
            sb.append("§f│ §7Игрок: §e").append(playerName).append("\n");
            sb.append("§f│ §7Уровень: ").append(level.getDisplayName()).append("\n");
            sb.append("§f│ §7Причина: §7").append(reason).append("\n");
            sb.append("§f│ §7Срок: §e").append(getJailMinutes()).append(" мин\n");
            sb.append("§f│ §7Награда: §a").append(level.getBountyReward()).append("₽\n");
            sb.append("§f└────────────────────────────┘\n");
            return Component.literal(sb.toString());
        }

        public int getJailMinutes() {
            return ConfigManager.getJailTimeForStars(level.getLevel());
        }
    }

    // ====== УПРАВЛЕНИЕ РОЗЫСКОМ ======

    public boolean addWanted(ServerPlayer adder, ServerPlayer target, int stars, String reason) {
        if (stars < 1 || stars > 6) {
            if (!adder.getUUID().equals(target.getUUID())) {
                adder.sendSystemMessage(Component.literal("§c✖ Количество звёзд от 1 до 6!"));
            }
            return false;
        }

        WantedLevel level = WantedLevel.getByLevel(stars);
        WantedPlayer existing = wantedPlayers.get(target.getUUID());

        if (existing != null) {
            existing.level = level;
            existing.reason = reason;
            existing.addedBy = adder.getUUID();
            existing.wantedSince = System.currentTimeMillis();
        } else {
            wantedPlayers.put(target.getUUID(), new WantedPlayer(
                target.getUUID(), target.getName().getString(), level, reason, adder.getUUID()
            ));
        }

        setDirty();
        syncWantedLevel(target);

        if (!adder.getUUID().equals(target.getUUID())) {
            String starsDisplay = getStarsDisplay(stars);

            String message = String.format(
                "§c§l╔══════════════════════════╗\n" +
                "§c§l║     ОБЪЯВЛЕН РОЗЫСК!     ║\n" +
                "§c§l╚══════════════════════════╝\n" +
                " §fИгрок: §e%s\n" +
                " §fУровень: %s\n" +
                " §fПричина: §7%s\n" +
                " §fКем: §7%s",
                target.getName().getString(),
                starsDisplay,
                reason,
                adder.getName().getString()
            );

            for (ServerPlayer player : adder.getServer().getPlayerList().getPlayers()) {
                player.sendSystemMessage(Component.literal(message));
            }

            target.sendSystemMessage(Component.literal(" §c§l⚠ ВЫ ОБЪЯВЛЕНЫ В РОЗЫСК! ⚠"));

        } else {
            String starsDisplay = getStarsDisplay(stars);

            target.sendSystemMessage(Component.literal(
                " §c⚠ Вы объявлены в розыск! " + starsDisplay
            ));

            for (ServerPlayer player : target.getServer().getPlayerList().getPlayers()) {
                if (!player.equals(target) && Math.random() < 0.1) {
                    player.sendSystemMessage(Component.literal(
                        " §7[Слух] Говорят, §e" + target.getName().getString() + " §7в розыске..."
                    ));
                }
            }
        }

        RussianMoneyMod.LOGGER.info("Игрок {} объявлен в розыск {} звезд", 
            target.getName().getString(), stars);
        PassportManager.get(adder.level()).recordWanted(target, stars, reason);

        return true;
    }

    private String getStarsDisplay(int stars) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < stars; i++) {
            if (i < 2) sb.append("§e★");
            else if (i < 4) sb.append("§6★");
            else sb.append("§c★");
        }
        return sb.toString();
    }

    public boolean removeWanted(ServerPlayer remover, ServerPlayer target) {
        WantedPlayer wanted = wantedPlayers.remove(target.getUUID());
        if (wanted == null) {
            if (remover != null && !remover.getUUID().equals(target.getUUID())) {
                remover.sendSystemMessage(Component.literal("§c✖ Игрок не в розыске!"));
            }
            PassportManager.get(remover.level()).recordWantedRemoved(target);
            return false;
        }

        wantedExpireTimes.remove(target.getUUID());
        setDirty();
        syncWantedLevel(target);

        if (remover != null && !remover.getUUID().equals(target.getUUID())) {
            String message = String.format(
                "§a§l╔══════════════════════════╗\n" +
                "§a§l║      РОЗЫСК СНЯТ!        ║\n" +
                "§a§l╚══════════════════════════╝\n" +
                " §fИгрок: §e%s\n" +
                " §fСнял: §7%s",
                target.getName().getString(),
                remover.getName().getString()
            );

            for (ServerPlayer player : remover.getServer().getPlayerList().getPlayers()) {
                player.sendSystemMessage(Component.literal(message));
            }

            target.sendSystemMessage(Component.literal(" §a✓ С вас снят розыск"));
        }

        return true;
    }

    public boolean arrestWanted(ServerPlayer officer, ServerPlayer target) {
        WantedPlayer wanted = wantedPlayers.get(target.getUUID());
        if (wanted == null) {
            return false;
        }

        wantedPlayers.remove(target.getUUID());
        wantedExpireTimes.remove(target.getUUID());
        setDirty();
        syncWantedLevel(target);

        PoliceRankManager ranks = PoliceRankManager.get(officer.level());
        String message = String.format(
            "§a§l✓ ПРЕСТУПНИК АРЕСТОВАН!\n" +
            " §fОфицер: §b%s\n" +
            " §fПреступник: §c%s\n" +
            " §fНаграда: §a%d₽",
            officer.getName().getString(),
            target.getName().getString(),
            wanted.level.getBountyReward()
        );

        for (ServerPlayer player : officer.getServer().getPlayerList().getPlayers()) {
            if (ranks.getOfficer(player.getUUID()) != null) {
                player.sendSystemMessage(Component.literal(message));
            }
        }

        target.displayClientMessage(
            Component.literal("§c§l⚠ ВЫ АРЕСТОВАНЫ! ⚠"),
            true
        );

        return true;
    }

    public void syncWantedLevel(ServerPlayer player) {
        WantedPlayer wanted = wantedPlayers.get(player.getUUID());
        int level = wanted != null ? wanted.level.getLevel() : 0;
        PacketDistributor.sendToPlayer(player, new WantedSyncPacket(level));
    }

    // ====== СОБЫТИЯ ДЛЯ ЗВЁЗД ======

    @SubscribeEvent
    public static void onPlayerKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (!(event.getEntity() instanceof ServerPlayer victim)) return;
        if (killer.getUUID().equals(victim.getUUID())) return;

        RussianMoneyMod.LOGGER.info("Player {} killed player {}", killer.getName().getString(), victim.getName().getString());

        PoliceRankManager ranks = PoliceRankManager.get(killer.level());
        boolean killerIsPolice = ranks.getOfficer(killer.getUUID()) != null;
        boolean victimIsPolice = ranks.getOfficer(victim.getUUID()) != null;

        WantedSystem wanted = WantedSystem.get(killer.level());
        JailSystem jail = JailSystem.get(killer.level());

        WantedPlayer victimWanted = wanted.getWanted(victim.getUUID());
        boolean victimIsWanted = victimWanted != null;

        // ===== СЛУЧАЙ 1: Убийство полицейского =====
        if (victimIsPolice) {
            wanted.addWantedStars(killer.getUUID(), 3, "Убийство полицейского");

            String message = String.format(
                "§c§l⚡ УБИТ ПОЛИЦЕЙСКИЙ! ⚡\n" +
                " §fУбийца: §e%s\n" +
                " §fЖертва: §e%s\n" +
                " §c★ ★ ★ §f(добавлено 3 звезды)",
                killer.getName().getString(),
                victim.getName().getString()
            );

            for (ServerPlayer player : killer.getServer().getPlayerList().getPlayers()) {
                player.sendSystemMessage(Component.literal(message));
            }

            for (ServerPlayer player : killer.getServer().getPlayerList().getPlayers()) {
                if (ranks.getOfficer(player.getUUID()) != null) {
                    player.displayClientMessage(
                        Component.literal("§c§l⚠ УБИТ ОФИЦЕР! Убийца в розыске! ⚠"),
                        true
                    );
                }
            }
        }

        // ===== СЛУЧАЙ 2: Полицейский убил разыскиваемого преступника =====
        else if (victimIsWanted && killerIsPolice) {
            wanted.removeWanted(killer, victim);

            int jailMinutes = victimWanted.getJailMinutes() / 2;
            if (jailMinutes < 5) jailMinutes = 5;

            jail.jailPlayer(killer, victim, jailMinutes, "Нейтрализация при задержании");

            String policeMessage = String.format(
                "§a§l✓ ПРЕСТУПНИК НЕЙТРАЛИЗОВАН!\n" +
                " §fОфицер: §b%s\n" +
                " §fПреступник: §c%s\n" +
                " §fСрок: §e%d мин §7(50%% от розыска)",
                killer.getName().getString(),
                victim.getName().getString(),
                jailMinutes
            );

            for (ServerPlayer player : killer.getServer().getPlayerList().getPlayers()) {
                if (ranks.getOfficer(player.getUUID()) != null) {
                    player.sendSystemMessage(Component.literal(policeMessage));
                }
            }

            killer.sendSystemMessage(Component.literal(
                " §a✓ Преступник нейтрализован и отправлен в тюрьму на §e" + jailMinutes + " мин"
            ));

            victim.displayClientMessage(
                Component.literal("§c§l⚠ ВЫ НЕЙТРАЛИЗОВАНЫ И ОТПРАВЛЕНЫ В ТЮРЬМУ! ⚠"),
                true
            );
        }

        // ===== СЛУЧАЙ 3: Полицейский убил гражданского (не в розыске) =====
        else if (killerIsPolice && !victimIsWanted) {
            wanted.addWantedStars(killer.getUUID(), 2, "Превышение полномочий (убийство гражданского)");

            String message = String.format(
                "§c§l⚠ ПРЕВЫШЕНИЕ ПОЛНОМОЧИЙ! ⚠\n" +
                " §fОфицер: §c%s\n" +
                " §fУбит гражданский: §e%s\n" +
                " §c★ ★ §f(добавлено 2 звезды розыска)",
                killer.getName().getString(),
                victim.getName().getString()
            );

            for (ServerPlayer player : killer.getServer().getPlayerList().getPlayers()) {
                player.sendSystemMessage(Component.literal(message));
            }

            killer.sendSystemMessage(Component.literal(
                " §c§lВНИМАНИЕ! Вы убили гражданского и получили 2 звезды розыска!"
            ));
        }

        // ===== СЛУЧАЙ 4: Гражданский убил гражданского =====
        else if (!killerIsPolice && !victimIsPolice) {
            wanted.addWantedStars(killer.getUUID(), 1, "Убийство");

            killer.getServer().getPlayerList().getPlayers().forEach(player -> {
                if (player.equals(killer)) {
                    player.sendSystemMessage(Component.literal(
                        " §c⚠ Вы убили §e" + victim.getName().getString() + " §cи получили 1 звезду розыска!"
                    ));
                } else if (Math.random() < 0.3) {
                    player.sendSystemMessage(Component.literal(
                        " §7[Слух] §e" + killer.getName().getString() + " §7убил §e" + victim.getName().getString()
                    ));
                }
            });
        }
    }

    public void onPayDay() {
        List<UUID> toRemove = new ArrayList<>();

        for (Map.Entry<UUID, WantedPlayer> entry : wantedPlayers.entrySet()) {
            WantedPlayer wanted = entry.getValue();

            if (wanted.level.getLevel() == 1) {
                toRemove.add(entry.getKey());
            } else {
                wanted.level = WantedLevel.getByLevel(wanted.level.getLevel() - 1);
            }
        }

        for (UUID uuid : toRemove) {
            wantedPlayers.remove(uuid);
            wantedExpireTimes.remove(uuid);
        }

        if (!toRemove.isEmpty()) {
            setDirty();

            for (ServerPlayer player : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
                syncWantedLevel(player);

                if (wantedPlayers.containsKey(player.getUUID())) {
                    WantedPlayer wanted = wantedPlayers.get(player.getUUID());
                    player.sendSystemMessage(Component.literal(
                        " §c⚠ PayDay: ваш уровень розыска понижен до " + wanted.level.getDisplayName()
                    ));
                }
            }
        }
    }
    public boolean addWantedStars(UUID playerId, int starsToAdd, String reason) {
        if (starsToAdd <= 0 || starsToAdd > 6) return false;

        WantedPlayer existing = wantedPlayers.get(playerId);
        int currentLevel = existing != null ? existing.level.getLevel() : 0;
        int newLevel = Math.min(currentLevel + starsToAdd, 6);
        if (newLevel == currentLevel) return false; // уже максимум

        WantedLevel newWantedLevel = WantedLevel.getByLevel(newLevel);
        return addWantedInternal(playerId, newWantedLevel, reason);
    }

    private boolean addWantedInternal(UUID playerId, WantedLevel level, String reason) {
        ServerPlayer player = RussianMoneyMod.getServer() != null 
            ? RussianMoneyMod.getServer().getPlayerList().getPlayer(playerId) 
            : null;

        WantedPlayer existing = wantedPlayers.get(playerId);
        if (existing != null) {
            existing.level = level;
            existing.reason = reason;
            existing.wantedSince = System.currentTimeMillis();
        } else {
            String name = player != null ? player.getName().getString() : "Неизвестно";
            wantedPlayers.put(playerId, new WantedPlayer(playerId, name, level, reason, playerId));
        }
        setDirty();
        if (player != null) {
            syncWantedLevel(player);
        }
        return true;
    }

    // ====== ИНФОРМАЦИЯ ======

    public String getWantedList() {
        if (wantedPlayers.isEmpty()) {
            return "§7В розыске никого нет";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("§c§l╔══════════════════════════╗\n");
        sb.append("§c§l║        В РОЗЫСКЕ         ║\n");
        sb.append("§c§l╚══════════════════════════╝\n");

        for (WantedPlayer wanted : wantedPlayers.values()) {
            sb.append("§f┌────────────────────────────┐\n");
            sb.append("§f│ §7Игрок: §e").append(wanted.playerName).append("\n");
            sb.append("§f│ §7Уровень: ").append(wanted.level.getDisplayName()).append("\n");
            sb.append("§f│ §7Награда: §a").append(wanted.level.getBountyReward()).append("₽\n");
            sb.append("§f└────────────────────────────┘\n");
        }

        return sb.toString();
    }

    public WantedPlayer getWanted(UUID playerId) {
        return wantedPlayers.get(playerId);
    }

    public boolean isWanted(UUID playerId) {
        return wantedPlayers.containsKey(playerId);
    }

    // ====== СОХРАНЕНИЕ/ЗАГРУЗКА ======

    public void load(CompoundTag tag) {
        wantedPlayers.clear();
        wantedExpireTimes.clear();

        if (tag.contains("wanted")) {
            CompoundTag wantedTag = tag.getCompound("wanted");
            for (String key : wantedTag.getAllKeys()) {
                try {
                    CompoundTag wt = wantedTag.getCompound(key);
                    UUID uuid = UUID.fromString(key);
                    WantedPlayer wanted = new WantedPlayer(
                        uuid,
                        wt.getString("name"),
                        WantedLevel.getByLevel(wt.getInt("level")),
                        wt.getString("reason"),
                        UUID.fromString(wt.getString("addedBy"))
                    );
                    wanted.wantedSince = wt.getLong("since");
                    wantedPlayers.put(uuid, wanted);
                } catch (Exception e) {}
            }
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag wantedTag = new CompoundTag();
        for (Map.Entry<UUID, WantedPlayer> entry : wantedPlayers.entrySet()) {
            CompoundTag wt = new CompoundTag();
            WantedPlayer w = entry.getValue();
            wt.putString("name", w.playerName);
            wt.putInt("level", w.level.getLevel());
            wt.putString("reason", w.reason);
            wt.putString("addedBy", w.addedBy.toString());
            wt.putLong("since", w.wantedSince);
            wantedTag.put(entry.getKey().toString(), wt);
        }
        tag.put("wanted", wantedTag);
        return tag;
    }
}