// Файл: BankAdminFreezeCommand.java
package com.mendi.russianmoneymod.command;

import com.mendi.russianmoneymod.bank.BankSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class BankAdminFreezeCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bank")
            .requires(s -> s.hasPermission(2))

            // FREEZE - заморозка счёта
            .then(Commands.literal("freeze")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("hours", IntegerArgumentType.integer(1, 720))
                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                int hours = IntegerArgumentType.getInteger(ctx, "hours");
                                String reason = StringArgumentType.getString(ctx, "reason");

                                var bank = BankSystem.get(target.level());
                                var account = bank.getAccount(target.getUUID());

                                if (account == null) {
                                    admin.sendSystemMessage(Component.literal("§c✖ У игрока нет банковского счета!"));
                                    return 0;
                                }

                                account.freeze(admin.getName().getString(), hours, reason);
                                bank.setDirty();

                                admin.sendSystemMessage(Component.literal(""));
                                admin.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
                                admin.sendSystemMessage(Component.literal("§a§l║     СЧЁТ ЗАБЛОКИРОВАН     ║"));
                                admin.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
                                admin.sendSystemMessage(Component.literal(" §fИгрок: §e" + target.getName().getString()));
                                admin.sendSystemMessage(Component.literal(" §fСрок: §e" + hours + " ч"));
                                admin.sendSystemMessage(Component.literal(" §fПричина: §7" + reason));
                                admin.sendSystemMessage(Component.literal(""));

                                target.sendSystemMessage(Component.literal(""));
                                target.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
                                target.sendSystemMessage(Component.literal("§c§l║     БЛОКИРОВКА СЧЁТА      ║"));
                                target.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
                                target.sendSystemMessage(Component.literal(" §fВаш банковский счёт заблокирован администратором!"));
                                target.sendSystemMessage(Component.literal(" §fСрок: §c" + hours + " ч"));
                                target.sendSystemMessage(Component.literal(" §fПричина: §7" + reason));
                                target.sendSystemMessage(Component.literal(" §c⚠ Вы не можете пользоваться банком!"));
                                target.sendSystemMessage(Component.literal(""));

                                return 1;
                            })))))

            // UNFREEZE - разморозка счёта
            .then(Commands.literal("unfreeze")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer admin = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                        var bank = BankSystem.get(target.level());
                        var account = bank.getAccount(target.getUUID());

                        if (account == null) {
                            admin.sendSystemMessage(Component.literal("§c✖ У игрока нет банковского счета!"));
                            return 0;
                        }

                        account.unfreeze();
                        bank.setDirty();

                        admin.sendSystemMessage(Component.literal("§a✓ Счёт игрока §e" + target.getName().getString() + " §aразблокирован"));
                        target.sendSystemMessage(Component.literal("§a✓ Ваш банковский счёт разблокирован администратором!"));

                        return 1;
                    }))));
    }
}