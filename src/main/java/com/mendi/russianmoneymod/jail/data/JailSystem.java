package com.mendi.russianmoneymod.jail.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
//import com.mendi.russianmoneymod.config.JailConfig;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.passport.PassportManager;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class JailSystem extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_jail";
    
    private final Map<String, JailCell> cells = new HashMap<>();
    private final Map<UUID, Prisoner> prisoners = new HashMap<>();
    private AABB transferZone = null;
    private BlockPos transferZonePos = null;
    private BlockPos releasePoint = null;
    private static final int MAX_DISTANCE_FROM_CELL = 7;
    private BlockPos escapePoint = null;

    public static JailSystem get(Level level) {
        if (level.isClientSide) return new JailSystem();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                JailSystem::new,
                (tag, provider) -> {
                    JailSystem js = new JailSystem();
                    js.load(tag);
                    return js;
                }
            ),
            DATA_NAME
        );
    }

    public JailSystem() {}

    public JailSystem(CompoundTag tag) {
        load(tag);
    }

    public JailCell getCell(String id) {
        return cells.get(id);
    }

    public Prisoner getPrisoner(UUID playerId) {
        return prisoners.get(playerId);
    }
    public Map<UUID, Prisoner> getPrisoners() {
        return prisoners;
    }

    // ====== ВНУТРЕННИЕ КЛАССЫ ======

    public static class JailCell {
        public final String id;
        public final String name;
        public final BlockPos pos;
        public UUID occupant = null;
        public boolean isOccupied = false;
        
        public JailCell(String id, String name, BlockPos pos) {
            this.id = id;
            this.name = name;
            this.pos = pos;
        }
        
        public String getFormattedInfo() {
            StringBuilder sb = new StringBuilder();
            sb.append("§f┌────────────────────────────┐\n");
            sb.append("§f│ §7Камера: §e").append(name).append("\n");
            sb.append("§f│ §7ID: §7").append(id).append("\n");
            sb.append("§f│ §7Статус: ").append(isOccupied ? "§cЗанята" : "§aСвободна").append("\n");
            sb.append("§f│ §7Координаты: §7X=").append(pos.getX()).append(" Y=").append(pos.getY()).append(" Z=").append(pos.getZ()).append("\n");
            if (occupant != null) {
                String playerName = getPlayerName(occupant);
                sb.append("§f│ §7Заключенный: §e").append(playerName).append("\n");
            }
            sb.append("§f└────────────────────────────┘\n");
            return sb.toString();
        }
    }

    public static class Prisoner {
        public final UUID playerId;
        public String playerName;
        public String cellId;
        public long releaseTime;
        public String jailedBy;
        public String reason;
        public long jailedAt;
        public GameType previousGameMode = GameType.SURVIVAL;
        
        public Prisoner(UUID playerId, String playerName, String cellId, long minutes, String jailedBy, String reason, GameType previousMode) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.cellId = cellId;
            this.releaseTime = System.currentTimeMillis() + (minutes * 60 * 1000);
            this.jailedBy = jailedBy;
            this.reason = reason;
            this.jailedAt = System.currentTimeMillis();
            this.previousGameMode = previousMode;
        }
        
        public long getRemainingMinutes() {
            long remaining = (releaseTime - System.currentTimeMillis()) / (60 * 1000);
            return Math.max(0, remaining);
        }
        
        public long getRemainingSeconds() {
            long remaining = (releaseTime - System.currentTimeMillis()) / 1000;
            return Math.max(0, remaining);
        }
        
        public String getFormattedTime() {
            long remaining = getRemainingSeconds();
            long hours = remaining / 3600;
            long minutes = (remaining % 3600) / 60;
            long seconds = remaining % 60;
            
            if (hours > 0) {
                return String.format("§e%dч %dм %dс", hours, minutes, seconds);
            } else if (minutes > 0) {
                return String.format("§e%dм %dс", minutes, seconds);
            } else {
                return String.format("§e%dс", seconds);
            }
        }
        
        public String getFormattedInfo() {
            StringBuilder sb = new StringBuilder();
            sb.append("§f┌────────────────────────────┐\n");
            sb.append("§f│ §7Заключенный: §e").append(playerName).append("\n");
            sb.append("§f│ §7Камера: §e").append(cellId).append("\n");
            sb.append("§f│ §7Осталось: ").append(getFormattedTime()).append("\n");
            sb.append("§f│ §7Причина: §7").append(reason != null ? reason : "Не указана").append("\n");
            sb.append("§f│ §7Посадил: §7").append(jailedBy).append("\n");
            sb.append("§f└────────────────────────────┘\n");
            return sb.toString();
        }
    }

    // ====== УПРАВЛЕНИЕ КАМЕРАМИ ======

    public boolean createCell(String id, String name, BlockPos pos) {
        if (cells.containsKey(id)) {
            return false;
        }
        if (cells.size() >= ServerConfig.COMMON.jail.maxCells.get()) {
            return false;
        }
        
        cells.put(id, new JailCell(id, name, pos));
        setDirty();
        RussianMoneyMod.LOGGER.info("Создана тюремная камера: {} ({})", name, id);
        return true;
    }

    public boolean deleteCell(String id) {
        JailCell cell = cells.remove(id);
        if (cell == null) return false;
        
        if (cell.occupant != null) {
            releasePrisoner(cell.occupant, true);
        }
        
        setDirty();
        RussianMoneyMod.LOGGER.info("Удалена тюремная камера: {}", id);
        return true;
    }

    public List<JailCell> getAvailableCells() {
        return cells.values().stream()
                .filter(c -> !c.isOccupied)
                .toList();
    }

    public JailCell getBestCell() {
        return cells.values().stream()
                .filter(c -> !c.isOccupied)
                .findFirst()
                .orElse(null);
    }

    public String getCellsList() {
        if (cells.isEmpty()) {
            return "§7Тюремные камеры не созданы";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("§6§l╔══════════════════════════╗\n");
        sb.append("§6§l║     ТЮРЕМНЫЕ КАМЕРЫ      ║\n");
        sb.append("§6§l╚══════════════════════════╝\n");
        
        int available = 0;
        for (JailCell cell : cells.values()) {
            if (!cell.isOccupied) available++;
            sb.append(cell.getFormattedInfo());
        }
        
        sb.append("§f┌────────────────────────────┐\n");
        sb.append("§f│ §7Всего: §e").append(cells.size()).append(" §7| Свободно: §a").append(available).append(" §7| Занято: §c").append(cells.size() - available).append("\n");
        sb.append("§f└────────────────────────────┘\n");
        
        return sb.toString();
    }

    // ====== УПРАВЛЕНИЕ ЗАКЛЮЧЕННЫМИ ======

    public boolean jailPlayer(ServerPlayer admin, ServerPlayer target, int minutes, String reason) {
        if (admin.getUUID().equals(target.getUUID())) {
            admin.sendSystemMessage(Component.literal(" §c✖ Нельзя посадить самого себя!"));
            return false;
        }
        
        if (prisoners.containsKey(target.getUUID())) {
            admin.sendSystemMessage(Component.literal(" §c✖ Игрок уже находится в тюрьме!"));
            return false;
        }

        // ===== ВАЖНО: Снимаем наручники при посадке в тюрьму =====
        if (HandcuffManager.isCuffed(target)) {
            HandcuffManager.releaseSuspect(target);
            RussianMoneyMod.LOGGER.info("Наручники сняты с {} при посадке в тюрьму", target.getName().getString());
        }
        
        JailCell cell = getBestCell();
        if (cell == null) {
            admin.sendSystemMessage(Component.literal(" §c✖ Нет свободных камер!"));
            return false;
        }
        
        GameType previousMode = target.gameMode.getGameModeForPlayer();
        
        Prisoner prisoner = new Prisoner(
            target.getUUID(),
            target.getName().getString(),
            cell.id,
            minutes,
            admin.getName().getString(),
            reason,
            previousMode
        );
        
        prisoners.put(target.getUUID(), prisoner);
        cell.occupant = target.getUUID();
        cell.isOccupied = true;
        
        // Сохраняем в persistent data
        target.getPersistentData().putBoolean("rm_in_jail", true);
        target.getPersistentData().putLong("jail_time", prisoner.getRemainingSeconds());
        target.getPersistentData().putString("jail_reason", reason != null ? reason : "");
        target.getPersistentData().putLong("jail_cell_pos", cell.pos.asLong());
        
        // Делаем игрока неуязвимым
        target.setInvulnerable(true);
        
        // Меняем режим на приключенческий
        //target.setGameMode(GameType.ADVENTURE);
        
        // Телепортируем в камеру
        target.teleportTo(
            cell.pos.getX() + 0.5,
            cell.pos.getY() + 1,
            cell.pos.getZ() + 0.5
        );
        
        // Эффекты
        playJailEffects(target, cell.pos);
        
        setDirty();
        
        // Сообщения
        sendJailMessages(admin, target, cell, minutes, reason);
        
        RussianMoneyMod.LOGGER.info("Игрок {} посажен в тюрьму администратором {} на {} мин", 
            target.getName().getString(), admin.getName().getString(), minutes);
        PassportManager.get(admin.level()).recordJail(target, minutes, reason);
        
        return true;
    }

    private void playJailEffects(ServerPlayer target, BlockPos cellPos) {
        target.level().playSound(null, target.blockPosition(),
            SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 1.0F, 1.0F);
        
        for (int i = 0; i < 10; i++) {
            target.level().addParticle(
                net.minecraft.core.particles.ParticleTypes.SMOKE,
                target.getX(), target.getY() + 1, target.getZ(),
                (Math.random() - 0.5) * 0.5,
                0.2,
                (Math.random() - 0.5) * 0.5
            );
        }
    }

    private void sendJailMessages(ServerPlayer admin, ServerPlayer target, JailCell cell, int minutes, String reason) {
        admin.sendSystemMessage(Component.literal(""));
        admin.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
        admin.sendSystemMessage(Component.literal("§a§l║     ИГРОК ПОСАЖЕН        ║"));
        admin.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
        admin.sendSystemMessage(Component.literal(" §fИгрок: §e" + target.getName().getString()));
        admin.sendSystemMessage(Component.literal(" §fКамера: §e" + cell.name));
        admin.sendSystemMessage(Component.literal(" §fСрок: §e" + minutes + " мин"));
        admin.sendSystemMessage(Component.literal(" §fПричина: §7" + (reason != null ? reason : "Не указана")));
        admin.sendSystemMessage(Component.literal(""));
        
        target.sendSystemMessage(Component.literal(""));
        target.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
        target.sendSystemMessage(Component.literal("§c§l║     ВЫ ПОСАЖЕНЫ В ТЮРЬМУ  ║"));
        target.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
        target.sendSystemMessage(Component.literal(" §fСрок: §e" + minutes + " минут"));
        target.sendSystemMessage(Component.literal(" §fПричина: §7" + (reason != null ? reason : "Не указана")));
        target.sendSystemMessage(Component.literal(""));
        
        if (ServerConfig.COMMON.jail.notifyOnJail.get()) {
            for (ServerPlayer player : admin.getServer().getPlayerList().getPlayers()) {
                if (!player.equals(admin) && !player.equals(target)) {
                    player.sendSystemMessage(Component.literal(
                        " §7Игрок §e" + target.getName().getString() + " §7посажен в тюрьму на §e" + minutes + " §7мин"
                    ));
                }
            }
        }
    }

    public boolean releasePrisoner(UUID playerId, boolean byAdmin) {
        Prisoner prisoner = prisoners.remove(playerId);
        if (prisoner == null) return false;
        
        JailCell cell = cells.get(prisoner.cellId);
        if (cell != null) {
            cell.occupant = null;
            cell.isOccupied = false;
        }
        
        ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(playerId);
        if (player != null) {
            // Удаляем данные с клиента
            player.getPersistentData().remove("rm_in_jail");
            player.getPersistentData().remove("jail_time");
            player.getPersistentData().remove("jail_reason");
            player.getPersistentData().remove("jail_cell_pos");
            
            // Снимаем неуязвимость
            player.setInvulnerable(false);
            
            // Возвращаем предыдущий режим игры
            player.setGameMode(prisoner.previousGameMode);
            
            // Телепортируем на точку выхода
            teleportToReleasePoint(player);
            
            // Эффекты освобождения
            playReleaseEffects(player);
            
            // Сообщение игроку
            sendReleaseMessage(player, byAdmin);
        }
        
        setDirty();
        logRelease(prisoner, byAdmin);
        PassportManager.get(player.level()).recordRelease(player, byAdmin);
        
        return true;
    }

    private void teleportToReleasePoint(ServerPlayer player) {
        if (releasePoint != null) {
            player.teleportTo(
                releasePoint.getX() + 0.5,
                releasePoint.getY() + 1,
                releasePoint.getZ() + 0.5
            );
        } else if (transferZonePos != null) {
            player.teleportTo(
                transferZonePos.getX() + 0.5,
                transferZonePos.getY() + 1,
                transferZonePos.getZ() + 0.5
            );
        }
    }

    private void playReleaseEffects(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(),
            SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
        
        for (int i = 0; i < 15; i++) {
            player.level().addParticle(
                net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                player.getX() + (Math.random() - 0.5) * 2,
                player.getY() + 1,
                player.getZ() + (Math.random() - 0.5) * 2,
                0, 0.1, 0
            );
        }
    }

    private void sendReleaseMessage(ServerPlayer player, boolean byAdmin) {
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§a§l║     ВЫ ОСВОБОЖДЕНЫ!       ║"));
        player.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
        
        if (byAdmin) {
            player.sendSystemMessage(Component.literal(" §fАдминистратор досрочно освободил вас"));
        } else {
            player.sendSystemMessage(Component.literal(" §fСрок наказания истек"));
        }
        player.sendSystemMessage(Component.literal(""));
    }

    private void logRelease(Prisoner prisoner, boolean byAdmin) {
        if (byAdmin) {
            RussianMoneyMod.LOGGER.info("Игрок {} досрочно освобожден администратором", prisoner.playerName);
            
            if (ServerConfig.COMMON.jail.notifyOnRelease.get()) {
                for (ServerPlayer onlinePlayer : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
                    if (!onlinePlayer.getUUID().equals(prisoner.playerId)) {
                        onlinePlayer.sendSystemMessage(Component.literal(
                            " §7Игрок §e" + prisoner.playerName + " §7досрочно освобожден из тюрьмы"
                        ));
                    }
                }
            }
        } else {
            RussianMoneyMod.LOGGER.info("Игрок {} освобожден по окончанию срока", prisoner.playerName);
            
            if (ServerConfig.COMMON.jail.notifyOnRelease.get()) {
                for (ServerPlayer onlinePlayer : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
                    if (!onlinePlayer.getUUID().equals(prisoner.playerId)) {
                        onlinePlayer.sendSystemMessage(Component.literal(
                            " §7Игрок §e" + prisoner.playerName + " §7освободился по окончанию срока"
                        ));
                    }
                }
            }
        }
    }

    // ====== ЗОНА ПЕРЕДАЧИ ======

    public void setTransferZone(BlockPos pos) {
        this.transferZonePos = pos;
        this.transferZone = new AABB(
            pos.getX() - 10, pos.getY() - 5, pos.getZ() - 10,
            pos.getX() + 10, pos.getY() + 5, pos.getZ() + 10
        );
        setDirty();
    }

    public boolean isInTransferZone(ServerPlayer player) {
        if (transferZone == null) return false;
        return transferZone.contains(player.getX(), player.getY(), player.getZ());
    }

    // ====== ТОЧКА ВЫХОДА ======

    public void setReleasePoint(BlockPos pos) {
        this.releasePoint = pos;
        setDirty();
        RussianMoneyMod.LOGGER.info("Установлена точка выхода из тюрьмы: {}", pos);
    }

    public void transferPrisoner(ServerPlayer officer, ServerPlayer target) {
        if (!prisoners.containsKey(target.getUUID())) {
            officer.sendSystemMessage(Component.literal(" §c✖ Этот игрок не в тюрьме!"));
            return;
        }
        
        if (!isInTransferZone(officer) || !isInTransferZone(target)) {
            officer.sendSystemMessage(Component.literal(" §c✖ Оба игрока должны находиться в зоне передачи!"));
            return;
        }
        
        Prisoner prisoner = prisoners.get(target.getUUID());
        JailCell cell = cells.get(prisoner.cellId);
        
        if (cell == null) {
            officer.sendSystemMessage(Component.literal(" §c✖ Камера не найдена!"));
            return;
        }
        
        // Телепортируем в камеру
        target.teleportTo(
            cell.pos.getX() + 0.5,
            cell.pos.getY() + 1,
            cell.pos.getZ() + 0.5
        );
        
        officer.sendSystemMessage(Component.literal(" §a✓ Заключенный передан в камеру " + cell.name));
        target.sendSystemMessage(Component.literal(" §7Офицер передал вас в камеру"));
        
        RussianMoneyMod.LOGGER.info("Офицер {} передал заключенного {} в камеру {}", 
            officer.getName().getString(), target.getName().getString(), cell.name);
    }

    // ====== ТАЙМЕР И ПРОВЕРКИ ======

    public void checkPrisoners() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        
        List<UUID> toRelease = new ArrayList<>();
        
        for (Map.Entry<UUID, Prisoner> entry : prisoners.entrySet()) {
            if (now >= entry.getValue().releaseTime) {
                toRelease.add(entry.getKey());
            }
        }
        
        for (UUID uuid : toRelease) {
            releasePrisoner(uuid, false);
            changed = true;
        }
        
        // Обновляем время в persistent data для всех игроков в тюрьме
        for (Map.Entry<UUID, Prisoner> entry : prisoners.entrySet()) {
            ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player != null) {
                player.getPersistentData().putLong("jail_time", entry.getValue().getRemainingSeconds());
            }
        }
        
        if (changed) {
            setDirty();
        }
    }

    public void checkPrisonerPosition(ServerPlayer player) {
        if (!prisoners.containsKey(player.getUUID())) return;
        
        Prisoner prisoner = prisoners.get(player.getUUID());
        JailCell cell = cells.get(prisoner.cellId);
        
        if (cell == null) return;
        
        double distance = Math.sqrt(
            Math.pow(player.getX() - (cell.pos.getX() + 0.5), 2) +
            Math.pow(player.getY() - (cell.pos.getY() + 1), 2) +
            Math.pow(player.getZ() - (cell.pos.getZ() + 0.5), 2)
        );
        
        if (distance > MAX_DISTANCE_FROM_CELL) {
            // Телепортируем обратно в камеру
            player.teleportTo(
                cell.pos.getX() + 0.5,
                cell.pos.getY() + 1,
                cell.pos.getZ() + 0.5
            );
            
            // Эффект и предупреждение
            player.level().playSound(null, player.blockPosition(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            
            player.sendSystemMessage(Component.literal(" §c⚠ Вы не можете покинуть камеру!"));
            
            for (int i = 0; i < 8; i++) {
                player.level().addParticle(
                    net.minecraft.core.particles.ParticleTypes.PORTAL,
                    player.getX(), player.getY() + 1, player.getZ(),
                    (Math.random() - 0.5) * 0.5,
                    0.2,
                    (Math.random() - 0.5) * 0.5
                );
            }
        }
    }

    // ====== ПОЛУЧЕНИЕ ИНФОРМАЦИИ ======

    public String getPrisonerInfo(UUID playerId) {
        Prisoner p = prisoners.get(playerId);
        if (p == null) return null;
        return p.getFormattedInfo();
    }

    public String getPrisonersList() {
        if (prisoners.isEmpty()) {
            return "§7В тюрьме никого нет";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("§6§l╔══════════════════════════╗\n");
        sb.append("§6§l║     ЗАКЛЮЧЕННЫЕ          ║\n");
        sb.append("§6§l╚══════════════════════════╝\n");
        
        for (Prisoner p : prisoners.values()) {
            sb.append(p.getFormattedInfo());
        }
        
        return sb.toString();
    }

    public boolean isInJail(UUID playerId) {
        return prisoners.containsKey(playerId);
    }

    // ====== СОХРАНЕНИЕ/ЗАГРУЗКА ======

    public void load(CompoundTag tag) {
        cells.clear();
        prisoners.clear();
        
        // Загружаем камеры
        if (tag.contains("cells")) {
            CompoundTag cellsTag = tag.getCompound("cells");
            for (String key : cellsTag.getAllKeys()) {
                try {
                    CompoundTag ct = cellsTag.getCompound(key);
                    String id = ct.getString("id");
                    String name = ct.getString("name");
                    BlockPos pos = BlockPos.of(ct.getLong("pos"));
                    
                    JailCell cell = new JailCell(id, name, pos);
                    if (ct.contains("occupant")) {
                        try {
                            cell.occupant = UUID.fromString(ct.getString("occupant"));
                            cell.isOccupied = true;
                        } catch (Exception e) {}
                    }
                    
                    cells.put(id, cell);
                } catch (Exception e) {
                    RussianMoneyMod.LOGGER.error("Ошибка загрузки камеры: {}", e.getMessage());
                }
            }
        }
        
        // Загружаем заключенных
        if (tag.contains("prisoners")) {
            CompoundTag prisonersTag = tag.getCompound("prisoners");
            for (String key : prisonersTag.getAllKeys()) {
                try {
                    UUID playerId = UUID.fromString(key);
                    CompoundTag pt = prisonersTag.getCompound(key);
                    String playerName = pt.getString("playerName");
                    String cellId = pt.getString("cellId");
                    long releaseTime = pt.getLong("releaseTime");
                    String jailedBy = pt.getString("jailedBy");
                    String reason = pt.getString("reason");
                    long jailedAt = pt.getLong("jailedAt");
                    int previousGameMode = pt.getInt("previousGameMode");
                    
                    GameType gameType = GameType.byId(previousGameMode);
                    Prisoner p = new Prisoner(playerId, playerName, cellId, 0, jailedBy, reason, gameType);
                    p.releaseTime = releaseTime;
                    p.jailedAt = jailedAt;
                    
                    prisoners.put(playerId, p);
                    
                    // Обновляем occupant в камере
                    JailCell cell = cells.get(cellId);
                    if (cell != null) {
                        cell.occupant = playerId;
                        cell.isOccupied = true;
                    }
                } catch (Exception e) {
                    RussianMoneyMod.LOGGER.error("Ошибка загрузки заключенного: {}", e.getMessage());
                }
            }
        }
        
        // Загружаем зону передачи
        if (tag.contains("transferZone")) {
            try {
                CompoundTag zt = tag.getCompound("transferZone");
                transferZonePos = BlockPos.of(zt.getLong("pos"));
                transferZone = new AABB(
                    transferZonePos.getX() - 10, 
                    transferZonePos.getY() - 5, 
                    transferZonePos.getZ() - 10,
                    transferZonePos.getX() + 10, 
                    transferZonePos.getY() + 5, 
                    transferZonePos.getZ() + 10
                );
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка загрузки зоны передачи: {}", e.getMessage());
            }
        }
        
        // Загружаем точку выхода
        if (tag.contains("releasePoint")) {
            try {
                releasePoint = BlockPos.of(tag.getLong("releasePoint"));
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка загрузки точки выхода: {}", e.getMessage());
            }
        }

        //загрузка точки побега из тюрачки
        if (tag.contains("escapePoint")) {
            try {
                escapePoint = BlockPos.of(tag.getLong("escapePoint"));
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка загрузки точки побега: {}", e.getMessage());
            }
        }
        
        RussianMoneyMod.LOGGER.info("Загружено камер: {}, заключенных: {}", cells.size(), prisoners.size());
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        // Сохраняем камеры
        CompoundTag cellsTag = new CompoundTag();
        for (JailCell cell : cells.values()) {
            try {
                CompoundTag ct = new CompoundTag();
                ct.putString("id", cell.id);
                ct.putString("name", cell.name);
                ct.putLong("pos", cell.pos.asLong());
                if (cell.occupant != null) {
                    ct.putString("occupant", cell.occupant.toString());
                }
                cellsTag.put(cell.id, ct);
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка сохранения камеры {}: {}", cell.id, e.getMessage());
            }
        }
        tag.put("cells", cellsTag);
        
        // Сохраняем заключенных
        CompoundTag prisonersTag = new CompoundTag();
        for (Map.Entry<UUID, Prisoner> entry : prisoners.entrySet()) {
            try {
                CompoundTag pt = new CompoundTag();
                Prisoner p = entry.getValue();
                pt.putString("playerName", p.playerName);
                pt.putString("cellId", p.cellId);
                pt.putLong("releaseTime", p.releaseTime);
                pt.putString("jailedBy", p.jailedBy);
                pt.putString("reason", p.reason != null ? p.reason : "");
                pt.putLong("jailedAt", p.jailedAt);
                pt.putInt("previousGameMode", p.previousGameMode.getId());
                prisonersTag.put(entry.getKey().toString(), pt);
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка сохранения заключенного {}: {}", entry.getKey(), e.getMessage());
            }
        }
        tag.put("prisoners", prisonersTag);
        
        // Сохраняем зону передачи
        if (transferZonePos != null) {
            try {
                CompoundTag zt = new CompoundTag();
                zt.putLong("pos", transferZonePos.asLong());
                tag.put("transferZone", zt);
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка сохранения зоны передачи: {}", e.getMessage());
            }
        }
        
        // Сохраняем точку выхода
        if (releasePoint != null) {
            try {
                tag.putLong("releasePoint", releasePoint.asLong());
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка сохранения точки выхода: {}", e.getMessage());
            }
        }

        //сохраение точки побега из тюрачки
        if (escapePoint != null) {
            try {
                tag.putLong("escapePoint", escapePoint.asLong());
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка сохранения точки побега: {}", e.getMessage());
            }
        }
        
        RussianMoneyMod.LOGGER.info("Сохранено камер: {}, заключенных: {}", cells.size(), prisoners.size());
        
        return tag;
    }

    // Вспомогательный метод для получения имени игрока
    private static String getPlayerName(UUID uuid) {
        if (RussianMoneyMod.getServer() == null) return "Неизвестно";
        ServerPlayer player = RussianMoneyMod.getServer().getPlayerList().getPlayer(uuid);
        return player != null ? player.getName().getString() : "Неизвестно";
    }
    public void setEscapePoint(BlockPos pos) {
        this.escapePoint = pos;
        setDirty();
        RussianMoneyMod.LOGGER.info("Установлена точка побега из тюрьмы: {}", pos);
    }
    public BlockPos getEscapePoint() {
        return escapePoint;
    }
}   