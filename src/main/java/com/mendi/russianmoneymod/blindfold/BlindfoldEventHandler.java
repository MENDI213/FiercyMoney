package com.mendi.russianmoneymod.blindfold;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public final class BlindfoldEventHandler {
    private BlindfoldEventHandler() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && BlindfoldManager.isBlindfolded(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && BlindfoldManager.isBlindfolded(player)) {
            event.setCanceled(true);
        }
    }

}
