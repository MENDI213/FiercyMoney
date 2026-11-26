package com.mendi.russianmoneymod.passport;

import net.minecraft.nbt.CompoundTag;

import java.text.SimpleDateFormat;
import java.util.Date;

public class Violation {
    private final long timestamp;
    private final String type;
    private final String description;
    private final int starsAdded;

    public Violation(String type, String description, int starsAdded) {
        this.timestamp = System.currentTimeMillis();
        this.type = type;
        this.description = description;
        this.starsAdded = starsAdded;
    }

    public Violation(long timestamp, String type, String description, int starsAdded) {
        this.timestamp = timestamp;
        this.type = type;
        this.description = description;
        this.starsAdded = starsAdded;
    }

    public long getTimestamp() { return timestamp; }
    public String getType() { return type; }
    public String getDescription() { return description; }
    public int getStarsAdded() { return starsAdded; }

    public String getFormatted() {
        String date = new SimpleDateFormat("dd.MM.yy HH:mm").format(new Date(timestamp));
        String stars = starsAdded > 0 ? " (+" + starsAdded + "★)" : "";
        return date + " - " + type + stars;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("timestamp", timestamp);
        tag.putString("type", type);
        tag.putString("description", description);
        tag.putInt("starsAdded", starsAdded);
        return tag;
    }

    public static Violation load(CompoundTag tag) {
        return new Violation(
            tag.getLong("timestamp"),
            tag.getString("type"),
            tag.getString("description"),
            tag.getInt("starsAdded")
        );
    }
}