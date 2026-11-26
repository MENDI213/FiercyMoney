package com.mendi.russianmoneymod.garage.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class VehicleSafetyUtil {

    public static boolean isSafeSpawn(ServerLevel level, Vec3 pos, int radius) {
        BlockPos center = BlockPos.containing(pos);
        if (!level.isLoaded(center)) return false;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = 0; dy <= 3; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (level.getBlockState(center.offset(dx, dy, dz)).isSolid()) return false;
                }
            }
        }

        AABB box = new AABB(
            pos.x - radius, pos.y - 1, pos.z - radius,
            pos.x + radius, pos.y + 3, pos.z + radius);
        return level.getEntitiesOfClass(Entity.class, box).size() <= 5;
    }
}