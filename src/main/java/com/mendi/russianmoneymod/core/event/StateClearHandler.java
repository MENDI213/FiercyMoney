package com.mendi.russianmoneymod.core.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bandit.BanditManager;
import com.mendi.russianmoneymod.blindfold.BlindfoldManager;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class StateClearHandler {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Снять наручники
            if (HandcuffManager.isCuffed(player)) {
                HandcuffManager.releaseSuspect(player);
            }
            // Снять верёвку
            if (BanditManager.isTied(player)) {
                BanditManager.untiePlayer(player);
            }
            // Снять мешок
            if (BlindfoldManager.isBlindfolded(player)) {
                BlindfoldManager.remove(player);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (HandcuffManager.isCuffed(player)) {
                HandcuffManager.releaseSuspect(player);
            }
            if (BanditManager.isTied(player)) {
                BanditManager.untiePlayer(player);
            }
            if (BlindfoldManager.isBlindfolded(player)) {
                BlindfoldManager.remove(player);
            }
        }
    }
}