package com.mendi.russianmoneymod.core.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bandit.BanditManager;
import com.mendi.russianmoneymod.blindfold.BlindfoldManager;
import com.mendi.russianmoneymod.core.menu.RestrainedMenu;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class RestrainedInventoryHandler {

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        
        // Проверяем, находится ли игрок под ограничением
        boolean isRestrained = HandcuffManager.isCuffed(player) || 
                              BanditManager.isTied(player) || 
                              BlindfoldManager.isBlindfolded(player);
        
        if (isRestrained) {
            // Если игрок пытается открыть инвентарь - открываем заблокированную версию
            if (event.getContainer() != null && 
                !(event.getContainer() instanceof RestrainedMenu)) {
                player.closeContainer();
                player.containerMenu = new RestrainedMenu(0, player.getInventory(), player);
            }
        }
    }
}