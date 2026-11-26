package com.mendi.russianmoneymod.bank.crypto;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public final class CryptoUpdateHandler {
    private static int tickCounter;

    private CryptoUpdateHandler() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // КРИПТА ВЫКЛЮЧЕНА!
        return;
    }
}