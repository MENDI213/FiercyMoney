package com.mendi.russianmoneymod.jobs.gui;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.jobs.data.LoaderProgressManager;
import com.mendi.russianmoneymod.jobs.data.TransportManager;
import com.mendi.russianmoneymod.jobs.data.TransportOrder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.List;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT)
public class LoaderHudOverlay {

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "loader_hud"),
                (guiGraphics, partialTick) -> {
                    Minecraft mc = Minecraft.getInstance();
                    Player player = mc.player;
                    if (player == null) return;

                    // Показываем только если игрок работает грузчиком
                    if (!player.getPersistentData().getBoolean("rm_has_loader_job")) return;

                    LoaderProgressManager lpm = LoaderProgressManager.get(player.level());
                    int level = lpm.getLevel(player.getUUID());
                    int boxes = lpm.getBoxesInLevel(player.getUUID());
                    int maxLevel = ServerConfig.COMMON.loader.maxLevel.get();
                    List<? extends Integer> req = ServerConfig.COMMON.loader.levelUpRequirements.get();

                    int screenWidth = mc.getWindow().getGuiScaledWidth();
                    int screenHeight = mc.getWindow().getGuiScaledHeight();
                    int barWidth = 220;
                    int barHeight = 32;
                    int x = (screenWidth - barWidth) / 2;
                    int y = screenHeight - 52;

                    // ---- ФОН ----
                    guiGraphics.fill(x - 4, y - 4, x + barWidth + 4, y + barHeight + 4, 0xCC000000);
                    guiGraphics.fill(x - 2, y - 2, x + barWidth + 2, y + barHeight + 2, 0xAA222222);
                    // Зеленая рамка
                    guiGraphics.fill(x - 3, y - 3, x + barWidth + 3, y - 2, 0xFF00AA00);
                    guiGraphics.fill(x - 3, y + barHeight + 2, x + barWidth + 3, y + barHeight + 3, 0xFF00AA00);
                    guiGraphics.fill(x - 3, y - 3, x - 2, y + barHeight + 3, 0xFF00AA00);
                    guiGraphics.fill(x + barWidth + 2, y - 3, x + barWidth + 3, y + barHeight + 3, 0xFF00AA00);

                    // ---- ИНФОРМАЦИЯ ----
                    // Уровень слева
                    guiGraphics.drawString(mc.font, 
                        Component.literal("§eУровень " + level), 
                        x + 6, y + 4, 0xFFFFFF, false);

                    // ---- ПРОГРЕСС: показываем "33/150" ----
                    String progressText;
                    if (level >= maxLevel) {
                        progressText = "§aМАКСИМУМ";
                    } else if (level - 1 < req.size()) {
                        int needed = req.get(level - 1);
                        progressText = "§7" + boxes + "/" + needed;
                    } else {
                        progressText = "§cERROR";
                    }
                    
                    int textWidth = mc.font.width(progressText);
                    guiGraphics.drawString(mc.font, 
                        Component.literal(progressText),
                        x + barWidth - textWidth - 6, y + 4, 0xFFFFFF, false);

                    // ---- ШКАЛА ПРОГРЕССА ----
                    int fillX = x + 6;
                    int fillY = y + 24;
                    int fillMaxWidth = barWidth - 12;
                    int fillHeight = 4;

                    guiGraphics.fill(fillX, fillY, fillX + fillMaxWidth, fillY + fillHeight, 0xFF444444);

                    if (level < maxLevel && level - 1 < req.size()) {
                        int needed = req.get(level - 1);
                        int progress = Math.min(boxes, needed);
                        int fillWidth = (int) ((float) progress / needed * fillMaxWidth);
                        
                        // Градиент от зеленого к золотому
                        for (int i = 0; i < fillWidth; i++) {
                            float ratio = (float) i / fillWidth;
                            int red = (int) (0 + ratio * 200);
                            int green = (int) (255 - ratio * 100);
                            int blue = 0;
                            int color = (0xFF << 24) | (red << 16) | (green << 8) | blue;
                            guiGraphics.fill(fillX + i, fillY, fillX + i + 1, fillY + fillHeight, color);
                        }
                    } else {
                        guiGraphics.fill(fillX, fillY, fillX + fillMaxWidth, fillY + fillHeight, 0xFF00FF00);
                    }

                    // ---- СТАТУС ПЕРЕВОЗЧИКА ----
                    TransportManager tm = TransportManager.get(player.level());
                    TransportOrder order = tm.getActiveOrder(player.getUUID());
                    if (order != null) {
                        long elapsed = (System.currentTimeMillis() - order.stageStartTime) / 1000;
                        int loadTime = ServerConfig.COMMON.transport.loadTimeSeconds.get();
                        int unloadTime = ServerConfig.COMMON.transport.unloadTimeSeconds.get();
                        String status = "";
                        switch (order.stage) {
                            case LOADING:
                                int rem = loadTime - (int) elapsed;
                                status = "§eЗагрузка... " + Math.max(rem, 0) + " сек";
                                break;
                            case DRIVING:
                                status = "§aВ пути → " + order.deliveryPointName;
                                break;
                            case UNLOADING:
                                int rem2 = unloadTime - (int) elapsed;
                                status = "§eРазгрузка... " + Math.max(rem2, 0) + " сек";
                                break;
                        }
                        if (!status.isEmpty()) {
                            guiGraphics.drawString(mc.font, 
                                Component.literal(status),
                                (screenWidth - mc.font.width(status)) / 2, 
                                y - 14, 0xFFFFFF, true);
                        }
                    }
                });
    }
}