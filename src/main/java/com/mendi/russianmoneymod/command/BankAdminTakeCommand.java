// Файл: BankAdminTakeCommand.java
package com.mendi.russianmoneymod.command;

import com.mendi.russianmoneymod.bank.BankSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class BankAdminTakeCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bank")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("take")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> {
                                            if (!ctx.getSource().hasPermission(2)) {
                                                ctx.getSource().sendFailure(
                                                    Component.literal("§c✖ У вас нет прав на использование этой команды!"));
                                                return 0;
                                            }

                                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");

                                            var bank = BankSystem.get(target.level());
                                            var account = bank.getAccount(target.getUUID());

                                            if (account == null) {
                                                ctx.getSource().sendFailure(
                                                    Component.literal("§c✖ У игрока нет банковского счета!"));
                                                return 0;
                                            }

                                            if (account.getBalance() < amount) {
                                                ctx.getSource().sendFailure(
                                                    Component.literal("§c✖ У игрока недостаточно средств! Баланс: " + 
                                                        account.getBalance() + "₽"));
                                                return 0;
                                            }

                                            account.withdraw(amount);
                                            bank.setDirty();

                                            ctx.getSource().sendSuccess(() -> 
                                                Component.literal("§a✓ Списано " + amount + "₽ со счета игрока " + 
                                                    target.getName().getString()), true);

                                            target.sendSystemMessage(Component.literal(""));
                                            target.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
                                            target.sendSystemMessage(Component.literal("§c§l║     СПИСАНИЕ СРЕДСТВ     ║"));
                                            target.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
                                            target.sendSystemMessage(Component.literal(" §fАдминистратор списал: §c" + amount + "₽"));
                                            target.sendSystemMessage(Component.literal(" §fТекущий баланс: §a" + account.getBalance() + "₽"));
                                            target.sendSystemMessage(Component.literal(""));

                                            return 1;
                                        })))));
    }
}