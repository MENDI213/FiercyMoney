// Файл: BankAdminCommand.java
package com.mendi.russianmoneymod.command;

import com.mendi.russianmoneymod.bank.BankSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class BankAdminCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bank")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("givemoney")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> {
                                            if (!ctx.getSource().hasPermission(2)) {
                                                ctx.getSource().sendFailure(
                                                    Component.literal("§c✖ У вас нет прав на использование этой команды!"));
                                                return 0;
                                            }

                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");

                                            var bank = BankSystem.get(target.level());
                                            var account = bank.getOrCreateAccount(target.getUUID());
                                            account.deposit(amount);
                                            bank.setDirty();

                                            ctx.getSource().sendSuccess(() -> 
                                                Component.literal("§aВыдано " + amount + "₽ игроку " + target.getName().getString()), 
                                                true
                                            );
                                            target.sendSystemMessage(Component.literal("§aАдминистратор выдал вам " + amount + "₽"));

                                            return 1;
                                        })))));
    }
}