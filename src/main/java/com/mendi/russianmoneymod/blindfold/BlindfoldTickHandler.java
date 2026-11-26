package com.mendi.russianmoneymod.blindfold;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public final class BlindfoldTickHandler {
    private static int tick;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++tick % 2 != 0) return;
        BlindfoldManager.tickAll(event.getServer().overworld());
    }
}
