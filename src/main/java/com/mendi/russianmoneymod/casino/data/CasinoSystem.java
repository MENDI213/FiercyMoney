// Файл: CasinoSystem.java
package com.mendi.russianmoneymod.casino.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
//import com.mendi.russianmoneymod.config.CasinoConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import com.mendi.russianmoneymod.core.config.ServerConfig;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CasinoSystem {
    private static final UUID CASINO_BANK = UUID.fromString("00000000-0000-0000-0000-000000000000");
    private static final Map<UUID, CoinFlipChallenge> activeChallenges = new HashMap<>();
    private static final Map<UUID, DiceDuelChallenge> activeDiceDuels = new HashMap<>();

    // ===== ОСНОВНЫЕ ПРОВЕРКИ =====

    /** Включено ли казино администрацией */
    private static boolean isCasinoEnabled() {
        return ServerConfig.COMMON.casino.enabled.get();
    }

    /** Проверка минимальной и максимальной ставки */
    private static boolean isBetValid(int betRub) {
        return betRub >= ServerConfig.COMMON.casino.minBet.get() && betRub <= ServerConfig.COMMON.casino.maxBet.get();
    }

    // ===== ОРЛЯНКА (СОЛО) =====

    public static void coinFlip(ServerPlayer player, int betRub, int choice) {
        if (!isCasinoEnabled()) {
            player.sendSystemMessage(Component.literal("§cКазино временно отключено."));
            return;
        }
        if (!isBetValid(betRub)) {
            player.sendSystemMessage(Component.literal("§cСтавка должна быть от " + ServerConfig.COMMON.casino.minBet.get() + " до " + ServerConfig.COMMON.casino.maxBet.get() + "₽."));
            return;
        }
        if (choice != 1 && choice != 2) {
            player.sendSystemMessage(Component.literal("§cВыберите 1 (орёл) или 2 (решка)"));
            return;
        }

        var bank = BankSystem.get(player.level());
        if (!bank.transferMoney(player.getUUID(), CASINO_BANK, betRub)) {
            player.sendSystemMessage(Component.literal("§cНедостаточно средств на счету!"));
            return;
        }

        player.sendSystemMessage(Component.literal("§6🎯 Ставка " + betRub + "₽ принята! Монета подбрасывается..."));

        // Мгновенный результат
        if (!player.isAlive()) return;
        boolean isHeads = Math.random() < 0.5;
        int result = isHeads ? 1 : 2;
        String resultText = isHeads ? "орёл" : "решка";
        player.sendSystemMessage(Component.literal("§fВыпало: §6" + resultText));
        if (choice == result) {
            int winRub = betRub * 2;
            bank.transferMoney(CASINO_BANK, player.getUUID(), winRub);
            player.sendSystemMessage(Component.literal("§a🎉 Вы выиграли! +" + winRub + "₽"));
        } else {
            player.sendSystemMessage(Component.literal("§cВы проиграли " + betRub + "₽"));
        }
    }

    // ===== ОРЛЯНКА (ПРОТИВ ДРУГОГО ИГРОКА) =====

    public static void coinFlipChallenge(ServerPlayer challenger, ServerPlayer target, int betRub, int choice) {
        if (!isCasinoEnabled()) {
            challenger.sendSystemMessage(Component.literal("§cКазино временно отключено."));
            return;
        }
        if (!isBetValid(betRub)) {
            challenger.sendSystemMessage(Component.literal("§cСтавка должна быть от " + ServerConfig.COMMON.casino.minBet.get() + " до " + ServerConfig.COMMON.casino.maxBet.get() + "₽."));
            return;
        }
        if (challenger.equals(target)) {
            challenger.sendSystemMessage(Component.literal("§cНельзя играть против себя!"));
            return;
        }
        CoinFlipChallenge ch = new CoinFlipChallenge();
        ch.challenger = challenger.getUUID();
        ch.target = target.getUUID();
        ch.betRub = betRub;
        ch.choice = choice;
        ch.timestamp = System.currentTimeMillis();
        activeChallenges.put(target.getUUID(), ch);

        challenger.sendSystemMessage(Component.literal("§6Вызов отправлен игроку " + target.getName().getString() + " на " + betRub + "₽"));
        target.sendSystemMessage(Component.literal("§6" + challenger.getName().getString() + " вызывает вас на орёл/решку!\n" +
                "§eСтавка: " + betRub + "₽ | Его выбор: " + (choice == 1 ? "орёл" : "решка") + "\n" +
                "§a/coinaccept - принять   §c/coindeny - отказать"));

        scheduleCancel(ch.target);
    }

    public static void acceptCoinFlip(ServerPlayer player) {
        CoinFlipChallenge ch = activeChallenges.remove(player.getUUID());
        if (ch == null) {
            player.sendSystemMessage(Component.literal("§cУ вас нет активных вызовов!"));
            return;
        }
        ServerPlayer challenger = player.server.getPlayerList().getPlayer(ch.challenger);
        if (challenger == null) {
            player.sendSystemMessage(Component.literal("§cИгрок вышел из игры"));
            return;
        }

        if (!isCasinoEnabled()) {
            player.sendSystemMessage(Component.literal("§cКазино отключено. Вызов отменён."));
            challenger.sendSystemMessage(Component.literal("§cКазино отключено."));
            return;
        }

        var bank = BankSystem.get(player.level());
        if (!bank.transferMoney(ch.challenger, CASINO_BANK, ch.betRub) ||
                !bank.transferMoney(ch.target, CASINO_BANK, ch.betRub)) {
            player.sendSystemMessage(Component.literal("§cОшибка списания денег!"));
            return;
        }

        challenger.sendSystemMessage(Component.literal("§6Игрок принял вызов!"));
        player.sendSystemMessage(Component.literal("§6Вы приняли вызов!"));

        if (!challenger.isAlive() || !player.isAlive()) return;
        boolean isHeads = Math.random() < 0.5;
        int result = isHeads ? 1 : 2;
        String resultText = isHeads ? "орёл" : "решка";
        challenger.sendSystemMessage(Component.literal("§fВыпало: §6" + resultText));
        player.sendSystemMessage(Component.literal("§fВыпало: §6" + resultText));

        if (ch.choice == result) {
            bank.transferMoney(CASINO_BANK, ch.challenger, ch.betRub * 2);
            challenger.sendSystemMessage(Component.literal("§a🎉 Вы выиграли " + (ch.betRub * 2) + "₽!"));
            player.sendSystemMessage(Component.literal("§cВы проиграли " + ch.betRub + "₽"));
        } else {
            bank.transferMoney(CASINO_BANK, ch.target, ch.betRub * 2);
            player.sendSystemMessage(Component.literal("§a🎉 Вы выиграли " + (ch.betRub * 2) + "₽!"));
            challenger.sendSystemMessage(Component.literal("§cВы проиграли " + ch.betRub + "₽"));
        }
    }

    public static void denyCoinFlip(ServerPlayer player) {
        CoinFlipChallenge ch = activeChallenges.remove(player.getUUID());
        if (ch == null) {
            player.sendSystemMessage(Component.literal("§cУ вас нет активных вызовов!"));
            return;
        }
        ServerPlayer challenger = player.server.getPlayerList().getPlayer(ch.challenger);
        if (challenger != null) {
            challenger.sendSystemMessage(Component.literal("§7Игрок " + player.getName().getString() + " отказался от вызова"));
        }
        player.sendSystemMessage(Component.literal("§7Вы отказались от вызова"));
    }

    // ===== КОСТИ (СОЛО) =====

    public static void diceRoll(ServerPlayer player, int betRub, int targetNumber) {
        if (!isCasinoEnabled()) {
            player.sendSystemMessage(Component.literal("§cКазино временно отключено."));
            return;
        }
        if (!isBetValid(betRub)) {
            player.sendSystemMessage(Component.literal("§cСтавка должна быть от " + ServerConfig.COMMON.casino.minBet.get() + " до " + ServerConfig.COMMON.casino.maxBet.get() + "₽."));
            return;
        }
        if (targetNumber < 2 || targetNumber > 12) {
            player.sendSystemMessage(Component.literal("§cЧисло должно быть от 2 до 12!"));
            return;
        }

        var bank = BankSystem.get(player.level());
        if (!bank.transferMoney(player.getUUID(), CASINO_BANK, betRub)) {
            player.sendSystemMessage(Component.literal("§cНедостаточно средств на счету!"));
            return;
        }

        player.sendSystemMessage(Component.literal("§6🎯 Ставка " + betRub + "₽ на число " + targetNumber + " принята! Кости бросаются..."));

        if (!player.isAlive()) return;
        int dice1 = (int) (Math.random() * 6) + 1;
        int dice2 = (int) (Math.random() * 6) + 1;
        int total = dice1 + dice2;
        player.sendSystemMessage(Component.literal("§fВыпало: §6" + dice1 + "§f + §6" + dice2 + "§f = §e" + total));

        if (total == targetNumber) {
            int winRub = betRub * 6;
            bank.transferMoney(CASINO_BANK, player.getUUID(), winRub);
            player.sendSystemMessage(Component.literal("§a🎉 Джекпот! +" + winRub + "₽"));
        } else if (total == 7) {
            bank.transferMoney(CASINO_BANK, player.getUUID(), betRub);
            player.sendSystemMessage(Component.literal("§eНичья! Ставка возвращена."));
        } else {
            player.sendSystemMessage(Component.literal("§cВы проиграли " + betRub + "₽"));
        }
    }

    // ===== КОСТИ ДУЭЛЬ =====

    public static void diceDuel(ServerPlayer challenger, ServerPlayer target, int betRub) {
        if (!isCasinoEnabled()) {
            challenger.sendSystemMessage(Component.literal("§cКазино временно отключено."));
            return;
        }
        if (!isBetValid(betRub)) {
            challenger.sendSystemMessage(Component.literal("§cСтавка должна быть от " + ServerConfig.COMMON.casino.minBet.get() + " до " + ServerConfig.COMMON.casino.maxBet.get() + "₽."));
            return;
        }
        if (challenger.equals(target)) {
            challenger.sendSystemMessage(Component.literal("§cНельзя играть против себя!"));
            return;
        }
        // Зона казино не реализована, поэтому пропускаем пространственную проверку.
        // При желании добавьте метод isInCasinoZone, если создадите зоны.

        DiceDuelChallenge ch = new DiceDuelChallenge();
        ch.challenger = challenger.getUUID();
        ch.target = target.getUUID();
        ch.betRub = betRub;
        ch.timestamp = System.currentTimeMillis();

        activeDiceDuels.put(target.getUUID(), ch);

        challenger.sendSystemMessage(Component.literal("§6Вызов на дуэль в кости отправлен игроку " + target.getName().getString() + " на " + betRub + "₽"));
        target.sendSystemMessage(Component.literal("§6" + challenger.getName().getString() + " вызывает вас на дуэль в кости!\n" +
                "§eСтавка: " + betRub + "₽\n" +
                "§a/diceaccept - принять   §c/dicedeny - отказать"));

        scheduleCancelDice(target.getUUID());
    }

    public static void acceptDiceDuel(ServerPlayer player) {
        DiceDuelChallenge ch = activeDiceDuels.remove(player.getUUID());
        if (ch == null) {
            player.sendSystemMessage(Component.literal("§cУ вас нет активных вызовов!"));
            return;
        }
        ServerPlayer challenger = player.server.getPlayerList().getPlayer(ch.challenger);
        if (challenger == null) {
            player.sendSystemMessage(Component.literal("§cИгрок вышел из игры"));
            return;
        }

        if (!isCasinoEnabled()) {
            player.sendSystemMessage(Component.literal("§cКазино отключено. Вызов отменён."));
            challenger.sendSystemMessage(Component.literal("§cКазино отключено."));
            return;
        }

        var bank = BankSystem.get(player.level());
        if (!bank.transferMoney(ch.challenger, CASINO_BANK, ch.betRub) ||
                !bank.transferMoney(ch.target, CASINO_BANK, ch.betRub)) {
            player.sendSystemMessage(Component.literal("§cОшибка списания денег!"));
            return;
        }

        challenger.sendSystemMessage(Component.literal("§6Игрок принял вызов на дуэль!"));
        player.sendSystemMessage(Component.literal("§6Вы приняли вызов на дуэль!"));
        startDiceDuel(challenger, player, ch.betRub);
    }

    public static void denyDiceDuel(ServerPlayer player) {
        DiceDuelChallenge ch = activeDiceDuels.remove(player.getUUID());
        if (ch == null) {
            player.sendSystemMessage(Component.literal("§cУ вас нет активных вызовов!"));
            return;
        }
        ServerPlayer challenger = player.server.getPlayerList().getPlayer(ch.challenger);
        if (challenger != null) {
            challenger.sendSystemMessage(Component.literal("§7Игрок " + player.getName().getString() + " отказался от дуэли"));
        }
        player.sendSystemMessage(Component.literal("§7Вы отказались от дуэли"));
    }

    private static void startDiceDuel(ServerPlayer p1, ServerPlayer p2, int betRub) {
        if (!p1.isAlive() || !p2.isAlive()) return;
        int roll1 = (int) (Math.random() * 6) + 1;
        int roll2 = (int) (Math.random() * 6) + 1;
        p1.sendSystemMessage(Component.literal("§fВаш бросок: §6" + roll1 + "§f | Соперник: §6" + roll2));
        p2.sendSystemMessage(Component.literal("§fВаш бросок: §6" + roll2 + "§f | Соперник: §6" + roll1));

        var bank = BankSystem.get(p1.level());
        if (roll1 > roll2) {
            bank.transferMoney(CASINO_BANK, p1.getUUID(), betRub * 2L);
            p1.sendSystemMessage(Component.literal("§a🎉 Вы победили! +" + (betRub * 2) + "₽"));
            p2.sendSystemMessage(Component.literal("§cВы проиграли " + betRub + "₽"));
        } else if (roll2 > roll1) {
            bank.transferMoney(CASINO_BANK, p2.getUUID(), betRub * 2L);
            p2.sendSystemMessage(Component.literal("§a🎉 Вы победили! +" + (betRub * 2) + "₽"));
            p1.sendSystemMessage(Component.literal("§cВы проиграли " + betRub + "₽"));
        } else {
            bank.transferMoney(CASINO_BANK, p1.getUUID(), betRub);
            bank.transferMoney(CASINO_BANK, p2.getUUID(), betRub);
            p1.sendSystemMessage(Component.literal("§eНичья! Ставка возвращена"));
            p2.sendSystemMessage(Component.literal("§eНичья! Ставка возвращена"));
        }
    }

    // ===== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ =====

    private static void scheduleCancel(UUID targetId) {
        var server = RussianMoneyMod.getServer();
        if (server == null) return;
        // Здесь должна быть задержка. Пока что просто удаляем вызов, если цель не ответила сразу.
        // В реальности нужно использовать планировщик задач сервера.
        // Оставим как заглушку.
    }

    private static void scheduleCancelDice(UUID targetId) {
        // Аналогично
    }

    public static class CoinFlipChallenge {
        UUID challenger, target;
        int betRub, choice;
        long timestamp;
    }

    public static class DiceDuelChallenge {
        UUID challenger, target;
        int betRub;
        long timestamp;
    }
}