package com.mendi.russianmoneymod.bandit;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class BanditEventHandler {

    // ===== ЛКМ ПО БЛОКУ (ОСВОБОЖДЕНИЕ) =====
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        
        if (BanditManager.isTied(player)) {
            BanditManager.processUntieClick(player);
            event.setCanceled(true);
        }
    }

    // ===== ЛКМ ПО ВОЗДУХУ (ДЛЯ ОСВОБОЖДЕНИЯ) =====
    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        
        if (BanditManager.isTied(player)) {
            BanditManager.processUntieClick(player);
        }
    }

    // ===== ПКМ ПО БЛОКУ (ЗАПРЕТ) =====
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!BanditManager.isTied(player)) return;

        player.displayClientMessage(
            Component.literal("§c✖ Вы связаны! Не можете использовать блоки!"),
            true
        );
        event.setCanceled(true);
    }

    // ===== ПКМ ПО ПРЕДМЕТУ (ЗАПРЕТ) =====
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!BanditManager.isTied(player)) return;

        /*player.displayClientMessage(
            //Component.literal("§c✖ Вы связаны! Не можете использовать предметы! Для освобождения используйте ЛКМ."),
            true
        );*/
        event.setCanceled(true);
    }

    // ===== ВЗАИМОДЕЙСТВИЕ С СУЩНОСТЯМИ =====
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!BanditManager.isTied(player)) return;

        player.displayClientMessage(
            Component.literal("§c✖ Вы связаны! Не можете взаимодействовать!."),
            true
        );
        event.setCanceled(true);
    }

    // ===== ПРЫЖКИ =====
    @SubscribeEvent
    public static void onPlayerJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!BanditManager.isTied(player)) return;

        player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0, 1));
        player.displayClientMessage(
            Component.literal("§c✖ Вы связаны! Не можете прыгать!"),
            true
        );
    }

    // ===== ИСПОЛЬЗОВАНИЕ ПРЕДМЕТОВ =====
    @SubscribeEvent
    public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!BanditManager.isTied(player)) return;

        player.stopUsingItem();
        event.setCanceled(true);
        player.displayClientMessage(
            Component.literal("§c✖ Вы связаны! Нельзя использовать предметы!"),
            true
        );
    }

    // ===== ТИК =====
    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!BanditManager.isTied(player)) return;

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

        // ===== СБРОС ПРОГРЕССА ПРИ ДВИЖЕНИИ =====
        if (player.getDeltaMovement().horizontalDistanceSqr() > 0.001) {
            var data = player.getPersistentData();
            if (!data.getBoolean("rm_following_officer") && !data.getBoolean("rm_tied_following_bandit")) {
                BanditManager manager = BanditManager.get(player.level());
                BanditManager.UntieSession session = manager.activeUntie.get(player.getUUID());
                if (session != null && session.progress > 0) {
                    session.progress = Math.max(0, session.progress - 2);
                    player.displayClientMessage(
                        Component.literal("§c✖ Движение сбрасывает прогресс! (" + session.progress + "%)"),
                        true
                    );
                }
            }
        }
    }
}