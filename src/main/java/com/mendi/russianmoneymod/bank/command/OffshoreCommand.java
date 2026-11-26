package com.mendi.russianmoneymod.bank.command;

import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class OffshoreCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("offshore")
                .then(Commands.literal("balance")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            BankSystem bank = BankSystem.get(player.level());
                            long balance = bank.getOffshoreBalance(player.getUUID());
                            player.sendSystemMessage(Component.literal("§6§l╔═══════════════════════════════════╗"));
                            player.sendSystemMessage(Component.literal("§6§l║        ОФШОРНЫЙ СЧЁТ             ║"));
                            player.sendSystemMessage(Component.literal("§6§l╚═══════════════════════════════════╝"));
                            player.sendSystemMessage(Component.literal(" §fБаланс: §a" + balance + "₽"));
                            player.sendSystemMessage(Component.literal(" §7Налоги не взимаются"));
                            player.sendSystemMessage(Component.literal(""));
                            return 1;
                        })
                )
                .then(Commands.literal("deposit")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    BankSystem bank = BankSystem.get(player.level());
                                    if (bank.transferToOffshore(player, amount)) {
                                        return 1;
                                    }
                                    return 0;
                                })
                        )
                )
                .then(Commands.literal("withdraw")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    BankSystem bank = BankSystem.get(player.level());
                                    if (bank.transferFromOffshore(player, amount)) {
                                        return 1;
                                    }
                                    return 0;
                                })
                        )
                )
        );
    }
}