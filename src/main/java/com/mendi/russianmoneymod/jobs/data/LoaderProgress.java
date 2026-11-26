package com.mendi.russianmoneymod.jobs.data;

import net.minecraft.nbt.CompoundTag;

public class LoaderProgress {
    public int currentLevel = 1;
    public int boxesDelivered = 0; // в текущем уровне

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("level", currentLevel);
        tag.putInt("boxes", boxesDelivered);
        return tag;
    }

    public static LoaderProgress load(CompoundTag tag) {
        LoaderProgress p = new LoaderProgress();
        p.currentLevel = tag.getInt("level");
        p.boxesDelivered = tag.getInt("boxes");
        return p;
    }
}