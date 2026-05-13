package com.mendi.russianmoneymod.scheduler;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.police.PoliceRankManager;
import com.mendi.russianmoneymod.wanted.WantedSystem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.time.LocalDateTime;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class PayDayScheduler {
    private static int lastHour = -1;
    private static int lastMinute = -1;
    private static boolean testMode = false; // true = раз в минуту, false = раз в час

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server == null) return;

        LocalDateTime now = LocalDateTime.now();

        if (testMode) {
            int currentMinute = now.getMinute();
            if (lastMinute == -1) {
                lastMinute = currentMinute;
                return;
            }
            if (currentMinute != lastMinute) {
                lastMinute = currentMinute;
                executePayDay(server);
            }
        } else {
            int currentHour = now.getHour();
            if (lastHour == -1) {
                lastHour = currentHour;
                return;
            }
            if (currentHour != lastHour) {
                lastHour = currentHour;
                executePayDay(server);
            }
        }
    }

    public static void forcePayDay(MinecraftServer server) {
        executePayDay(server);
    }

    private static void executePayDay(MinecraftServer server) {
        int policePaid = PoliceRankManager.get(server.overworld()).paySalaries();
        WantedSystem.get(server.overworld()).onPayDay();

        LocalDateTime now = LocalDateTime.now();
        String timeStr = testMode ?
                String.format("%02d:%02d", now.getHour(), now.getMinute()) :
                String.format("%02d:00", now.getHour());

        String payDayMessage =
                "§6§l╔══════════════════════════╗\n" +
                "§6§l║        PAY DAY!          ║\n" +
                "§6§l╚══════════════════════════╝\n" +
                " §fВремя: §e" + timeStr + "\n" +
                " §fПолиция получила жалованье: §a" + policePaid + "§f чел.\n" +
                " §cУ разыскиваемых снята 1 звезда";

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(Component.literal(payDayMessage));
        }
    }

    public static void setTestMode(boolean mode) { testMode = mode; }
    public static void resetTimers() { lastHour = -1; lastMinute = -1; }
}