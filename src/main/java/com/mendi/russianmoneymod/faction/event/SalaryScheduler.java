package com.mendi.russianmoneymod.faction.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.mendi.russianmoneymod.faction.data.FactionSystem;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class SalaryScheduler {
    private static long lastSalaryTick = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server == null) return;
        ServerLevel level = server.overworld();
        if (level == null) return;

        long currentTick = level.getGameTime();
        if (lastSalaryTick == 0) {
            lastSalaryTick = currentTick;
            return;
        }

        int intervalMinutes = ServerConfig.COMMON.salaries.salaryIntervalMinutes.get();
        long ticksPerInterval = intervalMinutes * 60L * 20L;

        if (currentTick - lastSalaryTick >= ticksPerInterval) {
            int paid = FactionSystem.get(level).paySalaries();

            if (paid > 0) {
                level.players().forEach(p -> {
                    p.sendSystemMessage(Component.literal(""));
                    p.sendSystemMessage(Component.literal("§e§l╔══════════════════════════╗"));
                    p.sendSystemMessage(Component.literal("§e§l║     ВЫПЛАТА ЗАРПЛАТ      ║"));
                    p.sendSystemMessage(Component.literal("§e§l╚══════════════════════════╝"));
                    p.sendSystemMessage(Component.literal(" §fПрошло §e" + intervalMinutes + " §fминут"));
                    p.sendSystemMessage(Component.literal(" §fВыплачено §a" + paid + " §fигрокам"));
                    p.sendSystemMessage(Component.literal(""));
                });

                RussianMoneyMod.LOGGER.info("Автовыплата зарплат: {} игроков", paid);
            }

            lastSalaryTick = currentTick;
        }
    }
}