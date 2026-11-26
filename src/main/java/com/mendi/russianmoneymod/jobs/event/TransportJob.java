package com.mendi.russianmoneymod.jobs.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.jobs.data.DeliveryPoint;
import com.mendi.russianmoneymod.jobs.data.TransportManager;
import com.mendi.russianmoneymod.jobs.data.TransportOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class TransportJob {

    private static final int APPROACH_TIME = 60;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide) return;

        TransportManager tm = TransportManager.get(player.level());
        TransportOrder order = tm.getActiveOrder(player.getUUID());
        if (order == null) return;

        boolean requireVehicle = ServerConfig.COMMON.transport.requireVehicle.get();
        boolean isRiding = player.isPassenger();
        boolean isInVehicle = false;

        if (player.getVehicle() != null) {
            String vehicleClass = player.getVehicle().getClass().getName();
            if (vehicleClass.contains("immersive") || vehicleClass.contains("vehicle") || vehicleClass.contains("Vehicle")) {
                isInVehicle = true;
            }
        }

        boolean isOnVehicle = isRiding || isInVehicle;
        boolean isInLoadZone = tm.isInLoadZone(player.getX(), player.getY(), player.getZ());
        boolean isInDeliveryZone = tm.isInDeliveryZone(order.deliveryPointName, player.getX(), player.getY(), player.getZ());

        // ==== ПОКАЗЫВАЕМ ЗОНЫ ТОЛЬКО ИГРОКУ С АКТИВНЫМ ЗАКАЗОМ ====
        if (tm.getLoadZone() != null && !order.loadStarted) {
            spawnZonePillarsForPlayer((ServerLevel) player.level(), tm.getLoadZone(), player);
        }

        DeliveryPoint dp = tm.getDeliveryPoint(order.deliveryPointName);
        if (dp != null) {
            spawnZonePillarsForPlayer((ServerLevel) player.level(), dp.pos, player);
        }

        long now = System.currentTimeMillis();
        long elapsed = (now - order.stageStartTime) / 1000;
        int loadTime = ServerConfig.COMMON.transport.loadTimeSeconds.get();
        int unloadTime = ServerConfig.COMMON.transport.unloadTimeSeconds.get();
        int escapeTime = ServerConfig.COMMON.transport.vehicleEscapeTimeSeconds.get();

        switch (order.stage) {
            case WAITING_FOR_LOAD: {
                int remaining = APPROACH_TIME - (int) elapsed;
                if (remaining <= 0) {
                    player.sendSystemMessage(Component.literal("§c✖ Время на подход к зоне загрузки истекло! Заказ отменён."));
                    tm.cancelOrder(player.getUUID());
                    return;
                }

                if (isInLoadZone) {
                    if (requireVehicle && !isOnVehicle) {
                        player.displayClientMessage(Component.literal("§c✖ Сядьте на транспортное средство!"), true);
                        break;
                    }
                    tm.updateOrderStage(player.getUUID(), TransportOrder.Stage.LOADING);
                    order.loadStarted = true;
                    order.wasOnVehicle = isOnVehicle;
                    player.sendSystemMessage(Component.literal("§a✓ Вы в зоне загрузки! Начинается загрузка..."));
                    if (requireVehicle) {
                        player.sendSystemMessage(Component.literal("§c⚠ НЕ ДВИГАЙТЕСЬ и НЕ СЛЕЗАЙТЕ, иначе заказ будет отменён!"));
                    } else {
                        player.sendSystemMessage(Component.literal("§c⚠ НЕ ДВИГАЙТЕСЬ, иначе заказ будет отменён!"));
                    }
                } else {
                    player.displayClientMessage(Component.literal("§e⏳ Подойдите к зоне загрузки! Осталось: " + remaining + " сек"), true);
                }
                break;
            }

            case LOADING: {
                if (!isInLoadZone) {
                    player.displayClientMessage(Component.literal("§c✖ Вы покинули зону загрузки! Заказ отменён."), true);
                    tm.cancelOrder(player.getUUID());
                    return;
                }

                if (requireVehicle && !isOnVehicle) {
                    player.displayClientMessage(Component.literal("§c✖ Вы должны быть на транспортном средстве!"), true);
                    tm.cancelOrder(player.getUUID());
                    return;
                }

                if (isPlayerMoving(player)) {
                    order.wasMoving = true;
                }

                if (order.wasMoving) {
                    player.displayClientMessage(Component.literal("§c✖ Вы двигались во время загрузки! Заказ отменён."), true);
                    tm.cancelOrder(player.getUUID());
                    player.sendSystemMessage(Component.literal("§c✖ Заказ отменён из-за движения!"));
                    return;
                }

                int remaining = loadTime - (int) elapsed;
                if (remaining <= 0) {
                    tm.updateOrderStage(player.getUUID(), TransportOrder.Stage.DRIVING);
                    order.wasOnVehicle = isOnVehicle;
                    player.sendSystemMessage(Component.literal("§a✓ Груз загружен! Везите в точку доставки."));
                    if (requireVehicle) {
                        player.sendSystemMessage(Component.literal("§c⚠ Если вылезете из транспорта, у вас будет " + escapeTime + " сек, чтобы вернуться!"));
                    }
                    player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                } else {
                    if (requireVehicle) {
                        player.displayClientMessage(Component.literal("§e⏳ Загрузка: " + remaining + " сек §c| НЕ ДВИГАЙТЕСЬ и НЕ СЛЕЗАЙТЕ!"), true);
                    } else {
                        player.displayClientMessage(Component.literal("§e⏳ Загрузка: " + remaining + " сек §c| НЕ ДВИГАЙТЕСЬ!"), true);
                    }
                }
                break;
            }

            case DRIVING: {
                if (requireVehicle && order.wasOnVehicle && !isOnVehicle) {
                    tm.updateOrderStage(player.getUUID(), TransportOrder.Stage.VEHICLE_ESCAPE);
                    player.sendSystemMessage(Component.literal("§c⚠ ВЫ ВЫЛЕЗЛИ ИЗ ТРАНСПОРТА!"));
                    player.sendSystemMessage(Component.literal("§c⏳ У вас есть " + escapeTime + " сек, чтобы вернуться, иначе заказ будет отменён!"));
                    break;
                }

                order.wasOnVehicle = isOnVehicle;

                if (isInDeliveryZone) {
                    if (requireVehicle && !isOnVehicle) {
                        player.displayClientMessage(Component.literal("§c✖ Сядьте на транспортное средство для разгрузки!"), true);
                        break;
                    }
                    tm.updateOrderStage(player.getUUID(), TransportOrder.Stage.WAITING_FOR_UNLOAD);
                    player.sendSystemMessage(Component.literal("§eВы прибыли! Начинается разгрузка..."));
                    if (requireVehicle) {
                        player.sendSystemMessage(Component.literal("§c⚠ НЕ ДВИГАЙТЕСЬ и НЕ СЛЕЗАЙТЕ, иначе заказ будет отменён!"));
                    } else {
                        player.sendSystemMessage(Component.literal("§c⚠ НЕ ДВИГАЙТЕСЬ, иначе заказ будет отменён!"));
                    }
                }
                break;
            }

            case VEHICLE_ESCAPE: {
                int remaining = escapeTime - (int) elapsed;

                if (remaining <= 0) {
                    player.sendSystemMessage(Component.literal("§c✖ Время на возвращение в транспорт истекло! Заказ отменён."));
                    tm.cancelOrder(player.getUUID());
                    return;
                }

                if (isOnVehicle) {
                    order.wasOnVehicle = true;
                    tm.updateOrderStage(player.getUUID(), TransportOrder.Stage.DRIVING);
                    player.sendSystemMessage(Component.literal("§a✓ Вы вернулись в транспорт! Продолжайте путь."));
                    break;
                }

                player.displayClientMessage(Component.literal("§c⚠ ВЕРНИТЕСЬ В ТРАНСПОРТ! Осталось: " + remaining + " сек"), true);
                break;
            }

            case WAITING_FOR_UNLOAD: {
                if (!isInDeliveryZone) {
                    player.displayClientMessage(Component.literal("§c✖ Вы покинули зону разгрузки! Заказ отменён."), true);
                    tm.cancelOrder(player.getUUID());
                    return;
                }
                tm.updateOrderStage(player.getUUID(), TransportOrder.Stage.UNLOADING);
                break;
            }

            case UNLOADING: {
                if (!isInDeliveryZone) {
                    player.displayClientMessage(Component.literal("§c✖ Вы покинули зону разгрузки! Заказ отменён."), true);
                    tm.cancelOrder(player.getUUID());
                    return;
                }

                if (requireVehicle && !isOnVehicle) {
                    player.displayClientMessage(Component.literal("§c✖ Вы должны быть на транспортном средстве!"), true);
                    tm.cancelOrder(player.getUUID());
                    return;
                }

                if (isPlayerMoving(player)) {
                    order.wasMoving = true;
                }

                if (order.wasMoving) {
                    player.displayClientMessage(Component.literal("§c✖ Вы двигались во время разгрузки! Заказ отменён."), true);
                    tm.cancelOrder(player.getUUID());
                    player.sendSystemMessage(Component.literal("§c✖ Заказ отменён из-за движения!"));
                    return;
                }

                int remaining = unloadTime - (int) elapsed;
                if (remaining <= 0) {
                    DeliveryPoint point = tm.getDeliveryPoint(order.deliveryPointName);
                    int reward = point != null ? point.reward : ServerConfig.COMMON.transport.baseReward.get();

                    EconomyUtils.depositToBank(player, reward);
                    player.sendSystemMessage(Component.literal(""));
                    player.sendSystemMessage(Component.literal("§a§l╔══════════════════════════════╗"));
                    player.sendSystemMessage(Component.literal("§a§l║        ЗАКАЗ ВЫПОЛНЕН!       ║"));
                    player.sendSystemMessage(Component.literal("§a§l╚══════════════════════════════╝"));
                    player.sendSystemMessage(Component.literal(" §fТочка: §e" + order.deliveryPointName));
                    player.sendSystemMessage(Component.literal(" §fНаграда: §a+" + reward + "₽"));
                    player.sendSystemMessage(Component.literal(" §7Деньги зачислены на банковский счёт."));
                    player.sendSystemMessage(Component.literal(""));
                    player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                    tm.completeOrder(player.getUUID());
                } else {
                    if (requireVehicle) {
                        player.displayClientMessage(Component.literal("§e⏳ Разгрузка: " + remaining + " сек §c| НЕ ДВИГАЙТЕСЬ и НЕ СЛЕЗАЙТЕ!"), true);
                    } else {
                        player.displayClientMessage(Component.literal("§e⏳ Разгрузка: " + remaining + " сек §c| НЕ ДВИГАЙТЕСЬ!"), true);
                    }
                }
                break;
            }
        }
    }

    private static void spawnZonePillarsForPlayer(ServerLevel level, BlockPos center, ServerPlayer player) {
        if (center == null) return;
        int height = 25;
        
        // Луч маяка
        for (int y = 0; y < 35; y += 4) {
            level.sendParticles(player, ParticleTypes.END_ROD, false,
                    center.getX() + 0.5,
                    center.getY() + y,
                    center.getZ() + 0.5,
                    2, 0.1, 0.1, 0.1, 0);
        }

        // Столбы по углам
        for (int y = 0; y < height; y += 2) {
            for (int x = -4; x <= 4; x += 2) {
                for (int z = -4; z <= 4; z += 2) {
                    if (Math.abs(x) == 4 || Math.abs(z) == 4) {
                        level.sendParticles(player, ParticleTypes.END_ROD, false,
                            center.getX() + 0.5 + x,
                            center.getY() + y,
                            center.getZ() + 0.5 + z,
                            1, 0, 0, 0, 0);
                    }
                }
            }
        }

        // Искры
        for (int i = 0; i < 10; i++) {
            level.sendParticles(player, ParticleTypes.FIREWORK, false,
                center.getX() + 0.5,
                center.getY() + 12 + level.random.nextDouble() * 6,
                center.getZ() + 0.5,
                1, 0.5, 0.5, 0.5, 0.1);
        }

        // Кольцо на земле
        for (int i = 0; i < 36; i++) {
            double angle = i * (2 * Math.PI / 36);
            double radius = 4;
            level.sendParticles(player, ParticleTypes.GLOW, false,
                    center.getX() + 0.5 + Math.cos(angle) * radius,
                    center.getY() + 0.1,
                    center.getZ() + 0.5 + Math.sin(angle) * radius,
                    1, 0, 0.05, 0, 0);
        }
    }

    private static boolean isPlayerMoving(ServerPlayer player) {
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        return (dx * dx + dz * dz) > 0.001;
    }
}