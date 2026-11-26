package com.mendi.russianmoneymod.police.search.client;

import com.mendi.russianmoneymod.police.search.SearchInventoryScreen;
import com.mendi.russianmoneymod.police.search.SearchOpenPacket;
import net.minecraft.client.Minecraft;

public final class SearchClientHandler {
    private SearchClientHandler() {
    }

    public static void open(SearchOpenPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        mc.setScreen(new SearchInventoryScreen(
            packet.targetId(), 
            packet.targetName(), 
            packet.inventory()
        ));
    }
}