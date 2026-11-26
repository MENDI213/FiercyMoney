package com.mendi.russianmoneymod.garage.util;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class VehicleStorageUtil {

    /** Проверка: это машина из Immersive Vehicles? */
    public static boolean isIVVehicle(Entity entity) {
        return entity.getClass().getName().contains("minecrafttransportsimulator");
    }

    /** Проверка: это предмет машины из Immersive Vehicles? */
    public static boolean isIVVehicleItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().getClass().getName().contains("minecrafttransportsimulator");
    }

    /** Найти предмет IV-машины в инвентаре игрока */
    @Nullable
    public static ItemStack findIVVehicleItem(net.minecraft.server.level.ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (isIVVehicleItem(stack)) return stack;
        }
        ItemStack main = player.getMainHandItem();
        if (isIVVehicleItem(main)) return main;
        ItemStack off = player.getOffhandItem();
        if (isIVVehicleItem(off)) return off;
        return null;
    }

    @Nullable
    public static CompoundTag saveEntityToNbt(Entity entity) {
        if (entity == null) return null;
        try {
            CompoundTag tag = new CompoundTag();
            entity.save(tag);
            if (!tag.contains("id")) {
                RussianMoneyMod.LOGGER.error("[Garage] NBT has no 'id' field");
                return null;
            }
            return tag;
        } catch (Exception e) {
            RussianMoneyMod.LOGGER.error("[Garage] Failed to save entity: {}", e.getMessage(), e);
            return null;
        }
    }

    @Nullable
    public static CompoundTag saveItemToNbt(ItemStack stack) {
        if (stack.isEmpty()) return null;
        try {
            CompoundTag tag = new CompoundTag();
            // В 1.21.1 нужен registry access
            stack.save(net.minecraft.core.RegistryAccess.EMPTY, tag);
            return tag;
        } catch (Exception e) {
            RussianMoneyMod.LOGGER.error("[Garage] Failed to save item: {}", e.getMessage(), e);
            return null;
        }
    }

    @Nullable
    public static Entity createEntityFromNbt(CompoundTag nbt, ServerLevel level, Vec3 pos, float yaw, float pitch) {
        if (nbt == null || nbt.isEmpty()) return null;
        try {
            String idStr = nbt.getString("id");
            if (idStr.isEmpty()) return null;
            ResourceLocation id = ResourceLocation.tryParse(idStr);
            if (id == null) return null;

            Optional<EntityType<?>> typeOpt = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
            if (typeOpt.isEmpty()) {
                RussianMoneyMod.LOGGER.error("[Garage] Entity type not registered: {}", id);
                return null;
            }

            CompoundTag clean = nbt.copy();
            clean.remove("Pos");
            clean.remove("Motion");
            clean.remove("Rotation");
            clean.remove("UUID");
            clean.remove("UUIDMost");
            clean.remove("UUIDLeast");
            clean.remove("Passengers");

            Optional<Entity> opt = typeOpt.get().create(clean, level);
            if (opt.isEmpty()) {
                RussianMoneyMod.LOGGER.error("[Garage] create() returned empty for {}", id);
                return null;
            }

            Entity entity = opt.get();
            entity.moveTo(pos.x, pos.y, pos.z, yaw, pitch);
            return entity;
        } catch (Exception e) {
            RussianMoneyMod.LOGGER.error("[Garage] Error creating entity: {}", e.getMessage(), e);
            return null;
        }
    }

    /** Удаление сущности. Для IV может не сработать через discard() — используем remove. */
    public static boolean forceRemoveEntity(Entity entity) {
        if (entity == null) return true;
        if (entity.level().isClientSide) return false;
        try {
            ServerLevel level = (ServerLevel) entity.level();
            entity.ejectPassengers();
            entity.remove(Entity.RemovalReason.DISCARDED);
            if (!entity.isRemoved()) {
                level.getChunkSource().removeEntity(entity);
            }
            RussianMoneyMod.LOGGER.info("[Garage] Removed entity {}", entity.getUUID());
            return true;
        } catch (Exception e) {
            RussianMoneyMod.LOGGER.error("[Garage] Error removing entity: {}", e.getMessage(), e);
            return false;
        }
    }
}