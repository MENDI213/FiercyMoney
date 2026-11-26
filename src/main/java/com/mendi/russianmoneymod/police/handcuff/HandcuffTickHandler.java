package com.mendi.russianmoneymod.police.handcuff;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class HandcuffTickHandler {
    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickCounter++;
        if (tickCounter % 2 == 0) {
            var server = event.getServer();
            if (server != null) {
                HandcuffManager.tickAll(server.overworld());
            }
        }
    }
}