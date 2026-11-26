package com.mendi.russianmoneymod.police.handcuff;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class HandcuffEventHandler {

    @SubscribeEvent
    public static void onPlayerJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!HandcuffManager.isCuffed(player)) return;

        player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0, 1));
        player.displayClientMessage(
            Component.literal("§c✖ Вы в наручниках! Не можете прыгать!"),
            true
        );
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!HandcuffManager.isCuffed(player)) return;

        player.displayClientMessage(
            Component.literal("§c✖ Вы в наручниках! Не можете использовать предметы!"),
            true
        );
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!HandcuffManager.isCuffed(player)) return;

        player.displayClientMessage(
            Component.literal("§c✖ Вы в наручниках! Не можете использовать блоки!"),
            true
        );
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!HandcuffManager.isCuffed(player)) return;

        player.displayClientMessage(
            Component.literal("§c✖ Вы в наручниках! Не можете взаимодействовать!"),
            true
        );
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!HandcuffManager.isCuffed(player)) return;

        player.displayClientMessage(
            Component.literal("§c✖ Вы в наручниках! Не можете атаковать!"),
            true
        );
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!HandcuffManager.isCuffed(player)) return;

        player.stopUsingItem();
        event.setCanceled(true);
        player.displayClientMessage(
            Component.literal("§c✖ Вы в наручниках! Нельзя использовать предметы!"),
            true
        );
    }

    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!HandcuffManager.isCuffed(player)) return;

        player.stopUsingItem();
        player.setOnGround(true);
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.fallDistance = 0.0F;

        // ===== ФИКСАЦИЯ ПОЗИЦИИ =====
        var posData = player.getPersistentData();
        boolean following = posData.getBoolean("rm_following_officer") || posData.getBoolean("rm_tied_following_bandit");
        if (!following && posData.contains("rm_restraint_lock_x") && posData.contains("rm_restraint_lock_y") && posData.contains("rm_restraint_lock_z")) {
            double x = posData.getDouble("rm_restraint_lock_x");
            double y = posData.getDouble("rm_restraint_lock_y");
            double z = posData.getDouble("rm_restraint_lock_z");
            double dx = player.getX() - x;
            double dy = player.getY() - y;
            double dz = player.getZ() - z;
            if ((dx * dx + dy * dy + dz * dz) > 0.0001D) {
                posData.putBoolean("rm_restraint_moved", true);
                player.teleportTo(x, y, z);
            }
        }
    }
}