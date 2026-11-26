// Файл: PoliceRank.java
package com.mendi.russianmoneymod.police.data;

import net.minecraft.network.chat.Component;

public enum PoliceRank {
    PRIVATE(1, "§7Рядовой", 0),
    LIEUTENANT(2, "§aЛейтенант", 1),
    MAJOR(3, "§bМайор", 2),
    COLONEL(4, "§5Полковник", 3),
    GENERAL(5, "§6§lГенерал", 4);
    
    private final int level;
    private final String displayName;
    private final int permissionLevel;
    
    PoliceRank(int level, String displayName, int permissionLevel) {
        this.level = level;
        this.displayName = displayName;
        this.permissionLevel = permissionLevel;
    }
    
    public int getLevel() { return level; }
    public String getDisplayName() { return displayName; }
    public int getPermissionLevel() { return permissionLevel; }
    
    public static PoliceRank getByLevel(int level) {
        for (PoliceRank rank : values()) {
            if (rank.level == level) return rank;
        }
        return PRIVATE;
    }
    
    public PoliceRank getNext() {
        int nextLevel = level + 1;
        for (PoliceRank rank : values()) {
            if (rank.level == nextLevel) return rank;
        }
        return this;
    }
    
    public boolean canPromote() {
        return this != GENERAL;
    }
    
    public Component getFormattedName() {
        return Component.literal(displayName);
    }
}