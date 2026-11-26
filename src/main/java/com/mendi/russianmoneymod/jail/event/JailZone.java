package com.mendi.russianmoneymod.jail.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import net.minecraft.core.HolderLookup;

public class JailZone extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_jailzone";
    
    private BlockPos zonePos;
    private AABB zone;
    
    public static JailZone get(Level level) {
        if (level.isClientSide) return new JailZone();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                JailZone::new,
                (tag, provider) -> {
                    JailZone jz = new JailZone();
                    if (tag.contains("zonePos")) {
                        jz.zonePos = BlockPos.of(tag.getLong("zonePos"));
                        jz.updateZone();
                    }
                    return jz;
                }
            ),
            DATA_NAME
        );
    }
    
    public JailZone() {}
    
    public JailZone(CompoundTag tag) {
        if (tag.contains("zonePos")) {
            zonePos = BlockPos.of(tag.getLong("zonePos"));
            updateZone();
        }
    }
    
    public void setZone(BlockPos pos) {
        this.zonePos = pos;
        updateZone();
        setDirty();
    }
    
    private void updateZone() {
        if (zonePos != null) {
            zone = new AABB(
                zonePos.getX() - 5, zonePos.getY() - 5, zonePos.getZ() - 5,
                zonePos.getX() + 5, zonePos.getY() + 5, zonePos.getZ() + 5
            );
        }
    }
    
    public boolean isInZone(double x, double y, double z) {
        return zone != null && zone.contains(x, y, z);
    }
    
    public BlockPos getZonePos() { return zonePos; }
    
    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        if (zonePos != null) {
            tag.putLong("zonePos", zonePos.asLong());
        }
        return tag;
    }
}