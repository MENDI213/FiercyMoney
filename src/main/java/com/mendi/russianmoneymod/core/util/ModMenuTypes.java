package com.mendi.russianmoneymod.core.util;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.gui.ATMMenu;
import com.mendi.russianmoneymod.phone.PhoneMenu;
import com.mendi.russianmoneymod.wallet.gui.WalletMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, RussianMoneyMod.MODID);

    public static final Supplier<MenuType<WalletMenu>> WALLET_MENU = MENUS.register(
        "wallet_menu",
        () -> new MenuType<>(WalletMenu::new, FeatureFlags.DEFAULT_FLAGS)
    );

    public static final Supplier<MenuType<ATMMenu>> ATM_MENU = MENUS.register(
        "atm_menu",
        () -> new MenuType<>(ATMMenu::new, FeatureFlags.DEFAULT_FLAGS)
    );
    public static final Supplier<MenuType<PhoneMenu>> PHONE_MENU = MENUS.register(
        "phone_menu",
        () -> new MenuType<>(PhoneMenu::new, FeatureFlags.DEFAULT_FLAGS)
    );
}