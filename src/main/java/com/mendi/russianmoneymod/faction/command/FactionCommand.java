// Файл: FactionCommand.java
package com.mendi.russianmoneymod.faction.command;

import com.mendi.russianmoneymod.faction.data.FactionSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class FactionCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("faction")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("create")
                    .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("salary", IntegerArgumentType.integer(0))
                            .executes(ctx -> {
                                ServerPlayer p = ctx.getSource().getPlayerOrException();
                                String name = StringArgumentType.getString(ctx, "name");
                                int salary = IntegerArgumentType.getInteger(ctx, "salary");
                                FactionSystem.get(p.level()).createFaction(name, salary, p);
                                return 1;
                            }))))
                .then(Commands.literal("delete")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String name = StringArgumentType.getString(ctx, "name");
                                    if (FactionSystem.get(p.level()).deleteFaction(name)) {
                                        ctx.getSource().sendSuccess(() -> 
                                            Component.literal("§a✓ Фракция удалена"), true);
                                    }
                                    return 1;
                                })))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("faction", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            String faction = StringArgumentType.getString(ctx, "faction");
                                            FactionSystem.get(p.level()).invitePlayer(p, faction, target);
                                            return 1;
                                        }))))
                .then(Commands.literal("kick")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("faction", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            String faction = StringArgumentType.getString(ctx, "faction");
                                            FactionSystem.get(p.level()).kickPlayer(p, faction, target);
                                            return 1;
                                        }))))
                .then(Commands.literal("setsalary")
                        .then(Commands.argument("faction", StringArgumentType.word())
                                .then(Commands.argument("salary", IntegerArgumentType.integer(0))
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            String faction = StringArgumentType.getString(ctx, "faction");
                                            int salary = IntegerArgumentType.getInteger(ctx, "salary");
                                            if (FactionSystem.get(p.level()).setSalary(faction, salary)) {
                                                ctx.getSource().sendSuccess(() -> 
                                                    Component.literal("§a✓ Зарплата установлена"), true);
                                            }
                                            return 1;
                                        }))))
                .then(Commands.literal("list")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String list = FactionSystem.get(p.level()).getFactionsList();
                            ctx.getSource().sendSuccess(() -> Component.literal(list), false);
                            return 1;
                        }))
                .then(Commands.literal("info")
                        .then(Commands.argument("faction", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String faction = StringArgumentType.getString(ctx, "faction");
                                    String info = FactionSystem.get(p.level()).getFactionInfo(faction);
                                    ctx.getSource().sendSuccess(() -> Component.literal(info), false);
                                    return 1;
                                })))
                .then(Commands.literal("paysalaries")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            int count = FactionSystem.get(p.level()).paySalaries();
                            ctx.getSource().sendSuccess(() -> 
                                Component.literal("§a✓ Выплачено зарплат " + count + " игрокам"), true);
                            return 1;
                        }))
        );

        // Игроки
        dispatcher.register(Commands.literal("f")
                .then(Commands.literal("join")
                        .then(Commands.argument("faction", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String faction = StringArgumentType.getString(ctx, "faction");
                                    FactionSystem.get(p.level()).joinFaction(p, faction);
                                    return 1;
                                })))
                .then(Commands.literal("leave")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            FactionSystem.get(p.level()).leaveFaction(p);
                            return 1;
                        }))
                .then(Commands.literal("my")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String info = FactionSystem.get(p.level()).getMyFaction(p);
                            ctx.getSource().sendSuccess(() -> Component.literal(info), false);
                            return 1;
                        }))
        );
    }
}