package com.mendi.russianmoneymod.jobs.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.jobs.data.TaxiManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class TaxiJob {

    @SubscribeEvent
    public static void onNpcInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager)) return;
        if (!villager.getTags().contains("russianmoney_taxi")) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        TaxiManager tm = TaxiManager.get(player.level());

        if (tm.hasActiveTrip(player.getUUID())) {
            endTaxiWork(player, tm);
        } else {
            startTaxiWork(player, tm);
        }
    }

    private static void startTaxiWork(ServerPlayer player, TaxiManager tm) {
        if (tm.getRouteNames().isEmpty()) {
            player.sendSystemMessage(Component.literal("§c✖ Нет доступных маршрутов!"));
            return;
        }
        String routeName = tm.getFirstRoute();
        if (routeName == null || tm.getPointCount(routeName) < 2) {
            player.sendSystemMessage(Component.literal("§c✖ Маршрут должен содержать минимум 2 точки!"));
            return;
        }
        if (!tm.startTrip(player.getUUID())) {
            player.sendSystemMessage(Component.literal("§c✖ Не удалось начать заказ"));
            return;
        }

        TaxiManager.ActiveTaxiTrip trip = tm.getActiveTrip(player.getUUID());
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§a§l╔═══════════════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§a§l║        ЗАКАЗ ПРИНЯТ!               ║"));
        player.sendSystemMessage(Component.literal("§a§l╚═══════════════════════════════════╝"));
        player.sendSystemMessage(Component.literal(" §fМаршрут: §e" + trip.routeName));
        player.sendSystemMessage(Component.literal(" §fТочек: §e" + trip.totalPoints));
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal(" §7Езжайте к первой точке!"));
        player.sendSystemMessage(Component.literal(" §e/taxiend §7- завершить заказ"));
        player.sendSystemMessage(Component.literal(" §e/taxicancel §7- отменить заказ"));
        player.sendSystemMessage(Component.literal(""));

        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private static void endTaxiWork(ServerPlayer player, TaxiManager tm) {
        int earned = tm.getEarnedMoney(player.getUUID());
        int points = tm.getCompletedPoints(player.getUUID());

        if (earned > 0) {
            EconomyUtils.depositToBank(player, earned);
        }

        tm.cancelTrip(player.getUUID());

        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§a§l╔═══════════════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§a§l║        ЗАКАЗ ЗАВЕРШЁН!             ║"));
        player.sendSystemMessage(Component.literal("§a§l╚═══════════════════════════════════╝"));
        player.sendSystemMessage(Component.literal(" §fТочек пройдено: §e" + points));
        player.sendSystemMessage(Component.literal(" §fЗаработано: §a" + earned + "₽"));
        if (earned > 0) {
            player.sendSystemMessage(Component.literal(" §7Деньги зачислены на банковский счёт."));
        }
        player.sendSystemMessage(Component.literal(""));

        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide) return;

        TaxiManager tm = TaxiManager.get(player.level());
        TaxiManager.ActiveTaxiTrip trip = tm.getActiveTrip(player.getUUID());
        
        // ==== ЕСЛИ У ИГРОКА НЕТ АКТИВНОГО ЗАКАЗА — НЕ ПОКАЗЫВАЕМ ТОЧКИ ====
        if (trip == null) {
            return;
        }

        if (trip.currentPointIndex >= trip.totalPoints) {
            player.sendSystemMessage(Component.literal("§a🎉 Маршрут пройден! Завершите заказ у NPC или через §e/taxiend"));
            return;
        }

        TaxiManager.TaxiPoint point = tm.getPoint(trip.routeName, trip.currentPointIndex);
        if (point == null) {
            tm.cancelTrip(player.getUUID());
            player.sendSystemMessage(Component.literal("§c✖ Ошибка маршрута! Заказ отменён."));
            return;
        }

        // ==== ПОКАЗЫВАЕМ ТОЧКИ ТОЛЬКО ИГРОКУ С АКТИВНЫМ ЗАКАЗОМ ====
        spawnPointParticlesForPlayer((ServerLevel) player.level(), point.pos, trip.currentPointIndex + 1, trip.totalPoints, point.name, player);

        double distance = player.distanceToSqr(point.pos.getX() + 0.5, point.pos.getY() + 0.5, point.pos.getZ() + 0.5);
        if (distance <= 5 * 5) {
            trip.pointsCompleted++;
            int reward = ServerConfig.COMMON.taxi.rewardPerPoint.get();
            tm.addEarnedMoney(player.getUUID(), reward);

            player.displayClientMessage(
                    Component.literal("§a✓ Точка " + (trip.currentPointIndex + 1) + " пройдена! +" + reward + "₽"),
                    true
            );
            player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);

            trip.currentPointIndex++;
            tm.setDirty();

            if (trip.currentPointIndex >= trip.totalPoints) {
                player.sendSystemMessage(Component.literal("§a🎉 Маршрут пройден! Завершите заказ у NPC или через §e/taxiend"));
            } else {
                player.displayClientMessage(
                        Component.literal("§e🚗 Едем к следующей точке... (" + (trip.currentPointIndex + 1) + "/" + trip.totalPoints + ")"),
                        true
                );
            }
        } else {
            int dist = (int) Math.sqrt(distance);
            player.displayClientMessage(
                    Component.literal("§f🚕 До точки " + (trip.currentPointIndex + 1) + " (" + point.name + "): §e" + dist + " м"),
                    true
            );
        }
    }

    private static void spawnPointParticlesForPlayer(ServerLevel level, BlockPos pos, int index, int total, String name, ServerPlayer player) {
        // Луч маяка
        for (int y = 0; y < 40; y += 4) {
            level.sendParticles(player, ParticleTypes.END_ROD, false,
                    pos.getX() + 0.5,
                    pos.getY() + y,
                    pos.getZ() + 0.5,
                    3, 0.1, 0.1, 0.1, 0);
        }

        // Столбы по краям
        for (int y = 0; y < 25; y += 2) {
            for (int x = -3; x <= 3; x += 2) {
                for (int z = -3; z <= 3; z += 2) {
                    if (Math.abs(x) == 3 || Math.abs(z) == 3) {
                        level.sendParticles(player, ParticleTypes.END_ROD, false,
                                pos.getX() + 0.5 + x,
                                pos.getY() + y,
                                pos.getZ() + 0.5 + z,
                                1, 0, 0, 0, 0);
                    }
                }
            }
        }

        // Огненная вершина
        for (int i = 0; i < 5; i++) {
            level.sendParticles(player, ParticleTypes.FLAME, false,
                    pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 1.5,
                    pos.getY() + 38 + level.random.nextDouble() * 3,
                    pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 1.5,
                    2, 0, 0.1, 0, 0.05);
        }

        // Кольцо на земле
        for (int i = 0; i < 36; i++) {
            double angle = i * (2 * Math.PI / 36);
            double radius = 3;
            level.sendParticles(player, ParticleTypes.GLOW, false,
                    pos.getX() + 0.5 + Math.cos(angle) * radius,
                    pos.getY() + 0.1,
                    pos.getZ() + 0.5 + Math.sin(angle) * radius,
                    1, 0, 0.05, 0, 0);
        }

        // Искры
        for (int i = 0; i < 20; i++) {
            double angle = level.random.nextDouble() * 2 * Math.PI;
            double radius = 2 + level.random.nextDouble() * 3;
            level.sendParticles(player, ParticleTypes.FIREWORK, false,
                    pos.getX() + 0.5 + Math.cos(angle) * radius,
                    pos.getY() + 2 + level.random.nextDouble() * 20,
                    pos.getZ() + 0.5 + Math.sin(angle) * radius,
                    1, 0, 0.1, 0, 0.05);
        }

        // Номер точки
        player.displayClientMessage(
                Component.literal("§6§l✦ Точка " + index + "/" + total + " §e" + name),
                true
        );
    }
}