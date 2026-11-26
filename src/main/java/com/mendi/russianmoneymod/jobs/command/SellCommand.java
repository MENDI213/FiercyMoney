package com.mendi.russianmoneymod.jobs.command;

import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.jobs.item.MinedResourceItem;
import com.mendi.russianmoneymod.jobs.event.MinerJob;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class SellCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sell")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();

                    // Продажа доступна только во время смены шахтёра
                    if (!MinerJob.isOnShift(player)) {
                        player.sendSystemMessage(Component.literal(
                            "§c✖ Вы не на смене шахтёра.\n" +
                            "§7   Начните смену у §fБригадира шахтёров§7, потом вернитесь к нему же для продажи."
                        ));
                        return 0;
                    }

                    int totalSold = 0;
                    int totalEarned = 0;

                    for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                        ItemStack stack = player.getInventory().getItem(i);
                        if (stack.getItem() instanceof MinedResourceItem minedItem) {
                            int price = minedItem.getSellPrice() * stack.getCount();
                            totalEarned += price;
                            totalSold += stack.getCount();
                            stack.setCount(0);
                        }
                    }

                    if (totalSold > 0) {
                        EconomyUtils.depositToBank(player, totalEarned);
                        player.sendSystemMessage(Component.literal(
                            "§a✓ Продано §e" + totalSold + " §aресурсов на §6" + totalEarned + "₽\n" +
                            "§7   Деньги зачислены на банковский счёт."
                        ));
                    } else {
                        player.sendSystemMessage(Component.literal("§c✖ У вас нет добытых ресурсов для продажи."));
                    }
                    return 1;
                }));
    }
}