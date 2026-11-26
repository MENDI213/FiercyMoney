// Файл: CasinoCommand.java
package com.mendi.russianmoneymod.casino.command;

import com.mendi.russianmoneymod.casino.data.CasinoSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

public class CasinoCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("coinflip")
                .then(Commands.argument("ставка", IntegerArgumentType.integer(1))
                        .then(Commands.argument("выбор", IntegerArgumentType.integer(1, 2))
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    int bet = IntegerArgumentType.getInteger(ctx, "ставка");
                                    int choice = IntegerArgumentType.getInteger(ctx, "выбор");
                                    CasinoSystem.coinFlip(p, bet, choice);
                                    return 1;
                                }))));

        dispatcher.register(Commands.literal("coinflipp")
                .then(Commands.argument("игрок", EntityArgument.player())
                        .then(Commands.argument("ставка", IntegerArgumentType.integer(1))
                                .then(Commands.argument("выбор", IntegerArgumentType.integer(1, 2))
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "игрок");
                                            int bet = IntegerArgumentType.getInteger(ctx, "ставка");
                                            int choice = IntegerArgumentType.getInteger(ctx, "выбор");
                                            CasinoSystem.coinFlipChallenge(p, target, bet, choice);
                                            return 1;
                                        })))));

        dispatcher.register(Commands.literal("coinaccept").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            CasinoSystem.acceptCoinFlip(p);
            return 1;
        }));

        dispatcher.register(Commands.literal("coindeny").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            CasinoSystem.denyCoinFlip(p);
            return 1;
        }));

        dispatcher.register(Commands.literal("dice")
                .then(Commands.argument("ставка", IntegerArgumentType.integer(1))
                        .then(Commands.argument("число", IntegerArgumentType.integer(2, 12))
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    int bet = IntegerArgumentType.getInteger(ctx, "ставка");
                                    int num = IntegerArgumentType.getInteger(ctx, "число");
                                    CasinoSystem.diceRoll(p, bet, num);
                                    return 1;
                                }))));

        dispatcher.register(Commands.literal("diceduel")
                .then(Commands.argument("игрок", EntityArgument.player())
                        .then(Commands.argument("ставка", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "игрок");
                                    int bet = IntegerArgumentType.getInteger(ctx, "ставка");
                                    CasinoSystem.diceDuel(p, target, bet);
                                    return 1;
                                }))));

        dispatcher.register(Commands.literal("diceaccept").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            CasinoSystem.acceptDiceDuel(p);
            return 1;
        }));

        dispatcher.register(Commands.literal("dicedeny").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            CasinoSystem.denyDiceDuel(p);
            return 1;
        }));
    }
}