package com.mendi.russianmoneymod.bank.command;

import com.mendi.russianmoneymod.bank.item.BankCardItem;
import com.mendi.russianmoneymod.items.ModItems;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class BankCardCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("givecard")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("type", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    String type = StringArgumentType.getString(ctx, "type");

                                    if (!type.equals("Standart") && !type.equals("Gold") && !type.equals("Platinum")) {
                                        ctx.getSource().sendFailure(Component.literal("§c✖ Доступные типы: Standart, Gold, Platinum"));
                                        return 0;
                                    }

                                    var card = BankCardItem.createCard(type, target.getUUID());
                                    if (target.getInventory().add(card)) {
                                        ctx.getSource().sendSuccess(() ->
                                                Component.literal("§a✓ Карта " + type + " выдана игроку " + target.getName().getString()), true);
                                        target.sendSystemMessage(Component.literal("§a✓ Вы получили карту " + type));
                                    } else {
                                        ctx.getSource().sendFailure(Component.literal("§c✖ Инвентарь игрока полон!"));
                                    }
                                    return 1;
                                }))));
    }
}