// Файл: PlotCommand.java
package com.mendi.russianmoneymod.plots.command;

import com.mendi.russianmoneymod.plots.data.PlotSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class PlotCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("plotcreate")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("price", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String name = StringArgumentType.getString(ctx, "name");
                                    int price = IntegerArgumentType.getInteger(ctx, "price");
                                    var system = PlotSystem.get(p.level());
                                    if (system.createPlot(name, p.blockPosition(), price, p)) {
                                        ctx.getSource().sendSuccess(() -> Component.literal("Участок создан!"), true);
                                    } else {
                                        ctx.getSource().sendFailure(Component.literal("Участок с таким именем уже существует"));
                                    }
                                    return 1;
                                }))));

        dispatcher.register(Commands.literal("plotdel")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (PlotSystem.get(p.level()).deletePlot(name)) {
                                ctx.getSource().sendSuccess(() -> Component.literal("Участок удалён"), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("Участок не найден"));
                            }
                            return 1;
                        })));

        dispatcher.register(Commands.literal("plotbuy")
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (PlotSystem.get(p.level()).buyPlot(p, name)) {
                                ctx.getSource().sendSuccess(() -> Component.literal("Покупка успешна"), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("Не удалось купить"));
                            }
                            return 1;
                        })));

        dispatcher.register(Commands.literal("plotsell")
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            if (PlotSystem.get(p.level()).sellPlot(p, name)) {
                                ctx.getSource().sendSuccess(() -> Component.literal("Участок продан"), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("Не удалось продать"));
                            }
                            return 1;
                        })));
    }
}