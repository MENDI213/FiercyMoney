package com.mendi.russianmoneymod.jobs.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.jobs.data.FarmManager;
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

import java.util.Random;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class FarmJob {

    @SubscribeEvent
    public static void onNpcInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager)) return;
        if (!villager.getTags().contains("russianmoney_farm")) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        FarmManager fm = FarmManager.get(player.level());

        if (fm.getActiveTask(player.getUUID()) != null) {
            endFarmWork(player, fm);
        } else {
            startFarmWork(player, fm);
        }
    }

    private static void startFarmWork(ServerPlayer player, FarmManager fm) {
        if (fm.getCropSpots().isEmpty() || fm.getMillSpots().isEmpty()) {
            player.sendSystemMessage(Component.literal("§c✖ Ферма ещё не настроена администратором!"));
            return;
        }

        if (fm.startTask(player.getUUID())) {
            player.sendSystemMessage(Component.literal(""));
            player.sendSystemMessage(Component.literal("§a§l╔═══════════════════════════════════╗"));
            player.sendSystemMessage(Component.literal("§a§l║        РАБОТА НА ФЕРМЕ           ║"));
            player.sendSystemMessage(Component.literal("§a§l╚═══════════════════════════════════╝"));
            player.sendSystemMessage(Component.literal(" §fСобирайте урожай и несите на мельницу!"));
            player.sendSystemMessage(Component.literal(" §7Следуйте к точке сбора урожая."));
            player.sendSystemMessage(Component.literal(" §7Для завершения работы вернитесь к бригадиру."));
            player.sendSystemMessage(Component.literal(""));
            player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1.0F, 1.0F);
        } else {
            player.sendSystemMessage(Component.literal("§c✖ Не удалось начать работу"));
        }
    }

    private static void endFarmWork(ServerPlayer player, FarmManager fm) {
        int earned = fm.getAndClearEarnedMoney(player.getUUID());

        if (earned > 0) {
            EconomyUtils.depositToBank(player, earned);
        }

        fm.cancelTask(player.getUUID());

        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§a§l╔═══════════════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§a§l║        РАБОТА ЗАВЕРШЕНА!          ║"));
        player.sendSystemMessage(Component.literal("§a§l╚═══════════════════════════════════╝"));
        if (earned > 0) {
            player.sendSystemMessage(Component.literal(" §fЗаработано за смену: §a" + earned + "₽"));
            player.sendSystemMessage(Component.literal(" §7Деньги зачислены на банковский счёт."));
        } else {
            player.sendSystemMessage(Component.literal(" §fВы ничего не заработали в эту смену."));
        }
        player.sendSystemMessage(Component.literal(""));

        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().isClientSide) return;

        FarmManager fm = FarmManager.get(player.level());
        FarmManager.ActiveFarmTask task = fm.getActiveTask(player.getUUID());
        
        // ==== ЕСЛИ У ИГРОКА НЕТ ЗАДАНИЯ — НЕ ПОКАЗЫВАЕМ ТОЧКИ ====
        if (task == null) return;

        int harvestTime = ServerConfig.COMMON.farm.harvestTime.get();

        // ---- ЗОНА СБОРА (только если нет урожая) ----
        if (task.targetCropSpot != null && !task.hasCrop) {
            // ==== ПОКАЗЫВАЕМ ТОЧКУ СБОРА ТОЛЬКО ИГРОКУ С ЗАДАНИЕМ ====
            spawnFarmParticlesForPlayer((ServerLevel) player.level(), task.targetCropSpot, "§eСБОР УРОЖАЯ", player);

            double distToCrop = player.distanceToSqr(
                    task.targetCropSpot.getX() + 0.5,
                    task.targetCropSpot.getY() + 0.5,
                    task.targetCropSpot.getZ() + 0.5
            );

            if (distToCrop <= 5 * 5) {
                long elapsed = (System.currentTimeMillis() - task.taskStartTime) / 1000;

                if (isPlayerMoving(player)) {
                    player.displayClientMessage(Component.literal("§c✖ Не двигайтесь во время сбора!"), true);
                    task.taskStartTime = System.currentTimeMillis();
                    return;
                }

                if (elapsed >= harvestTime) {
                    task.hasCrop = true;
                    task.amountCollected = 5 + new Random().nextInt(11);
                    player.sendSystemMessage(Component.literal("§a✓ Собрано " + task.amountCollected + " урожая!"));
                    player.displayClientMessage(Component.literal("§a✓ Несите на мельницу!"), true);
                    player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                    fm.setDirty();
                } else {
                    int remaining = harvestTime - (int) elapsed;
                    player.displayClientMessage(Component.literal("§e⏳ Сбор урожая... " + remaining + " сек §c| НЕ ДВИГАЙТЕСЬ!"), true);
                }
            } else {
                int dist = (int) Math.sqrt(distToCrop);
                player.displayClientMessage(Component.literal("§e🚶 Идите к точке сбора урожая! Расстояние: §e" + dist + " м"), true);
            }
        }

        // ---- ЗОНА МЕЛЬНИЦЫ (только если есть урожай) ----
        if (task.targetMillSpot != null && task.hasCrop) {
            // ==== ПОКАЗЫВАЕМ ТОЧКУ МЕЛЬНИЦЫ ТОЛЬКО ИГРОКУ С ЗАДАНИЕМ ====
            spawnFarmParticlesForPlayer((ServerLevel) player.level(), task.targetMillSpot, "§6МЕЛЬНИЦА", player);

            double distToMill = player.distanceToSqr(
                    task.targetMillSpot.getX() + 0.5,
                    task.targetMillSpot.getY() + 0.5,
                    task.targetMillSpot.getZ() + 0.5
            );

            if (distToMill <= 5 * 5) {
                fm.addHarvest(task.amountCollected, player.getUUID());
                int reward = task.amountCollected * ServerConfig.COMMON.farm.rewardPerCrop.get();

                player.sendSystemMessage(Component.literal("§a✓ Урожай сдан на мельницу! +" + reward + "₽ (будет выплачено по окончании работы)"));
                player.displayClientMessage(Component.literal("§a✓ Урожай сдан! Получите деньги у бригадира."), true);

                fm.completeTask(player.getUUID());
                if (fm.startTask(player.getUUID())) {
                    player.sendSystemMessage(Component.literal("§a✓ Новое задание получено!"));
                }
            } else {
                int dist = (int) Math.sqrt(distToMill);
                player.displayClientMessage(Component.literal("§e🚶 Несите урожай на мельницу! Расстояние: §e" + dist + " м"), true);
            }
        }

        if (task.hasCrop && task.targetMillSpot == null) {
            fm.completeTask(player.getUUID());
            if (fm.startTask(player.getUUID())) {
                player.sendSystemMessage(Component.literal("§a✓ Задание пересоздано!"));
            }
        }
    }

    private static void spawnFarmParticlesForPlayer(ServerLevel level, BlockPos pos, String label, ServerPlayer player) {
        if (pos == null) return;
        
        // Луч маяка
        for (int y = 0; y < 30; y += 4) {
            level.sendParticles(player, ParticleTypes.END_ROD, false,
                    pos.getX() + 0.5,
                    pos.getY() + y,
                    pos.getZ() + 0.5,
                    2, 0.1, 0.1, 0.1, 0);
        }

        // Столбы по краям
        for (int y = 0; y < 20; y += 2) {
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

        // Счастливые частицы
        for (int i = 0; i < 10; i++) {
            level.sendParticles(player, ParticleTypes.HAPPY_VILLAGER, false,
                    pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 4,
                    pos.getY() + 5 + level.random.nextDouble() * 10,
                    pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 4,
                    1, 0, 0.1, 0, 0.1);
        }

        // Надпись в action bar
        player.displayClientMessage(
                Component.literal(label),
                true
        );
    }

    private static boolean isPlayerMoving(ServerPlayer player) {
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        return (dx * dx + dz * dz) > 0.001;
    }
}