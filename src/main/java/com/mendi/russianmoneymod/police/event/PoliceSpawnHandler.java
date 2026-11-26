// Файл: PoliceSpawnHandler.java
package com.mendi.russianmoneymod.police.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.police.command.PoliceSpawnCommand;
import com.mendi.russianmoneymod.police.data.PoliceRankManager;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class PoliceSpawnHandler {

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PoliceRankManager ranks = PoliceRankManager.get(player.level());

            if (ranks.getOfficer(player.getUUID()) != null) {
                if (PoliceSpawnCommand.isPoliceSpawnSet()) {
                    PoliceSpawnCommand.teleportPoliceToSpawn(player);

                    player.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
                    player.sendSystemMessage(Component.literal("§9§l║   ДОБРО ПОЖАЛОВАТЬ В      ║"));
                    player.sendSystemMessage(Component.literal("§9§l║   ПОЛИЦЕЙСКИЙ УЧАСТОК!    ║"));
                    player.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PoliceRankManager ranks = PoliceRankManager.get(player.level());

            if (ranks.getOfficer(player.getUUID()) != null && PoliceSpawnCommand.isPoliceSpawnSet()) {
                PoliceSpawnCommand.teleportPoliceToSpawn(player);

                player.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
                player.sendSystemMessage(Component.literal("§9§l║        ВЫ ВОСКРЕСЛИ       ║"));
                player.sendSystemMessage(Component.literal("§9§l║     В ПОЛИЦЕЙСКОМ УЧАСТКЕ  ║"));
                player.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
            }
        }
    }
}