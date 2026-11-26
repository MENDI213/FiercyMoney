// Файл: PrisonCommand.java
package com.mendi.russianmoneymod.jail.command;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.PrisonConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class PrisonCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("prison")
            .requires(s -> s.hasPermission(2))

            // Настройка количества кликов
            .then(Commands.literal("setclicks")
                .then(Commands.argument("clicks", IntegerArgumentType.integer(1, 1000))
                    .executes(ctx -> {
                        int clicks = IntegerArgumentType.getInteger(ctx, "clicks");
                        PrisonConfig config = PrisonConfig.get(ctx.getSource().getLevel());
                        config.setClicksNeeded(clicks);

                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Количество кликов установлено: §e" + clicks), true);
                        return 1;
                    })))

            // Настройка базового шанса
            .then(Commands.literal("setbasechance")
                .then(Commands.argument("chance", IntegerArgumentType.integer(1, 100))
                    .executes(ctx -> {
                        int chance = IntegerArgumentType.getInteger(ctx, "chance");
                        PrisonConfig config = PrisonConfig.get(ctx.getSource().getLevel());
                        config.setBaseChance(chance);

                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Базовый шанс установлен: §e" + chance + "%"), true);
                        return 1;
                    })))

            // Настройка максимального шанса
            .then(Commands.literal("setmaxchance")
                .then(Commands.argument("chance", IntegerArgumentType.integer(1, 100))
                    .executes(ctx -> {
                        int chance = IntegerArgumentType.getInteger(ctx, "chance");
                        PrisonConfig config = PrisonConfig.get(ctx.getSource().getLevel());
                        config.setMaxChance(chance);

                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Максимальный шанс установлен: §e" + chance + "%"), true);
                        return 1;
                    })))

            // Настройка задержки между кликами (в миллисекундах)
            .then(Commands.literal("setcooldown")
                .then(Commands.argument("ms", IntegerArgumentType.integer(50, 5000))
                    .executes(ctx -> {
                        int ms = IntegerArgumentType.getInteger(ctx, "ms");
                        PrisonConfig config = PrisonConfig.get(ctx.getSource().getLevel());
                        config.setCooldownMs(ms);

                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Задержка между кликами: §e" + ms + "мс"), true);
                        return 1;
                    })))

            // Показать текущие настройки
            .then(Commands.literal("info")
                .executes(ctx -> {
                    PrisonConfig config = PrisonConfig.get(ctx.getSource().getLevel());

                    ctx.getSource().sendSuccess(() -> 
                        Component.literal(
                            "\n§6§l╔══════════════════════════╗\n" +
                            "§6§l║     НАСТРОЙКИ ТЮРЬМЫ    ║\n" +
                            "§6§l╚══════════════════════════╝\n" +
                            "§f┌────────────────────────────┐\n" +
                            "§f│ §7Кликов нужно: §e" + config.getClicksNeeded() + "\n" +
                            "§f│ §7Базовый шанс: §a" + config.getBaseChance() + "%\n" +
                            "§f│ §7Макс. шанс: §a" + config.getMaxChance() + "%\n" +
                            "§f│ §7Задержка: §e" + config.getCooldownMs() + "мс\n" +
                            "§f└────────────────────────────┘"
                        ), false);
                    return 1;
                }))

            // Сбросить статистику игрока
            .then(Commands.literal("resetplayer")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        PrisonConfig config = PrisonConfig.get(ctx.getSource().getLevel());
                        config.resetPlayerStats(target.getUUID());

                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Статистика игрока " + target.getName().getString() + " сброшена"), true);
                        return 1;
                    })))

            // Посмотреть статистику игрока
            .then(Commands.literal("playerinfo")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        PrisonConfig config = PrisonConfig.get(ctx.getSource().getLevel());
                        int escapes = config.getPlayerEscapes(target.getUUID());
                        int chance = config.getPlayerChance(target.getUUID());

                        ctx.getSource().sendSuccess(() -> 
                            Component.literal(
                                "\n§6§l╔══════════════════════════╗\n" +
                                "§6§l║     СТАТИСТИКА ИГРОКА    ║\n" +
                                "§6§l╚══════════════════════════╝\n" +
                                "§f┌────────────────────────────┐\n" +
                                "§f│ §7Игрок: §e" + target.getName().getString() + "\n" +
                                "§f│ §7Побегов: §b" + escapes + "\n" +
                                "§f│ §7Текущий шанс: §a" + chance + "%\n" +
                                "§f└────────────────────────────┘"
                            ), false);
                        return 1;
                    })))
        );
    }
}