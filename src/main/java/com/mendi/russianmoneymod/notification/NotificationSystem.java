package com.mendi.russianmoneymod.notification;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class NotificationSystem {
    // Клиентский кэш уведомлений
    private static final List<NotificationData> activeNotifications = new ArrayList<>();
    private static int tickCounter = 0;

    /**
     * Отправить уведомление игроку
     */
    public static void sendNotification(ServerPlayer player, String title, String subtitle, NotificationType type) {
        sendNotification(player, title, subtitle, type, 80);
    }

    public static void sendNotification(ServerPlayer player, String title, String subtitle, NotificationType type, int durationTicks) {
        if (player == null) {
            RussianMoneyMod.LOGGER.warn("Попытка отправить уведомление null игроку");
            return;
        }
        String typeName = type != null ? type.name() : NotificationType.INFO.name();
        RussianMoneyMod.LOGGER.info("Отправка уведомления игроку {}: {} / {} ({})", 
            player.getName().getString(), title, subtitle, typeName);
        PacketDistributor.sendToPlayer(player, new NotificationPacket(title, subtitle, typeName, durationTicks));
    }

    /**
     * Отправить уведомление всем игрокам
     */
    public static void sendNotificationToAll(ServerPlayer player, String title, String subtitle, NotificationType type) {
        if (player.getServer() == null) return;
        for (ServerPlayer p : player.getServer().getPlayerList().getPlayers()) {
            sendNotification(p, title, subtitle, type);
        }
    }

    // ===== БАНКОВСКИЕ УВЕДОМЛЕНИЯ =====

    public static void notifyMoneyReceived(ServerPlayer player, int amount, String from) {
        sendNotification(player, 
            "💰 Получен перевод!",
            "Сумма: §a" + amount + "₽ §7от §e" + from,
            NotificationType.MONEY, 100
        );
    }

    public static void notifyMoneySent(ServerPlayer player, int amount, String to) {
        sendNotification(player,
            "💸 Перевод отправлен!",
            "Сумма: §c" + amount + "₽ §7кому: §e" + to,
            NotificationType.BANK, 100
        );
    }

    public static void notifyDeposit(ServerPlayer player, int amount) {
        sendNotification(player,
            "🏦 Пополнение счета",
            "Сумма: §a+" + amount + "₽",
            NotificationType.MONEY, 80
        );
    }

    public static void notifyWithdraw(ServerPlayer player, int amount) {
        sendNotification(player,
            "🏦 Снятие наличных",
            "Сумма: §c-" + amount + "₽",
            NotificationType.BANK, 80
        );
    }

    public static void notifyCardPurchased(ServerPlayer player, String cardType, int price) {
        String cardDisplay = switch (cardType) {
            case "Gold" -> "§6Золотая карта";
            case "Platinum" -> "§bПлатиновая карта";
            default -> "§7Обычная карта";
        };
        sendNotification(player,
            "💳 Покупка карты",
            cardDisplay + " §7за §c" + price + "₽",
            NotificationType.BANK, 100
        );
    }

    public static void notifyOffshoreCreated(ServerPlayer player, int cost) {
        sendNotification(player,
            "🏝️ Офшорный счет создан!",
            "Стоимость: §c" + cost + "₽",
            NotificationType.MONEY, 100
        );
    }

    public static void notifyOffshoreDeposit(ServerPlayer player, int amount, int commission) {
        sendNotification(player,
            "🏝️ Пополнение офшора",
            "Сумма: §a" + amount + "₽ §7(комиссия: §c" + commission + "₽§7)",
            NotificationType.MONEY, 80
        );
    }

    public static void notifyOffshoreWithdraw(ServerPlayer player, int amount, int commission) {
        sendNotification(player,
            "🏝️ Вывод с офшора",
            "Сумма: §a" + amount + "₽ §7(комиссия: §c" + commission + "₽§7)",
            NotificationType.BANK, 80
        );
    }

    public static void notifyAccountFrozen(ServerPlayer player, String reason, int hours) {
        sendNotification(player,
            "🔒 Счет заблокирован!",
            "Причина: §7" + reason + " §7на §c" + hours + " ч",
            NotificationType.ERROR, 120
        );
    }

    public static void notifyAccountUnfrozen(ServerPlayer player) {
        sendNotification(player,
            "🔓 Счет разблокирован!",
            "Вы снова можете пользоваться банком",
            NotificationType.SUCCESS, 80
        );
    }

    public static void notifyInsufficientFunds(ServerPlayer player, int needed) {
        sendNotification(player,
            "❌ Недостаточно средств!",
            "Нужно: §c" + needed + "₽",
            NotificationType.ERROR, 60
        );
    }

    public static void notifyTaxPaid(ServerPlayer player, int amount, String taxName) {
        sendNotification(player,
            "📋 Оплачен налог",
            taxName + " §7- §c" + amount + "₽",
            NotificationType.TAX, 80
        );
    }

    public static void notifyTaxOverdue(ServerPlayer player, int amount, String taxName) {
        sendNotification(player,
            "⚠️ Просрочка налога!",
            taxName + " §7долг: §c" + amount + "₽",
            NotificationType.WARNING, 100
        );
    }

    // ===== МАРКЕТПЛЕЙС УВЕДОМЛЕНИЯ =====

    public static void notifyItemSold(ServerPlayer player, String itemName, int amount, int price) {
        sendNotification(player,
            "📦 Товар продан!",
            "§e" + itemName + " §7x" + amount + " §7за §a" + price + "₽",
            NotificationType.MONEY, 100
        );
    }

    public static void notifyItemBought(ServerPlayer player, String itemName, int amount, int price) {
        sendNotification(player,
            "🛒 Товар куплен!",
            "§e" + itemName + " §7x" + amount + " §7за §c" + price + "₽",
            NotificationType.BANK, 100
        );
    }

    public static void notifyItemListed(ServerPlayer player, String itemName, int amount, int price) {
        sendNotification(player,
            "📤 Товар выставлен!",
            "§e" + itemName + " §7x" + amount + " §7за §a" + price + "₽ шт.",
            NotificationType.INFO, 80
        );
    }

    public static void notifySellerBlocked(ServerPlayer player) {
        sendNotification(player,
            "🚫 Вы заблокированы!",
            "Вам запрещено выставлять товары",
            NotificationType.ERROR, 100
        );
    }

    public static void notifySellerUnblocked(ServerPlayer player) {
        sendNotification(player,
            "✅ Вы разблокированы!",
            "Вам разрешено выставлять товары",
            NotificationType.SUCCESS, 80
        );
    }

    public static void notifyItemRemoved(ServerPlayer player, String itemName) {
        sendNotification(player,
            "📤 Товар снят",
            "§e" + itemName + " §7снят с продажи",
            NotificationType.INFO, 80
        );
    }

    // ===== ПОЛИЦЕЙСКИЕ УВЕДОМЛЕНИЯ =====

    public static void notifyArrest(ServerPlayer officer, ServerPlayer suspect, int minutes, String reason) {
        sendNotification(officer,
            "👮 АРЕСТ!",
            "§e" + suspect.getName().getString() + " §7посажен на §c" + minutes + " мин",
            NotificationType.POLICE, 100
        );
        
        sendNotification(suspect,
            "⛓️ ВЫ АРЕСТОВАНЫ!",
            "Срок: §c" + minutes + " мин §7причина: §f" + reason,
            NotificationType.CRIMINAL, 120
        );
    }

    public static void notifyWantedAdded(ServerPlayer suspect, int stars, String reason) {
        String starsDisplay = "⭐".repeat(Math.min(stars, 6));
        sendNotification(suspect,
            "⚠️ ВЫ В РОЗЫСКЕ!",
            starsDisplay + " §7" + stars + "★ §7причина: §f" + reason,
            NotificationType.CRIMINAL, 120
        );
    }

    public static void notifyWantedRemoved(ServerPlayer player) {
        sendNotification(player,
            "✅ Розыск снят!",
            "Вы больше не в розыске",
            NotificationType.SUCCESS, 80
        );
    }

    public static void notifyPoliceShiftStart(ServerPlayer player, String rank) {
        sendNotification(player,
            "👮 Смена началась!",
            "Ранг: §e" + rank,
            NotificationType.POLICE, 80
        );
    }

    public static void notifyPoliceShiftEnd(ServerPlayer player, int arrests, int earned) {
        sendNotification(player,
            "👮 Смена завершена!",
            "Арестов: §e" + arrests + " §7заработано: §a" + earned + "₽",
            NotificationType.POLICE, 100
        );
    }

    public static void notifyCuffed(ServerPlayer suspect, ServerPlayer officer) {
        sendNotification(suspect,
            "⛓️ НАРУЧНИКИ!",
            "Вас заковал §e" + officer.getName().getString(),
            NotificationType.CRIMINAL, 100
        );
        sendNotification(officer,
            "🔗 Наручники надеты",
            "На §e" + suspect.getName().getString(),
            NotificationType.POLICE, 80
        );
    }

    public static void notifyUncuffed(ServerPlayer player) {
        sendNotification(player,
            "🔓 Наручники сняты!",
            "Вы свободны",
            NotificationType.SUCCESS, 80
        );
    }

    public static void notifyPickpocketSuccess(ServerPlayer thief, ServerPlayer victim) {
        sendNotification(thief,
            "🔓 ВЗЛОМ УСПЕШЕН!",
            "Наручники сняты с §e" + victim.getName().getString(),
            NotificationType.SUCCESS, 100
        );
        sendNotification(victim,
            "⚠️ НАРУЧНИКИ ВЗЛОМАНЫ!",
            "Их взломал §e" + thief.getName().getString(),
            NotificationType.CRIMINAL, 100
        );
    }

    // ===== ФРАКЦИОННЫЕ УВЕДОМЛЕНИЯ =====

    public static void notifyFactionJoin(ServerPlayer player, String factionName) {
        sendNotification(player,
            "⚔️ Вступление во фракцию!",
            "Вы присоединились к §e" + factionName,
            NotificationType.FACTION, 100
        );
    }

    public static void notifyFactionLeave(ServerPlayer player, String factionName) {
        sendNotification(player,
            "⚔️ Выход из фракции",
            "Вы покинули §e" + factionName,
            NotificationType.FACTION, 80
        );
    }

    public static void notifyFactionInvite(ServerPlayer player, String factionName, String invitedBy) {
        sendNotification(player,
            "📩 Приглашение во фракцию!",
            "§e" + invitedBy + " §7приглашает вас в §e" + factionName,
            NotificationType.FACTION, 100
        );
    }

    public static void notifyFactionSalary(ServerPlayer player, int amount, String factionName) {
        sendNotification(player,
            "💰 Зарплата от фракции!",
            "§e" + factionName + " §7- §a+" + amount + "₽",
            NotificationType.MONEY, 80
        );
    }

    // ===== ТЮРЬМА УВЕДОМЛЕНИЯ =====

    public static void notifyJailed(ServerPlayer player, int minutes, String reason) {
        sendNotification(player,
            "⛓️ ВЫ В ТЮРЬМЕ!",
            "Срок: §c" + minutes + " мин §7причина: §f" + reason,
            NotificationType.CRIMINAL, 120
        );
    }

    public static void notifyReleased(ServerPlayer player, boolean byAdmin) {
        sendNotification(player,
            "🎉 ВЫ ОСВОБОЖДЕНЫ!",
            byAdmin ? "Досрочное освобождение" : "Срок истек",
            NotificationType.SUCCESS, 100
        );
    }

    public static void notifyEscape(ServerPlayer player) {
        sendNotification(player,
            "🏃 ПОБЕГ!",
            "Вы сбежали из тюрьмы! +3★ розыска",
            NotificationType.CRIMINAL, 120
        );
        if (player.getServer() != null) {
            for (ServerPlayer p : player.getServer().getPlayerList().getPlayers()) {
                if (!p.equals(player)) {
                    sendNotification(p,
                        "⚠️ ПОБЕГ ИЗ ТЮРЬМЫ!",
                        "§e" + player.getName().getString() + " §7совершил побег!",
                        NotificationType.POLICE, 80
                    );
                }
            }
        }
    }

    // ===== РАБОТЫ УВЕДОМЛЕНИЯ =====

    public static void notifyJobStart(ServerPlayer player, String jobName) {
        sendNotification(player,
            "💼 Работа начата!",
            "Вы начали работать: §e" + jobName,
            NotificationType.INFO, 80
        );
    }

    public static void notifyJobEnd(ServerPlayer player, String jobName, int earned) {
        sendNotification(player,
            "💼 Работа завершена!",
            "§e" + jobName + " §7- заработано: §a" + earned + "₽",
            NotificationType.MONEY, 100
        );
    }

    public static void notifyJobLevelUp(ServerPlayer player, String jobName, int newLevel) {
        sendNotification(player,
            "⬆️ УРОВЕНЬ ПОВЫШЕН!",
            "§e" + jobName + " §7теперь §a" + newLevel + " §7уровень",
            NotificationType.SUCCESS, 120
        );
    }

    // ===== КРИПТО УВЕДОМЛЕНИЯ =====

    public static void notifyCryptoBuy(ServerPlayer player, String currency, double amount, double price) {
        sendNotification(player,
            "₿ Покупка криптовалюты",
            "Куплено §e" + String.format("%.4f", amount) + " " + currency + " §7за §a" + String.format("%.2f", price) + "₽",
            NotificationType.CRYPTO, 80
        );
    }

    public static void notifyCryptoSell(ServerPlayer player, String currency, double amount, double price) {
        sendNotification(player,
            "₿ Продажа криптовалюты",
            "Продано §e" + String.format("%.4f", amount) + " " + currency + " §7за §a" + String.format("%.2f", price) + "₽",
            NotificationType.CRYPTO, 80
        );
    }

    public static void notifyCryptoCrash(String currency, double changePercent) {
        if (RussianMoneyMod.getServer() == null) return;
        for (ServerPlayer player : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
            sendNotification(player,
                "📉 КРИПТОКРИЗИС!",
                "§e" + currency + " §7упал на §c" + String.format("%.1f", Math.abs(changePercent)) + "%",
                NotificationType.ERROR, 100
            );
        }
    }

    public static void notifyCryptoPump(String currency, double changePercent) {
        if (RussianMoneyMod.getServer() == null) return;
        for (ServerPlayer player : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
            sendNotification(player,
                "📈 РЫНОК РАСТЁТ!",
                "§e" + currency + " §7вырос на §a" + String.format("%.1f", changePercent) + "%",
                NotificationType.SUCCESS, 80
            );
        }
    }

    // ===== ПАСПОРТ УВЕДОМЛЕНИЯ =====

    public static void notifyPassportIssued(ServerPlayer player) {
        sendNotification(player,
            "📋 Паспорт выдан!",
            "Используйте ПКМ по паспорту",
            NotificationType.INFO, 80
        );
    }

    // ===== БАНДИТЫ/ВЕРЁВКА УВЕДОМЛЕНИЯ =====

    public static void notifyTied(ServerPlayer victim, ServerPlayer bandit) {
        sendNotification(victim,
            "🪢 ВАС СВЯЗАЛИ!",
            "Вас связал §e" + bandit.getName().getString(),
            NotificationType.CRIMINAL, 100
        );
        sendNotification(bandit,
            "🪢 Игрок связан!",
            "Связан §e" + victim.getName().getString(),
            NotificationType.CRIMINAL, 80
        );
    }

    public static void notifyUntied(ServerPlayer player) {
        sendNotification(player,
            "🪢 Вы освободились!",
            "Верёвки сняты",
            NotificationType.SUCCESS, 80
        );
    }

    // ===== КЛИЕНТСКИЕ МЕТОДЫ =====

    public static void addNotification(String title, String subtitle, NotificationType type, int durationTicks) {
        RussianMoneyMod.LOGGER.info("Добавлено уведомление на клиенте: {} / {}", title, subtitle);
        activeNotifications.add(new NotificationData(title, subtitle, type, durationTicks));
        if (activeNotifications.size() > 10) {
            activeNotifications.remove(0);
        }
    }

    public static void tick() {
        tickCounter++;
        activeNotifications.removeIf(notif -> notif.getDurationTicks() < tickCounter);
        if (tickCounter > 200) {
            tickCounter = 0;
        }
    }

    public static List<NotificationData> getActiveNotifications() {
        return new ArrayList<>(activeNotifications);
    }

    public static void clearAll() {
        activeNotifications.clear();
    }
}