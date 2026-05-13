package com.mendi.russianmoneymod.tax;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;


import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class TaxInspectorManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_tax_inspectors";
    private final Set<UUID> inspectors = new HashSet<>();

    public static TaxInspectorManager get(Level level) {
        if (level.isClientSide) return new TaxInspectorManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                TaxInspectorManager::new,
                (tag, provider) -> {
                    TaxInspectorManager tm = new TaxInspectorManager();
                    tm.load(tag);
                    return tm;
                }
            ),
            DATA_NAME
        );
    }

    public TaxInspectorManager() {}

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (UUID uuid : inspectors) {
            list.add(StringTag.valueOf(uuid.toString()));
        }
        tag.put("inspectors", list);
        return tag;
    }
    public void load(CompoundTag tag) {
        ListTag list = tag.getList("inspectors", Tag.TAG_STRING);
        for (Tag t : list) {
            try { inspectors.add(UUID.fromString(t.getAsString())); }
            catch (Exception ignored) {}
        }
    }

    public boolean addInspector(UUID uuid) {
        boolean added = inspectors.add(uuid);
        if (added) setDirty();
        return added;
    }

    public boolean removeInspector(UUID uuid) {
        boolean removed = inspectors.remove(uuid);
        if (removed) setDirty();
        return removed;
    }

    public boolean isInspector(UUID uuid) {
        return inspectors.contains(uuid);
    }

    public Set<UUID> getInspectors() {
        return inspectors;
    }
}