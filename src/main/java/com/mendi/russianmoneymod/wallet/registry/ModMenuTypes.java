package com.mendi.russianmoneymod.wallet.registry;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.wallet.ATMMenu;
import com.mendi.russianmoneymod.wallet.WalletMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.network.IContainerFactory;

import java.util.function.Supplier;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, RussianMoneyMod.MODID);

    public static final Supplier<MenuType<WalletMenu>> WALLET_MENU = MENUS.register(
        "wallet_menu",
        () -> new MenuType<>(
            (IContainerFactory<WalletMenu>) (windowId, inv, data) ->
                new WalletMenu(windowId, inv),
            FeatureFlags.DEFAULT_FLAGS
        )
    );

    public static final Supplier<MenuType<ATMMenu>> ATM_MENU = MENUS.register(
        "atm_menu",
        () -> new MenuType<>(
            (IContainerFactory<ATMMenu>) (windowId, inv, data) ->
                new ATMMenu(windowId, inv),
            FeatureFlags.DEFAULT_FLAGS
        )
    );
}