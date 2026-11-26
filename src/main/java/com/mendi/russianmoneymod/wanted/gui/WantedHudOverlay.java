package com.mendi.russianmoneymod.wanted.gui;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.wanted.network.WantedRequestPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT)
public class WantedHudOverlay {

    private static int wantedLevel = 0;
    private static long lastUpdate = 0;
    private static final ResourceLocation STAR_TEXTURE = 
        ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "textures/gui/star.png");

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiLayersEvent event) {
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "wanted_hud"),
            (guiGraphics, partialTick) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.level == null) return;

                if (System.currentTimeMillis() - lastUpdate > 2000) {
                    lastUpdate = System.currentTimeMillis();
                    if (mc.getConnection() != null) {
                        PacketDistributor.sendToServer(new WantedRequestPacket());
                    }
                }

                if (wantedLevel > 0) {
                    renderWantedStars(guiGraphics, mc.getWindow().getGuiScaledWidth(), wantedLevel);
                }
            }
        );
    }

    private static void renderWantedStars(GuiGraphics graphics, int width, int level) {
        int starX = width - 130;
        int starY = 10;
        int starSize = 16;
        int spacing = 2;

        for (int i = 0; i < level; i++) {
            int x = starX + i * (starSize + spacing);
            graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            graphics.blit(STAR_TEXTURE, x, starY, 0, 0, starSize, starSize, starSize, starSize);
        }
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void setWantedLevel(int level) {
        wantedLevel = level;
    }
}