// Файл: MoneyCommand.java
package com.mendi.russianmoneymod.commands;

import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class MoneyCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("money")
                .executes(ctx -> {
                    Player player = ctx.getSource().getPlayerOrException();
                    int total = 0;
                    for (ItemStack stack : player.getInventory().items) {
                        total += EconomyUtils.getValue(stack) * stack.getCount();
                    }
                    final int finalTotal = total;
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§aНаличные: " + finalTotal + "₽"), 
                        false
                    );
                    return 1;
                })
        );
    }
}