package com.mendi.russianmoneymod.client;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.util.ModMenuTypes;
import com.mendi.russianmoneymod.phone.gui.PhoneScreen;
import com.mendi.russianmoneymod.bank.gui.ATMScreen;
import com.mendi.russianmoneymod.wallet.gui.WalletScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

//@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT)
public class ClientInit {
    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.WALLET_MENU.get(), WalletScreen::new);
        event.register(ModMenuTypes.ATM_MENU.get(), ATMScreen::new);
        event.register(ModMenuTypes.PHONE_MENU.get(), PhoneScreen::new);
    }
}