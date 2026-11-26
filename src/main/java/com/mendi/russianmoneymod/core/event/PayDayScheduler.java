package com.mendi.russianmoneymod.core.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.crypto.CryptoManager;
import com.mendi.russianmoneymod.police.data.PoliceRankManager;
import com.mendi.russianmoneymod.wanted.data.WantedSystem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.time.LocalDateTime;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class PayDayScheduler {
    private static int lastHour = -1;
    private static int lastMinute = -1;
    private static boolean testMode = false;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server == null) return;

        LocalDateTime now = LocalDateTime.now();

        if (testMode) {
            int currentMinute = now.getMinute();
            if (lastMinute == -1) {
                lastMinute = currentMinute;
                return;
            }
            if (currentMinute != lastMinute) {
                lastMinute = currentMinute;
                executePayDay(server);
            }
        } else {
            int currentHour = now.getHour();
            if (lastHour == -1) {
                lastHour = currentHour;
                return;
            }
            if (currentHour != lastHour) {
                lastHour = currentHour;
                executePayDay(server);
            }
        }
    }

    public static void forcePayDay(MinecraftServer server) {
        executePayDay(server);
    }

    private static void executePayDay(MinecraftServer server) {
        // ===== 1. ВЫПЛАТА ПОЛИЦИИ =====
        int policePaid = PoliceRankManager.get(server.overworld()).paySalaries();
        
        // ===== 2. СНЯТИЕ ЗВЁЗД РОЗЫСКА =====
        WantedSystem.get(server.overworld()).onPayDay();

        /*  ===== 3. ОБНОВЛЕНИЕ КРИПТОВАЛЮТ =====
        CryptoManager cm = CryptoManager.get(server.overworld());
        if (cm.getCurrencies().isEmpty()) {
            cm.initDefaultCurrencies();
        }
        
        Сохраняем старые цены для отображения изменений
        java.util.Map<String, Double> oldPrices = new java.util.HashMap<>();
        for (CryptoManager.CryptoCurrency currency : cm.getCurrencies().values()) {
            if (currency.isActive) {
                oldPrices.put(currency.name, currency.price);
            }
        }
        
        // Обновляем цены (true = PayDay)
        //cm.updatePrices(true);
        
        //Формируем сообщение об изменениях криптовалют
        StringBuilder cryptoChanges = new StringBuilder();
        cryptoChanges.append("§6§l╔═══════════════════════════════════╗\n");
        cryptoChanges.append("§6§l║     КРИПТО-РЫНОК ОБНОВЛЕН!      ║\n");
        cryptoChanges.append("§6§l╚═══════════════════════════════════╝\n");
        cryptoChanges.append("§f┌────────────────────────────────────┐\n");
        
        for (CryptoManager.CryptoCurrency currency : cm.getCurrencies().values()) {
            if (!currency.isActive) continue;
            
            double oldPrice = oldPrices.getOrDefault(currency.name, currency.price);
            double changePercent = ((currency.price - oldPrice) / oldPrice) * 100;
            String changeStr = String.format("%+.2f%%", changePercent);
            String changeColor = changePercent >= 0 ? "§a" : "§c";
            String emoji = changePercent > 2 ? "📈" : (changePercent < -2 ? "📉" : "➖");
            String status = changePercent >= 0 ? "⬆️" : "⬇️";
            
            // Форматируем цену
            String priceStr;
            if (currency.price >= 1000) {
                priceStr = String.format("%.0f", currency.price);
            } else if (currency.price >= 1) {
                priceStr = String.format("%.2f", currency.price);
            } else {
                priceStr = String.format("%.4f", currency.price);
            }
            
            String changeEmoji;
            if (changePercent >= 5) {
                changeEmoji = "🚀";
            } else if (changePercent >= 1) {
                changeEmoji = "📈";
            } else if (changePercent > -1) {
                changeEmoji = "➖";
            } else if (changePercent > -5) {
                changeEmoji = "📉";
            } else {
                changeEmoji = "💀";
            }
            
            String fakeTag = currency.isFake ? " §7[Фейк]" : "";
            cryptoChanges.append("§f│ ")
                .append(currency.color).append(currency.icon).append(" ")
                .append(currency.name).append(fakeTag)
                .append(": §f").append(priceStr).append("§f₽ ")
                .append(changeColor).append(changeStr)
                .append(" ").append(changeEmoji)
                .append("\n");
        }
        
        cryptoChanges.append("§f└────────────────────────────────────┘\n");
        cryptoChanges.append("§7Обновление происходит каждый час (PayDay)");*/

        // ===== 4. ВРЕМЯ =====
        LocalDateTime now = LocalDateTime.now();
        String timeStr = testMode ?
                String.format("%02d:%02d", now.getHour(), now.getMinute()) :
                String.format("%02d:00", now.getHour());

        // ===== 5. ОБЩЕЕ СООБЩЕНИЕ =====
        String payDayMessage =
                "§6§l╔═══════════════════════════════════╗\n" +
                "§6§l║        PAY DAY!                   ║\n" +
                "§6§l╚═══════════════════════════════════╝\n" +
                " §fВремя: §e" + timeStr + "\n" +
                " §fПолиция получила жалованье: §a" + policePaid + " §fчел.\n" +
                " §cУ разыскиваемых снята 1 звезда\n";
                //"\n" +
                //cryptoChanges.toString();

        // ===== 6. ОТПРАВКА ВСЕМ ИГРОКАМ =====
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(Component.literal(payDayMessage));
            // Звук уведомления
            player.playSound(
                net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                1.0F, 1.0F
            );
        }

        RussianMoneyMod.LOGGER.info("PayDay выполнен: выплачено {} полицейским", policePaid);
    }

    public static void setTestMode(boolean mode) { 
        testMode = mode; 
    }
    
    public static void resetTimers() { 
        lastHour = -1; 
        lastMinute = -1; 
    }
}