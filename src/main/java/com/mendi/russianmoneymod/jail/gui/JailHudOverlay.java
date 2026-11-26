package com.mendi.russianmoneymod.jail.gui;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT)
public class JailHudOverlay {

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiLayersEvent event) {
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "jail_hud"),
            (guiGraphics, partialTick) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.level == null) return;

                if (mc.player.getPersistentData().contains("jail_time")) {
                    long seconds = mc.player.getPersistentData().getLong("jail_time");
                    if (seconds <= 0) return;
                    String reason = mc.player.getPersistentData().getString("jail_reason");
                    renderJailTime(guiGraphics, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), seconds, reason);
                }
            }
        );
    }

    private static void renderJailTime(GuiGraphics graphics, int width, int height, long seconds, String reason) {
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        String timeStr;
        if (hours > 0) {
            timeStr = String.format("%02d:%02d:%02d", hours, minutes, secs);
        } else {
            timeStr = String.format("%02d:%02d", minutes, secs);
        }

        int x = width / 2;
        int y = height / 2 - 40;

        graphics.fill(x - 110, y - 15, x + 110, y + 35, 0x90000000);
        graphics.fill(x - 110, y - 15, x + 110, y - 14, 0xFFAA0000);
        graphics.fill(x - 110, y + 34, x + 110, y + 35, 0xFFAA0000);
        graphics.fill(x - 110, y - 15, x - 109, y + 35, 0xFFAA0000);
        graphics.fill(x + 109, y - 15, x + 110, y + 35, 0xFFAA0000);

        Minecraft mc = Minecraft.getInstance();

        graphics.drawString(mc.font,
            Component.literal("⛓️ §c§lТЮРЬМА §r⛓️"),
            x - 50, y - 10, 0xFFFFFF
        );
        graphics.drawString(mc.font,
            Component.literal("§fОсталось: §e" + timeStr),
            x - 45, y + 2, 0xFFFFFF
        );
        if (reason != null && !reason.isEmpty() && !reason.equals("null")) {
            graphics.drawString(mc.font,
                Component.literal("§7Причина: §f" + reason),
                x - 45, y + 14, 0xFFFFFF
            );
        }
        graphics.drawString(mc.font,
            Component.literal("§c§l⚠ НЕ ПОКИДАЙТЕ КАМЕРУ ⚠"),
            x - 85, y + 26, 0xFFFFFF
        );
    }
}