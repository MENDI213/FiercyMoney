package com.mendi.russianmoneymod.advent;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.BitSet;
import java.util.UUID;

public class AdventCalendarPlayerData {
    public final UUID playerId;
    private BitSet openedDays; // биты 0..29, true = открыт
    private long lastOpenTime; // timestamp последнего открытия
    private int totalOpened;   // сколько всего открыто

    public AdventCalendarPlayerData(UUID playerId) {
        this.playerId = playerId;
        this.openedDays = new BitSet(30);
        this.lastOpenTime = 0;
        this.totalOpened = 0;
    }

    public boolean isOpened(int day) { // day 0..29
        return openedDays.get(day);
    }

    public void setOpened(int day) {
        openedDays.set(day);
        totalOpened++;
        lastOpenTime = System.currentTimeMillis();
    }

    public long getLastOpenTime() {
        return lastOpenTime;
    }

    public int getTotalOpened() {
        return totalOpened;
    }

    public boolean canOpenNext() {
        // можно открыть следующий день только если все предыдущие открыты
        for (int i = 0; i < totalOpened; i++) {
            if (!openedDays.get(i)) return false;
        }
        return totalOpened < 30;
    }

    public int getNextDayIndex() {
        return totalOpened; // 0-29
    }

    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("lastOpenTime", lastOpenTime);
        tag.putInt("totalOpened", totalOpened);
        byte[] bits = openedDays.toByteArray();
        tag.putByteArray("openedDays", bits);
        return tag;
    }

    public static AdventCalendarPlayerData deserialize(UUID playerId, CompoundTag tag) {
        AdventCalendarPlayerData data = new AdventCalendarPlayerData(playerId);
        data.lastOpenTime = tag.getLong("lastOpenTime");
        data.totalOpened = tag.getInt("totalOpened");
        byte[] bits = tag.getByteArray("openedDays");
        data.openedDays = BitSet.valueOf(bits);
        return data;
    }
}