package com.mendi.russianmoneymod.tax.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

public class TaxPeriodManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_tax_period";
    private long periodStartTime = 0;
    private int periodAmount = 0;
    private String periodReason = "";
    private boolean periodActive = false;

    public static TaxPeriodManager get(Level level) {
        if (level.isClientSide) return new TaxPeriodManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new Factory<>(
                TaxPeriodManager::new,
                (tag, provider) -> {
                    TaxPeriodManager tm = new TaxPeriodManager();
                    tm.load(tag);
                    return tm;
                }
            ),
            DATA_NAME
        );
    }

    public void setPeriod(long startTime, int amount, String reason) {
        this.periodStartTime = startTime;
        this.periodAmount = amount;
        this.periodReason = reason;
        this.periodActive = true;
        setDirty();
    }

    public void endPeriod() {
        this.periodActive = false;
        setDirty();
    }

    public long getPeriodStartTime() { return periodStartTime; }
    public int getPeriodAmount() { return periodAmount; }
    public String getPeriodReason() { return periodReason; }
    public boolean isPeriodActive() { return periodActive; }

    public void load(CompoundTag tag) {
        periodStartTime = tag.getLong("startTime");
        periodAmount = tag.getInt("amount");
        periodReason = tag.getString("reason");
        periodActive = tag.getBoolean("active");
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putLong("startTime", periodStartTime);
        tag.putInt("amount", periodAmount);
        tag.putString("reason", periodReason);
        tag.putBoolean("active", periodActive);
        return tag;
    }
}