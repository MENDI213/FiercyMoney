package com.mendi.russianmoneymod.notification;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT)
public class NotificationRenderer {

    private static final int NOTIFICATION_X = 10;
    private static final int NOTIFICATION_Y_START = 10;
    private static final int NOTIFICATION_MAX_WIDTH = 320;
    private static final int NOTIFICATION_PADDING = 14;
    private static final int NOTIFICATION_SPACING = 8;
    private static final int MAX_NOTIFICATIONS = 6;

    @SubscribeEvent
    public static void registerOverlay(RegisterGuiLayersEvent event) {
        RussianMoneyMod.LOGGER.info("Регистрация рендера уведомлений (поверх HUD)!");
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "notifications"),
            NotificationRenderer::render
        );
    }

    private static void render(GuiGraphics gui, net.minecraft.client.DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        List<NotificationData> notifications = NotificationSystem.getActiveNotifications();
        if (notifications.isEmpty()) return;

        int x = NOTIFICATION_X;
        int y = NOTIFICATION_Y_START;

        int startIndex = Math.max(0, notifications.size() - MAX_NOTIFICATIONS);

        for (int i = startIndex; i < notifications.size(); i++) {
            NotificationData notif = notifications.get(i);
            if (notif == null) continue;

            long elapsed = System.currentTimeMillis() - notif.getCreatedAt();
            long maxAge = notif.getDurationTicks() * 50L;
            float alpha = 1.0f;
            
            if (elapsed < 300) {
                alpha = elapsed / 300f;
            }
            if (elapsed > maxAge - 500) {
                alpha = (maxAge - elapsed) / 500f;
            }
            if (alpha <= 0.01f) continue;

            float slideOffset = 1.0f;
            if (elapsed < 300) {
                slideOffset = elapsed / 300f;
            }
            int offsetX = (int)((1 - slideOffset) * (-80));

            renderNotification(gui, notif, x + offsetX, y, alpha);
            
            int lines = getLineCount(notif);
            y += (24 + (lines > 1 ? lines * 12 : 0) + NOTIFICATION_PADDING + NOTIFICATION_SPACING);
        }
    }

    private static int getLineCount(NotificationData notif) {
        String subtitle = notif.getSubtitle();
        if (subtitle == null || subtitle.isEmpty()) return 1;
        return subtitle.split("\n").length + 1;
    }

    private static void renderNotification(GuiGraphics gui, NotificationData notif, int x, int y, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        String title = notif.getTitle();
        String subtitle = notif.getSubtitle();

        NotificationStyle style = getStyle(notif.getType());

        // Обработка подзаголовка
        List<String> subtitleLines = new ArrayList<>();
        if (subtitle != null && !subtitle.isEmpty()) {
            String[] lines = subtitle.split("\n");
            for (String line : lines) {
                if (!line.trim().isEmpty()) {
                    subtitleLines.add("▸ " + line.trim());
                }
            }
        }

        // Ширина
        int titleWidth = font.width(title != null ? title : "");
        int maxSubWidth = 0;
        for (String line : subtitleLines) {
            int w = font.width(line);
            if (w > maxSubWidth) maxSubWidth = w;
        }
        int maxWidth = Math.max(titleWidth, maxSubWidth) + NOTIFICATION_PADDING * 2 + 30;
        int width = Math.min(Math.max(NOTIFICATION_MAX_WIDTH, maxWidth + 20), NOTIFICATION_MAX_WIDTH + 40);
        
        int height = 24 + subtitleLines.size() * 12 + NOTIFICATION_PADDING;

        int bgAlpha = (int)(0xE0 * alpha) << 24;

        // ===== ФОН =====
        gui.fill(x, y, x + width, y + height, bgAlpha | 0x1A1A2E);

        // ===== ЛЕВАЯ ЦВЕТНАЯ ПОЛОСА (ГРАДИЕНТ) =====
        for (int i = 0; i < 6; i++) {
            int gradX = x + i * 4;
            int gradColor = style.gradientColors[i % style.gradientColors.length];
            int gradAlpha = (int)(0xFF * alpha) << 24;
            gui.fill(gradX, y, gradX + 4, y + height, (gradAlpha & 0x00FFFFFF) | (gradColor & 0x00FFFFFF));
        }

        // ===== РАМКА СВЕЧЕНИЕ =====
        int glowColor = (int)(0x44 * alpha) << 24 | 0xFFFFFF;
        gui.fill(x, y, x + width, y + 1, glowColor);
        gui.fill(x, y + height - 1, x + width, y + height, glowColor);
        gui.fill(x, y, x + 1, y + height, glowColor);
        gui.fill(x + width - 1, y, x + width, y + height, glowColor);

        // ===== ТЕНЬ =====
        gui.fill(x + 2, y + height, x + width + 2, y + height + 2, 0x44000000);

        int textColor = (int)(0xFF * alpha) << 24 | 0xFFFFFF;
        int iconY = y + NOTIFICATION_PADDING / 2 + 2;
        int titleY = y + NOTIFICATION_PADDING / 2 + 1;

        // ===== ИКОНКА =====
        gui.drawString(font, 
            Component.literal(style.emoji).setStyle(Style.EMPTY.withColor(style.emojiColor)), 
            x + NOTIFICATION_PADDING, iconY, 
            (int)(0xFF * alpha) << 24 | 0xFFFFFF, false
        );

        // ===== ЗАГОЛОВОК - ТЕПЕРЬ С ЦВЕТОМ! =====
        String titleText = title != null ? title : "";
        
        // ВАЖНО: Используем style.titleColor как цвет текста!
        int titleColor = (int)(0xFF * alpha) << 24 | (style.titleColor & 0x00FFFFFF);
        
        // Рисуем заголовок с цветом типа
        gui.drawString(font, 
            Component.literal(titleText).setStyle(Style.EMPTY.withColor(style.titleColor)),
            x + NOTIFICATION_PADDING + 22, 
            titleY, 
            titleColor, 
            false
        );

        // ===== ПОДЗАГОЛОВКИ =====
        int subY = titleY + 12;
        int subColor = (int)(0xFF * alpha) << 24 | 0xCCCCCC;
        for (String line : subtitleLines) {
            // Стрелочка с цветом акцента
            int accentColor = (int)(0xFF * alpha) << 24 | (style.accentColor & 0x00FFFFFF);
            gui.drawString(font, 
                Component.literal("▸ ").setStyle(Style.EMPTY.withColor(style.accentColor)),
                x + NOTIFICATION_PADDING + 22, 
                subY, 
                accentColor, 
                false
            );
            // Текст подзаголовка
            gui.drawString(font, 
                Component.literal(line.substring(2)).setStyle(Style.EMPTY.withColor(0xCCCCCC)),
                x + NOTIFICATION_PADDING + 22 + font.width("▸ "), 
                subY, 
                subColor, 
                false
            );
            subY += 12;
        }

        // ===== БЛИК =====
        if (alpha > 0.5f) {
            int shineAlpha = (int)(0x08 * alpha) << 24;
            gui.fill(x + 20, y + 4, x + width - 20, y + 8, shineAlpha | 0xFFFFFF);
        }
    }

    private static NotificationStyle getStyle(NotificationType type) {
        return switch (type) {
            case SUCCESS -> new NotificationStyle("✅", 0x00FF66, new int[]{0x00FF66, 0x00DD44, 0x00BB33}, 0x00FF66, 0x66FF99);
            case WARNING -> new NotificationStyle("⚠️", 0xFF8800, new int[]{0xFF8800, 0xDD6600, 0xBB4400}, 0xFF8800, 0xFFAA44);
            case ERROR -> new NotificationStyle("❌", 0xFF3333, new int[]{0xFF3333, 0xCC0000, 0x990000}, 0xFF3333, 0xFF6666);
            case POLICE -> new NotificationStyle("👮", 0x4488FF, new int[]{0x4488FF, 0x2266DD, 0x0044BB}, 0x4488FF, 0x88BBFF);
            case CRIMINAL -> new NotificationStyle("🔪", 0xFF1111, new int[]{0xFF1111, 0xCC0000, 0x880000}, 0xFF1111, 0xFF4444);
            case BANK -> new NotificationStyle("🏦", 0xFFAA00, new int[]{0xFFAA00, 0xDD8800, 0xAA6600}, 0xFFAA00, 0xFFCC44);
            case CRYPTO -> new NotificationStyle("₿", 0x00DDFF, new int[]{0x00DDFF, 0x00AADD, 0x0088BB}, 0x00DDFF, 0x66EEFF);
            case TAX -> new NotificationStyle("📋", 0xCC44FF, new int[]{0xCC44FF, 0xAA22DD, 0x8800BB}, 0xCC44FF, 0xDD88FF);
            case FACTION -> new NotificationStyle("⚔️", 0xFF66AA, new int[]{0xFF66AA, 0xDD4488, 0xBB2266}, 0xFF66AA, 0xFF88BB);
            case MONEY -> new NotificationStyle("💰", 0x00FF44, new int[]{0x00FF44, 0x00DD33, 0x00BB22}, 0x00FF44, 0x66FF77);
            case GIFT -> new NotificationStyle("🎁", 0xFF5500, new int[]{0xFF5500, 0xDD3300, 0xBB1100}, 0xFF5500, 0xFF7744);
            case STAR -> new NotificationStyle("⭐", 0xFFDD00, new int[]{0xFFDD00, 0xDDAA00, 0xBB8800}, 0xFFDD00, 0xFFEE44);
            case HEART -> new NotificationStyle("❤️", 0xFF0044, new int[]{0xFF0044, 0xCC0033, 0x880022}, 0xFF0044, 0xFF4466);
            case FIRE -> new NotificationStyle("🔥", 0xFF4400, new int[]{0xFF4400, 0xDD2200, 0xAA0000}, 0xFF4400, 0xFF6644);
            case ROCKET -> new NotificationStyle("🚀", 0x44FF44, new int[]{0x44FF44, 0x22DD22, 0x00AA00}, 0x44FF44, 0x88FF88);
            case CROWN -> new NotificationStyle("👑", 0xFFD700, new int[]{0xFFD700, 0xDDAA00, 0xBB8800}, 0xFFD700, 0xFFEE44);
            case DIAMOND -> new NotificationStyle("💎", 0x00DDFF, new int[]{0x00DDFF, 0x00AADD, 0x0088AA}, 0x00DDFF, 0x66EEFF);
            case LIGHTNING -> new NotificationStyle("⚡", 0xFFFF00, new int[]{0xFFFF00, 0xDDDD00, 0xAAAA00}, 0xFFFF00, 0xFFFF44);
            case SKULL -> new NotificationStyle("💀", 0x888888, new int[]{0x888888, 0x666666, 0x444444}, 0x888888, 0xAAAAAA);
            case GHOST -> new NotificationStyle("👻", 0xCCCCFF, new int[]{0xCCCCFF, 0xAAAAEE, 0x8888CC}, 0xCCCCFF, 0xDDDDFF);
            case PARTY -> new NotificationStyle("🎉", 0xFF44FF, new int[]{0xFF44FF, 0xDD22DD, 0xAA00AA}, 0xFF44FF, 0xFF66FF);
            case MUSIC -> new NotificationStyle("🎵", 0x44BBFF, new int[]{0x44BBFF, 0x2299DD, 0x0077AA}, 0x44BBFF, 0x66CCFF);
            case GAME -> new NotificationStyle("🎮", 0x44FF44, new int[]{0x44FF44, 0x22CC22, 0x008800}, 0x44FF44, 0x66FF66);
            case PVP -> new NotificationStyle("⚔️", 0xFF2222, new int[]{0xFF2222, 0xCC0000, 0x880000}, 0xFF2222, 0xFF4444);
            case FARM -> new NotificationStyle("🌾", 0x44DD44, new int[]{0x44DD44, 0x22AA22, 0x008800}, 0x44DD44, 0x66EE66);
            case MINING -> new NotificationStyle("⛏️", 0xCCAA44, new int[]{0xCCAA44, 0xAA8833, 0x886622}, 0xCCAA44, 0xDDCC66);
            case BUILD -> new NotificationStyle("🏗️", 0x44AADD, new int[]{0x44AADD, 0x2288BB, 0x006699}, 0x44AADD, 0x66CCEE);
            default -> new NotificationStyle("📌", 0x88CCFF, new int[]{0x88CCFF, 0x66AADD, 0x4488BB}, 0x88CCFF, 0xAADDFF);
        };
    }

    private record NotificationStyle(String emoji, int emojiColor, int[] gradientColors, int titleColor, int accentColor) {}
}