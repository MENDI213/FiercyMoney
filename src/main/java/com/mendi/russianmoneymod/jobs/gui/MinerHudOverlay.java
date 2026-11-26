package com.mendi.russianmoneymod.jobs.gui;

import com.mendi.russianmoneymod.jobs.event.MinerJob;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class MinerHudOverlay implements LayeredDraw.Layer {

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        var data = player.getPersistentData();
        if (!data.getBoolean(MinerJob.HAS_JOB_TAG)) return;

        int earned = data.getInt(MinerJob.EARNED_TAG);
        int blocks = data.getInt(MinerJob.BLOCKS_TAG);

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int y = 8;
        int x = screenWidth - 4;

        graphics.fill(x - 150, y - 2, x + 2, y + 32, 0x88000000);

        graphics.drawString(mc.font,
            Component.literal("§e⛏ Смена шахтёра"),
            x - 146, y, 0xFFFFFF, true
        );
        graphics.drawString(mc.font,
            Component.literal("§7Заработано: §a" + earned + "₽"),
            x - 146, y + 10, 0xFFFFFF, true
        );
        graphics.drawString(mc.font,
            Component.literal("§7Блоков: §f" + blocks),
            x - 146, y + 20, 0xFFFFFF, true
        );
    }
}