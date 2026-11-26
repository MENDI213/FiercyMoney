package com.mendi.russianmoneymod.wanted.data;

import net.minecraft.network.chat.Component;
import java.util.concurrent.TimeUnit;

public enum WantedLevel {
    NONE(0, "§aНет розыска", 0, 0),
    ONE(1, "§e★", 20, 10000),
    TWO(2, "§e★★", 40, 20000),
    THREE(3, "§6★★★", 60, 30000),
    FOUR(4, "§6★★★★", 90, 40000),
    FIVE(5, "§c★★★★★", 120, 50000),
    SIX(6, "§c★★★★★★", 150, 60000);
    
    private final int level;
    private final String displayName;
    private final int jailMinutes; // сколько минут сидеть при аресте
    private final int bountyReward; // награда полицейскому за поимку
    
    WantedLevel(int level, String displayName, int jailMinutes, int bountyReward) {
        this.level = level;
        this.displayName = displayName;
        this.jailMinutes = jailMinutes;
        this.bountyReward = bountyReward;
    }
    
    public int getLevel() { return level; }
    public String getDisplayName() { return displayName; }
    public int getJailMinutes() { return jailMinutes; }
    public int getBountyReward() { return bountyReward; }
    
    public static WantedLevel getByLevel(int level) {
        for (WantedLevel wl : values()) {
            if (wl.level == level) return wl;
        }
        return NONE;
    }
    
    public Component getFormattedName() {
        return Component.literal(displayName);
    }
}