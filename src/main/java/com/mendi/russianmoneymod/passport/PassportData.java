package com.mendi.russianmoneymod.passport;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PassportData {
    private final UUID playerId;
    private String playerName;
    private long issuedAt;           // Дата выдачи
    private long totalPlayTime;      // Игровое время (в секундах)
    private int timesJailed;         // Количество посадок
    private long totalJailTime;      // Общее время в тюрьме (в секундах)
    private int totalFines;          // Общая сумма штрафов
    private List<Violation> violations; // Нарушения (последние 10)
    private int wantedLevel;         // Текущий уровень розыска
    private boolean isInJail;        // В тюрьме сейчас?
    private long lastPlayTime;       // Время последнего выхода (для подсчёта времени)

    public PassportData(UUID playerId, String playerName) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.issuedAt = System.currentTimeMillis();
        this.totalPlayTime = 0;
        this.timesJailed = 0;
        this.totalJailTime = 0;
        this.totalFines = 0;
        this.violations = new ArrayList<>();
        this.wantedLevel = 0;
        this.isInJail = false;
        this.lastPlayTime = System.currentTimeMillis();
    }

    public PassportData(CompoundTag tag) {
        this.playerId = tag.getUUID("playerId");
        this.playerName = tag.getString("playerName");
        this.issuedAt = tag.getLong("issuedAt");
        this.totalPlayTime = tag.getLong("totalPlayTime");
        this.timesJailed = tag.getInt("timesJailed");
        this.totalJailTime = tag.getLong("totalJailTime");
        this.totalFines = tag.getInt("totalFines");
        this.wantedLevel = tag.getInt("wantedLevel");
        this.isInJail = tag.getBoolean("isInJail");
        this.lastPlayTime = tag.getLong("lastPlayTime");

        this.violations = new ArrayList<>();
        ListTag list = tag.getList("violations", Tag.TAG_COMPOUND);
        for (Tag t : list) {
            violations.add(Violation.load((CompoundTag) t));
        }
        // Ограничиваем до 10 последних нарушений
        while (violations.size() > 10) {
            violations.remove(0);
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("playerId", playerId);
        tag.putString("playerName", playerName);
        tag.putLong("issuedAt", issuedAt);
        tag.putLong("totalPlayTime", totalPlayTime);
        tag.putInt("timesJailed", timesJailed);
        tag.putLong("totalJailTime", totalJailTime);
        tag.putInt("totalFines", totalFines);
        tag.putInt("wantedLevel", wantedLevel);
        tag.putBoolean("isInJail", isInJail);
        tag.putLong("lastPlayTime", lastPlayTime);

        ListTag list = new ListTag();
        for (Violation v : violations) {
            list.add(v.save());
        }
        tag.put("violations", list);
        return tag;
    }

    // ===== ГЕТТЕРЫ =====
    public UUID getPlayerId() { return playerId; }
    public String getPlayerName() { return playerName; }
    public long getIssuedAt() { return issuedAt; }
    public long getTotalPlayTime() { return totalPlayTime; }
    public int getTimesJailed() { return timesJailed; }
    public long getTotalJailTime() { return totalJailTime; }
    public int getTotalFines() { return totalFines; }
    public List<Violation> getViolations() { return violations; }
    public int getWantedLevel() { return wantedLevel; }
    public boolean isInJail() { return isInJail; }

    // ===== СЕТТЕРЫ =====
    public void setPlayerName(String name) { this.playerName = name; }
    public void addPlayTime(long seconds) { this.totalPlayTime += seconds; }
    public void addJailTime(long seconds) { this.totalJailTime += seconds; }
    public void incrementJailed() { this.timesJailed++; }
    public void addFine(int amount) { this.totalFines += amount; }
    public void setWantedLevel(int level) { this.wantedLevel = level; }
    public void setInJail(boolean inJail) { this.isInJail = inJail; }
    public void setLastPlayTime(long time) { this.lastPlayTime = time; }
    public long getLastPlayTime() { return lastPlayTime; }
    public void setIssuedAt(long issuedAt) { this.issuedAt = issuedAt; }
    public void setTotalPlayTime(long totalPlayTime) { this.totalPlayTime = totalPlayTime; }
    public void setTimesJailed(int timesJailed) { this.timesJailed = timesJailed; }
    public void setTotalJailTime(long totalJailTime) { this.totalJailTime = totalJailTime; }
    public void setTotalFines(int totalFines) { this.totalFines = totalFines; }
    
    // ===== РАБОТА С НАРУШЕНИЯМИ =====
    public void addViolation(Violation violation) {
        violations.add(violation);
        while (violations.size() > 10) {
            violations.remove(0);
        }
    }

    // ===== СТАТУС =====
    public String getStatus() {
        if (isInJail) return "§cЗаключённый";
        if (wantedLevel > 0) return "§cВ розыске";
        if (hasViolationType("Неуплата налогов")) return "§6Под следствием (ФНС)";
        return "§aГражданин";
    }

    private boolean hasViolationType(String type) {
        for (Violation v : violations) {
            if (v.getType().equals(type) && v.getTimestamp() > System.currentTimeMillis() - 86400000L) {
                return true;
            }
        }
        return false;
    }

    // ===== ФОРМАТИРОВАННЫЙ ВЫВОД =====
    public String getFormattedInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("§6§l╔═══════════════════════════════════════════════════════╗\n");
        sb.append("§6§l║  ПАСПОРТ ГРАЖДАНИНА                                    ║\n");
        sb.append("§6§l╠═══════════════════════════════════════════════════════╣\n");
        sb.append("§f║  §7ФИО:        §e").append(playerName).append("\n");
        sb.append("§f║  §7Дата выдачи: §e").append(new java.text.SimpleDateFormat("dd.MM.yyyy").format(issuedAt)).append("\n");
        
        long hours = totalPlayTime / 3600;
        long minutes = (totalPlayTime % 3600) / 60;
        sb.append("§f║  §7Игровое время: §e").append(hours).append("ч ").append(minutes).append("м\n");
        
        sb.append("§f║  §7Статус:     ").append(getStatus()).append("\n");
        sb.append("§f║  §7Розыск:     ").append(wantedLevel > 0 ? "§c" + wantedLevel + "★" : "§aНет").append("\n");
        sb.append("§f║\n");
        sb.append("§f║  §7═══ КРИМИНАЛЬНАЯ ИСТОРИЯ ═══\n");
        sb.append("§f║  §7Посадок в тюрьму: §e").append(timesJailed).append("\n");
        
        long jailHours = totalJailTime / 3600;
        long jailMinutes = (totalJailTime % 3600) / 60;
        sb.append("§f║  §7Время в тюрьме: §e").append(jailHours).append("ч ").append(jailMinutes).append("м\n");
        sb.append("§f║  §7Штрафов:     §e").append(totalFines).append("₽\n");

        if (!violations.isEmpty()) {
            sb.append("§f║\n");
            sb.append("§f║  §7═══ ПОСЛЕДНИЕ НАРУШЕНИЯ ═══\n");
            int count = 0;
            for (Violation v : violations) {
                if (count >= 5) break;
                sb.append("§f║  §7▸ ").append(v.getFormatted()).append("\n");
                count++;
            }
        }

        sb.append("§6§l╚═══════════════════════════════════════════════════════╝");
        return sb.toString();
    }
}