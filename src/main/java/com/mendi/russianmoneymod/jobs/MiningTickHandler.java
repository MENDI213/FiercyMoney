package com.mendi.russianmoneymod.jobs;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class MiningTickHandler {
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            MiningTracker.get(level).tick(level);
        }
    }
}