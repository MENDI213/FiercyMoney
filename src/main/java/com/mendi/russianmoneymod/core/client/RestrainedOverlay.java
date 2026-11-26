package com.mendi.russianmoneymod.core.client;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT)
public class RestrainedOverlay {

    private static final ResourceLocation RESTRAINED_OVERLAY = 
        ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "textures/gui/restrained_overlay.png");

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        boolean isRestrained = mc.player.getPersistentData().getBoolean("rm_is_restrained");
        if (!isRestrained) return;

        int width = event.getGuiGraphics().guiWidth();
        int height = event.getGuiGraphics().guiHeight();
        int hotbarY = height - 22;

        // Затемняем хотбар
        event.getGuiGraphics().fill(
            0, hotbarY, 
            width, height, 
            0x88000000
        );

        // Рисуем решётку поверх хотбара (если есть текстура)
        event.getGuiGraphics().blit(
            RESTRAINED_OVERLAY,
            0, hotbarY,
            0, 0,
            width, 22,
            width, 22
        );

        // Надпись "ЗАБЛОКИРОВАНО"
        String text = "§c§l⚠ ЗАБЛОКИРОВАНО ⚠";
        int textX = width / 2 - mc.font.width(text) / 2;
        int textY = hotbarY + 5;
        event.getGuiGraphics().drawString(mc.font, text, textX, textY, 0xFFFFFF, true);
    }
}