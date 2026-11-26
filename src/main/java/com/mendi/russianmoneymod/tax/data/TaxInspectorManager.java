package com.mendi.russianmoneymod.tax.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;

/**
 * Совместимость со старым API – перенаправляет в TaxManager.
 */
public class TaxInspectorManager extends SavedData {
    private final Level level;

    private TaxInspectorManager(Level level) {
        this.level = level;
    }

    public static TaxInspectorManager get(Level level) {
        return new TaxInspectorManager(level);
    }

    public boolean addInspector(UUID uuid) {
        return TaxManager.get(level).addInspector(uuid);
    }

    public boolean removeInspector(UUID uuid) {
        return TaxManager.get(level).removeInspector(uuid);
    }

    public boolean isInspector(UUID uuid) {
        return TaxManager.get(level).isInspector(uuid);
    }

    public Set<UUID> getInspectors() {
        return TaxManager.get(level).getInspectors();
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        return tag;
    }
}