package com.mendi.russianmoneymod.jail.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.mendi.russianmoneymod.jail.data.JailSystem;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class JailTimer {
    private static int prisonerCheckCounter = 0;
    private static int positionCheckCounter = 0;
    private static int hudUpdateCounter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server == null) return;

        var jail = JailSystem.get(server.overworld());

        prisonerCheckCounter++;
        positionCheckCounter++;
        hudUpdateCounter++;

        if (prisonerCheckCounter >= 20) {
            prisonerCheckCounter = 0;
            jail.checkPrisoners();
        }

        if (positionCheckCounter >= 5) {
            positionCheckCounter = 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (jail.isInJail(player.getUUID())) {
                    jail.checkPrisonerPosition(player);
                }
            }
        }

        if (hudUpdateCounter >= 5) {
            hudUpdateCounter = 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (jail.isInJail(player.getUUID())) {
                    var prisoner = jail.getPrisoner(player.getUUID());
                    if (prisoner != null) {
                        long remaining = prisoner.getRemainingSeconds();
                        player.getPersistentData().putLong("jail_time", remaining);
                        if (remaining <= 0) {
                            jail.releasePrisoner(player.getUUID(), false);
                        }
                    }
                } else {
                    if (player.getPersistentData().contains("jail_time")) {
                        player.getPersistentData().remove("jail_time");
                        player.getPersistentData().remove("jail_reason");
                        player.getPersistentData().remove("jail_cell_pos");
                        player.getPersistentData().remove("rm_in_jail");
                    }
                }
            }
        }
    }
}