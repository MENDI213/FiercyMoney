package com.mendi.russianmoneymod.bank.command;

import com.mendi.russianmoneymod.bank.crypto.CryptoManager;
import com.mendi.russianmoneymod.bank.crypto.CryptoManager.CryptoCurrency;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

public final class CryptoCommand {
    private CryptoCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("crypto")
                .then(Commands.literal("prices").executes(ctx -> prices(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("buy")
                        .then(Commands.argument("currency", StringArgumentType.word())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.000001D))
                                        .executes(ctx -> trade(ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "currency"),
                                                DoubleArgumentType.getDouble(ctx, "amount"), true)))))
                .then(Commands.literal("sell")
                        .then(Commands.argument("currency", StringArgumentType.word())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.000001D))
                                        .executes(ctx -> trade(ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "currency"),
                                                DoubleArgumentType.getDouble(ctx, "amount"), false)))))
                .then(Commands.literal("portfolio").executes(ctx -> portfolio(ctx.getSource().getPlayerOrException())))
        );

        dispatcher.register(Commands.literal("cryptoadmin")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("add")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.00000001D))
                                        .then(Commands.argument("volatility", DoubleArgumentType.doubleArg(1D, 100D))
                                                .then(Commands.argument("fake", BoolArgumentType.bool())
                                                        .executes(ctx -> add(ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "name"),
                                                                DoubleArgumentType.getDouble(ctx, "price"),
                                                                DoubleArgumentType.getDouble(ctx, "volatility"),
                                                                BoolArgumentType.getBool(ctx, "fake"))))))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> remove(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("setprice")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .then(Commands.argument("price", DoubleArgumentType.doubleArg(0.00000001D))
                                        .executes(ctx -> setPrice(ctx.getSource(), StringArgumentType.getString(ctx, "name"),
                                                DoubleArgumentType.getDouble(ctx, "price"))))))
                .then(Commands.literal("setvolatility")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .then(Commands.argument("volatility", DoubleArgumentType.doubleArg(1D, 100D))
                                        .executes(ctx -> setVolatility(ctx.getSource(), StringArgumentType.getString(ctx, "name"),
                                                DoubleArgumentType.getDouble(ctx, "volatility"))))))
                .then(Commands.literal("crash")
                        .then(Commands.argument("percent", DoubleArgumentType.doubleArg(1D, 95D))
                                .executes(ctx -> forceMove(ctx.getSource(), -DoubleArgumentType.getDouble(ctx, "percent")))))
                .then(Commands.literal("pump")
                        .then(Commands.argument("percent", DoubleArgumentType.doubleArg(1D, 200D))
                                .executes(ctx -> forceMove(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "percent")))))
        );

        dispatcher.register(Commands.literal("cryptoreset")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> reset(ctx.getSource(), StringArgumentType.getString(ctx, "name")))));

        dispatcher.register(Commands.literal("cryptoresetall")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> resetAll(ctx.getSource())));
    }

    private static int prices(ServerPlayer player) {
        CryptoManager cm = CryptoManager.get(player.level());
        player.sendSystemMessage(Component.literal("§6§lКРИПТОВАЛЮТЫ"));
        for (CryptoCurrency c : cm.getCurrencies().values()) {
            if (!c.isActive) continue;
            String type = c.isFake ? " §c[Фейк]" : " §a[Реальная]";
            player.sendSystemMessage(Component.literal("§e" + c.name + type + " §7— §a" + c.getFormattedPrice() + "₽ §7(" + String.format("%+.2f", c.change24h) + "%)"));
        }
        return 1;
    }

    private static int trade(ServerPlayer player, String currency, double amount, boolean buy) {
        boolean ok = buy ? CryptoManager.get(player.level()).buyCrypto(player, currency, amount)
                         : CryptoManager.get(player.level()).sellCrypto(player, currency, amount);
        return ok ? 1 : 0;
    }

    private static int portfolio(ServerPlayer player) {
        CryptoManager cm = CryptoManager.get(player.level());
        Map<String, Double> holdings = cm.getAllHoldings(player.getUUID());
        if (holdings.isEmpty()) {
            player.sendSystemMessage(Component.literal("§7У вас нет криптовалюты."));
            return 1;
        }
        player.sendSystemMessage(Component.literal("§6§lПОРТФЕЛЬ §7— §a" + String.format("%.2f", cm.getTotalPortfolioValue(player.getUUID())) + "₽"));
        for (Map.Entry<String, Double> e : holdings.entrySet()) {
            CryptoCurrency c = cm.getCurrency(e.getKey());
            if (c != null) player.sendSystemMessage(Component.literal("§e" + c.name + " §7× " + String.format("%.8f", e.getValue()) + " §7= §a" + String.format("%.2f", e.getValue() * c.price) + "₽"));
        }
        return 1;
    }

    private static int add(CommandSourceStack source, String name, double price, double volatility, boolean fake) {
        CryptoManager cm = CryptoManager.get(source.getLevel());
        if (!cm.addCurrency(name, price, volatility, fake)) return fail(source, "§c✖ Не удалось добавить криптовалюту. Проверьте название и параметры.");
        source.sendSuccess(() -> Component.literal("§a✓ Криптовалюта " + name + " добавлена."), true);
        return 1;
    }

    private static int remove(CommandSourceStack source, String name) {
        if (!CryptoManager.get(source.getLevel()).removeCurrency(name)) return fail(source, "§c✖ Валюта не найдена или является встроенной реальной валютой.");
        source.sendSuccess(() -> Component.literal("§a✓ Криптовалюта " + name + " удалена."), true);
        return 1;
    }

    private static int setPrice(CommandSourceStack source, String name, double price) {
        if (!CryptoManager.get(source.getLevel()).setCurrencyPrice(name, price)) return fail(source, "§c✖ Не удалось установить цену.");
        source.sendSuccess(() -> Component.literal("§a✓ Цена " + name + " установлена: §e" + String.format("%.8f", price) + "₽"), true);
        return 1;
    }

    private static int setVolatility(CommandSourceStack source, String name, double volatility) {
        if (!CryptoManager.get(source.getLevel()).setCurrencyVolatility(name, volatility)) return fail(source, "§c✖ Криптовалюта не найдена.");
        source.sendSuccess(() -> Component.literal("§a✓ Волатильность " + name + " установлена: §e" + String.format("%.2f", Math.min(volatility, 30D)) + "%"), true);
        return 1;
    }

    private static int forceMove(CommandSourceStack source, double percent) {
        CryptoManager.get(source.getLevel()).forceUpdatePrices(percent);
        String word = percent < 0 ? "обвалены" : "подняты";
        source.sendSuccess(() -> Component.literal("§a✓ Все криптовалюты " + word + " на " + String.format("%.2f", Math.abs(percent)) + "% с учётом защитных границ."), true);
        return 1;
    }

    private static int reset(CommandSourceStack source, String name) {
        CryptoManager cm = CryptoManager.get(source.getLevel());
        CryptoCurrency c = cm.getCurrency(name);
        if (c == null) return fail(source, "§c✖ Криптовалюта не найдена.");
        double initial = c.initialPrice;
        if (!cm.resetToInitialPrice(name)) return fail(source, "§c✖ Не удалось сбросить цену.");
        source.sendSuccess(() -> Component.literal("§a✓ " + name + " сброшена к начальной цене §e" + String.format("%.8f", initial) + "₽."), true);
        return 1;
    }

    private static int resetAll(CommandSourceStack source) {
        int count = CryptoManager.get(source.getLevel()).resetAllToInitialPrice();
        final int result = count;
        source.sendSuccess(() -> Component.literal("§a✓ Сброшено криптовалют: " + result + "."), true);
        return 1;
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }
}
