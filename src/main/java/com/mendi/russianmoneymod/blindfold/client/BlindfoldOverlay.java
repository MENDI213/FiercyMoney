package com.mendi.russianmoneymod.blindfold.client;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT)
public final class BlindfoldOverlay {
    private BlindfoldOverlay() {}

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        if (!BlindfoldClientState.isBlinded()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        int width = event.getGuiGraphics().guiWidth();
        int height = event.getGuiGraphics().guiHeight();

        // ===== ИЗМЕНЕНО: полностью чёрный экран =====
        event.getGuiGraphics().fill(0, 0, width, height, 0xFF000000);
        // Текст убран, так как он мешает полной темноте
    }
}