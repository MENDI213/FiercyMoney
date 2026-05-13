package com.mendi.russianmoneymod.client;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.wallet.registry.ModMenuTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientInit {
    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.WALLET_MENU.get(), WalletScreen::new);
        event.register(ModMenuTypes.ATM_MENU.get(), ATMScreen::new);
    }
}