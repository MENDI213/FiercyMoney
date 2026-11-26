package com.mendi.russianmoneymod.bank.command;

import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.bank.item.BankCardItem;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.items.ModItems;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class BankCommand {
    private BankCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bank")
                .then(Commands.literal("balance")
                        .executes(ctx -> balance(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("balanceof")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> balanceOf(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))
                        .then(Commands.argument("offline_player", StringArgumentType.word())
                                .executes(ctx -> balanceOfOffline(ctx.getSource(), StringArgumentType.getString(ctx, "offline_player")))))
                .then(Commands.literal("transfer")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                        .executes(ctx -> transfer(
                                                ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "player"),
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("top")
                        .executes(ctx -> top(ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("limit", IntegerArgumentType.integer(1, 50))
                                .executes(ctx -> topWithLimit(
                                        ctx.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(ctx, "limit")))))
                // Admin
                .then(Commands.literal("givemoney")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> giveMoney(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                IntegerArgumentType.getInteger(ctx, "amount"))))))
                .then(Commands.literal("take")
                    .requires(s -> s.hasPermission(2))
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                            .executes(ctx -> {
                                ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                return takeMoney(admin, target, amount);
                            }))))
                .then(Commands.literal("freeze")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("hours", IntegerArgumentType.integer(1, 720))
                                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                                .executes(ctx -> freeze(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        IntegerArgumentType.getInteger(ctx, "hours"),
                                                        StringArgumentType.getString(ctx, "reason")))))))
                .then(Commands.literal("unfreeze")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> unfreeze(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
        );

        dispatcher.register(Commands.literal("issuecard")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    ServerPlayer issuer = ctx.getSource().getPlayerOrException();
                    return issueCard(issuer, issuer);
                })
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> issueCard(ctx.getSource().getPlayerOrException(),
                                EntityArgument.getPlayer(ctx, "target")))));

        dispatcher.register(Commands.literal("createaccount")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    BankSystem bank = BankSystem.get(player.level());
                    if (bank.hasAccount(player.getUUID())) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ У вас уже есть счёт!"));
                        return 0;
                    }
                    bank.getOrCreateAccount(player.getUUID());
                    bank.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Банковский счёт создан!"), true);
                    return 1;
                }));

        dispatcher.register(Commands.literal("setbalance")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("player", StringArgumentType.word())
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                .executes(ctx -> {
                                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                    return BankSystem.get(admin.level()).setBalanceOffline(
                                            StringArgumentType.getString(ctx, "player"),
                                            IntegerArgumentType.getInteger(ctx, "amount"), admin) ? 1 : 0;
                                }))));
    }

    private static int giveMoney(CommandSourceStack source, ServerPlayer target, int amount) {
        BankSystem bank = BankSystem.get(target.level());
        var account = bank.getOrCreateAccount(target.getUUID());
        account.deposit(amount);
        bank.setDirty();
        source.sendSuccess(() -> Component.literal("§a✓ Выдано " + amount + "₽ игроку " + target.getName().getString()), true);
        target.sendSystemMessage(Component.literal("§aАдминистратор выдал вам " + amount + "₽"));
        return 1;
    }

    private static int takeMoney(ServerPlayer admin, ServerPlayer target, int amount) {
        var bank = BankSystem.get(target.level());
        var account = bank.getAccount(target.getUUID());
        if (account == null) return fail(admin, "§c✖ У игрока нет банковского счета!");
        if (account.getBalance() < amount) return fail(admin, "§c✖ У игрока недостаточно средств!");
        if (!account.withdrawPayment(admin, amount)) return fail(admin, "§c✖ Не удалось списать средства!");
        bank.setDirty();
        admin.sendSystemMessage(Component.literal("§a✓ Списано " + amount + "₽ со счета игрока " + target.getName().getString()));
        target.sendSystemMessage(Component.literal("§cАдминистратор списал с вашего счета " + amount + "₽. Баланс: " + account.getBalance() + "₽"));
        return 1;
    }

    private static int freeze(CommandSourceStack source, ServerPlayer target, int hours, String reason) {
        BankSystem bank = BankSystem.get(target.level());
        var account = bank.getAccount(target.getUUID());
        if (account == null) return fail(source, "§c✖ У игрока нет банковского счета!");
        account.freeze(source.getDisplayName().getString(), hours, reason);
        bank.setDirty();
        source.sendSuccess(() -> Component.literal("§a✓ Счёт " + target.getName().getString() + " заморожен на " + hours + " ч. Причина: " + reason), true);
        target.sendSystemMessage(Component.literal("§cВаш банковский счёт заморожен на " + hours + " ч. Причина: " + reason));
        return 1;
    }

    private static int unfreeze(CommandSourceStack source, ServerPlayer target) {
        BankSystem bank = BankSystem.get(target.level());
        var account = bank.getAccount(target.getUUID());
        if (account == null) return fail(source, "§c✖ У игрока нет банковского счета!");
        account.unfreeze();
        bank.setDirty();
        source.sendSuccess(() -> Component.literal("§a✓ Счёт игрока " + target.getName().getString() + " разблокирован"), true);
        target.sendSystemMessage(Component.literal("§a✓ Ваш банковский счёт разблокирован администратором!"));
        return 1;
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }

    private static int fail(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message));
        return 0;
    }

    private static int issueCard(ServerPlayer issuer, ServerPlayer target) {
        var bank = BankSystem.get(target.level());
        var account = bank.getOrCreateAccount(target.getUUID());

        // Выдаём Standart карту (обычную)
        ItemStack card = new ItemStack(ModItems.BANK_CARD_STANDART.get());
        BankCardItem.setOwner(card, target.getUUID());

        if (target.getInventory().add(card)) {
            issuer.sendSystemMessage(Component.literal("§a✓ Карта выдана игроку " + target.getName().getString()));
            if (!issuer.equals(target)) {
                target.sendSystemMessage(Component.literal("§a✓ Вы получили банковскую карту от администратора."));
            }
        } else {
            target.drop(card, false);
            issuer.sendSystemMessage(Component.literal("§a✓ Карта упала на землю (инвентарь " + target.getName().getString() + " полон)"));
        }
        return 1;
    }

    // Остальные методы без изменений...
    private static int balance(ServerPlayer player) {
        var bank = BankSystem.get(player.level());
        var acc = bank.getAccount(player.getUUID());

        if (acc == null) {
            player.sendSystemMessage(Component.literal("§c✖ У вас нет счёта. Используйте /createaccount или /issuecard"));
            return 0;
        }

        int cash = 0;
        for (ItemStack stack : player.getInventory().items) {
            cash += EconomyUtils.getValue(stack) * stack.getCount();
        }

        player.sendSystemMessage(Component.literal("§f┌────────────────────────────┐"));
        player.sendSystemMessage(Component.literal(String.format("§f│ §7На счету: §a%,d₽         §f│", acc.getBalance())));
        player.sendSystemMessage(Component.literal(String.format("§f│ §7Наличные: §a%,d₽         §f│", cash)));
        player.sendSystemMessage(Component.literal(String.format("§f│ §7Всего: §e%,d₽           §f│", acc.getBalance() + cash)));
        player.sendSystemMessage(Component.literal("§f├────────────────────────────┤"));
        player.sendSystemMessage(Component.literal("§f│ §7Номер счета: §e" + acc.getAccountNumber() + " §f│"));
        player.sendSystemMessage(Component.literal("§f└────────────────────────────┘"));
        player.sendSystemMessage(Component.literal(""));

        return 1;
    }

    private static int balanceOf(CommandSourceStack source, ServerPlayer target) {
        var bank = BankSystem.get(source.getLevel());
        var acc = bank.getAccount(target.getUUID());

        if (acc == null) {
            source.sendFailure(Component.literal("§c✖ У игрока нет банковского счета!"));
            return 0;
        }

        source.sendSuccess(() ->
                Component.literal(String.format(
                        "\n§6§l╔══════════════════════════╗\n" +
                                "§6§l║   БАЛАНС ИГРОКА %s   §6§l║\n" +
                                "§6§l╚══════════════════════════╝\n" +
                                "§f┌────────────────────────────┐\n" +
                                "§f│ §7Игрок: §e%-20s §f│\n" +
                                "§f│ §7Баланс: §a%,d₽             §f│\n" +
                                "§f│ §7Статус: §aОнлайн          §f│\n" +
                                "§f│ §7Счет: §e%s §f│\n" +
                                "§f└────────────────────────────┘\n",
                        target.getName().getString(),
                        target.getName().getString(),
                        acc.getBalance(),
                        acc.getAccountNumber()
                )), false);
        return 1;
    }

    private static int balanceOfOffline(CommandSourceStack source, String playerName) {
        var server = source.getServer();
        var bank = BankSystem.get(source.getLevel());

        Optional<com.mojang.authlib.GameProfile> profile = server.getProfileCache().get(playerName);
        if (profile.isEmpty()) {
            source.sendFailure(Component.literal("§c✖ Игрок с ником '" + playerName + "' не найден!"));
            return 0;
        }

        UUID playerId = profile.get().getId();
        var acc = bank.getAccount(playerId);

        if (acc == null) {
            source.sendFailure(Component.literal("§c✖ У игрока нет банковского счета!"));
            return 0;
        }

        source.sendSuccess(() ->
                Component.literal(String.format(
                        "\n§6§l╔══════════════════════════╗\n" +
                                "§6§l║   БАЛАНС ИГРОКА %s   §6§l║\n" +
                                "§6§l╚══════════════════════════╝\n" +
                                "§f┌────────────────────────────┐\n" +
                                "§f│ §7Игрок: §e%-20s §f│ §7(оффлайн)\n" +
                                "§f│ §7Баланс: §a%,d₽             §f│\n" +
                                "§f│ §7Счет: §e%s §f│\n" +
                                "§f└────────────────────────────┘\n",
                        playerName,
                        playerName,
                        acc.getBalance(),
                        acc.getAccountNumber()
                )), false);
        return 1;
    }

    private static int transfer(ServerPlayer from, String toName, int rubles) {
        if (rubles <= 0) {
            from.sendSystemMessage(Component.literal("§c✖ Сумма должна быть положительной!"));
            return 0;
        }

        if (rubles > 1_000_000) {
            from.sendSystemMessage(Component.literal("§c✖ Максимальная сумма перевода - 1 млн ₽"));
            return 0;
        }

        var server = from.getServer();
        var bank = BankSystem.get(from.level());

        UUID toId = null;
        String toDisplayName = toName;
        ServerPlayer toPlayer = null;

        toPlayer = server.getPlayerList().getPlayerByName(toName);
        if (toPlayer != null) {
            toId = toPlayer.getUUID();
            toDisplayName = toPlayer.getName().getString();
        } else {
            Optional<com.mojang.authlib.GameProfile> profile = server.getProfileCache().get(toName);
            if (profile.isPresent()) {
                toId = profile.get().getId();
                toDisplayName = profile.get().getName();
            }
        }

        if (toId == null) {
            from.sendSystemMessage(Component.literal("§c✖ Игрок '" + toName + "' не найден!"));
            return 0;
        }

        if (from.getUUID().equals(toId)) {
            from.sendSystemMessage(Component.literal("§c✖ Нельзя переводить самому себе!"));
            return 0;
        }

        var fromAcc = bank.getAccount(from.getUUID());
        if (fromAcc == null) {
            from.sendSystemMessage(Component.literal("§c✖ У вас нет банковского счета!"));
            return 0;
        }

        if (fromAcc.getBalance() < rubles) {
            from.sendSystemMessage(Component.literal(String.format(
                    "§c✖ Недостаточно средств! Баланс: %,d₽", fromAcc.getBalance()
            )));
            return 0;
        }

        if (bank.transferMoney(from.getUUID(), toId, rubles, from)) {
            from.sendSystemMessage(Component.literal(""));
            from.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
            from.sendSystemMessage(Component.literal("§a§l║       ПЕРЕВОД УСПЕШЕН     ║"));
            from.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
            from.sendSystemMessage(Component.literal("§f┌────────────────────────────┐"));
            from.sendSystemMessage(Component.literal(String.format(
                    "§f│ §7Кому: §e%-20s §f│", toDisplayName + (toPlayer == null ? " (оффлайн)" : "")
            )));
            from.sendSystemMessage(Component.literal(String.format(
                    "§f│ §7Сумма: §a%,d₽             §f│", rubles
            )));

            var updatedAcc = bank.getAccount(from.getUUID());
            from.sendSystemMessage(Component.literal(String.format(
                    "§f│ §7Баланс: §a%,d₽             §f│", updatedAcc.getBalance()
            )));
            from.sendSystemMessage(Component.literal("§f└────────────────────────────┘"));
            from.sendSystemMessage(Component.literal(""));

            if (toPlayer != null) {
                toPlayer.sendSystemMessage(Component.literal(""));
                toPlayer.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
                toPlayer.sendSystemMessage(Component.literal("§a§l║      ПОЛУЧЕН ПЕРЕВОД      ║"));
                toPlayer.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
                toPlayer.sendSystemMessage(Component.literal("§f┌────────────────────────────┐"));
                toPlayer.sendSystemMessage(Component.literal(String.format(
                        "§f│ §7От: §e%-20s §f│", from.getName().getString()
                )));
                toPlayer.sendSystemMessage(Component.literal(String.format(
                        "§f│ §7Сумма: §a+%,d₽           §f│", rubles
                )));

                var toAcc = bank.getAccount(toId);
                toPlayer.sendSystemMessage(Component.literal(String.format(
                        "§f│ §7Баланс: §a%,d₽             §f│", toAcc.getBalance()
                )));
                toPlayer.sendSystemMessage(Component.literal("§f└────────────────────────────┘"));
                toPlayer.sendSystemMessage(Component.literal(""));
            }

            return 1;
        }
        return 0;
    }

    private static int info(ServerPlayer player) {
        var bank = BankSystem.get(player.level());
        var acc = bank.getAccount(player.getUUID());

        if (acc == null) {
            player.sendSystemMessage(Component.literal("§c✖ У вас нет счета."));
            return 0;
        }

        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal(String.format(
                "§f│ §7Номер счета:          §f│\n" +
                        "§f│ §e%s §f│", acc.getAccountNumber()
        )));
        player.sendSystemMessage(Component.literal(String.format(
                "§f│ §7Баланс: §a%,d₽             §f│", acc.getBalance()
        )));
        player.sendSystemMessage(Component.literal(String.format(
                "§f│ §7ID счета: §7%s  §f│", acc.getAccountId().toString().substring(0, 8) + "..."
        )));
        player.sendSystemMessage(Component.literal(String.format(
                "§f│ §7Статус: %s          §f│", (acc.isActive() ? "§aАктивен" : "§cЗаблокирован")
        )));
        player.sendSystemMessage(Component.literal(""));

        return 1;
    }

    private static int top(ServerPlayer player) {
        return topWithLimit(player, 10);
    }

    private static int topWithLimit(ServerPlayer player, int limit) {
        var bank = BankSystem.get(player.level());
        var topPlayers = bank.getTopPlayers(limit);

        if (topPlayers.isEmpty()) {
            player.sendSystemMessage(Component.literal("§7На сервере пока нет банковских счетов"));
            return 0;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("\n§6§l╔════════════════════════════════════╗\n");
        sb.append("§6§l║        ТОП БОГАЧЕЙ СЕРВЕРА        ║\n");
        sb.append("§6§l╚════════════════════════════════════╝\n");

        int place = 1;
        for (Map.Entry<UUID, Long> entry : topPlayers) {
            String name = bank.getPlayerName(entry.getKey());
            long balance = entry.getValue();

            String medal;
            if (place == 1) medal = "§e§l👑";
            else if (place == 2) medal = "§7§l🥈";
            else if (place == 3) medal = "§6§l🥉";
            else medal = "§f" + place + ".";

            sb.append(String.format(
                    "§f┌──────────────────────────────────┐\n" +
                            "§f│ %s §f%-20s §a%,d₽  §f│\n" +
                            "§f└──────────────────────────────────┘\n",
                    medal, name, balance
            ));

            place++;
        }

        player.sendSystemMessage(Component.literal(sb.toString()));
        return 1;
    }
}