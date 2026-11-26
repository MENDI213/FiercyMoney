package com.mendi.russianmoneymod.plots.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.mendi.russianmoneymod.plots.data.PlotSystem;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class PlotTextServerHandler {
    private static final int CHECK_INTERVAL = 20;
    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {

        tickCounter++;
        if (tickCounter >= CHECK_INTERVAL) {
            tickCounter = 0;
            var server = event.getServer();
            if (server != null) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    String plotText = PlotSystem.get(player.level()).getPlotText(player);
                    if (plotText != null) {
                        player.displayClientMessage(
                                net.minecraft.network.chat.Component.literal(plotText),
                                true
                        );
                    }
                }
            }
        }
    }
}