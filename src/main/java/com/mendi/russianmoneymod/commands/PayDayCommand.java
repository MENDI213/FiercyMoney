// Файл: PayDayCommand.java
package com.mendi.russianmoneymod.commands;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import com.mendi.russianmoneymod.core.event.PayDayScheduler;

public class PayDayCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("payday")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                try {
                    PayDayScheduler.forcePayDay(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ PayDay выполнен!"), true);
                    return 1;
                } catch (Exception e) {
                    ctx.getSource().sendFailure(
                        Component.literal("§c✖ Ошибка: " + e.getMessage()));
                    RussianMoneyMod.LOGGER.error("Ошибка PayDay команды", e);
                    return 0;
                }
            }));

        dispatcher.register(Commands.literal("paydaymode")
            .requires(s -> s.hasPermission(2))
            .then(Commands.literal("test")
                .executes(ctx -> {
                    PayDayScheduler.setTestMode(true);
                    PayDayScheduler.resetTimers();
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ PayDay тестовый режим (раз в минуту)"), true);
                    return 1;
                }))
            .then(Commands.literal("normal")
                .executes(ctx -> {
                    PayDayScheduler.setTestMode(false);
                    PayDayScheduler.resetTimers();
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ PayDay нормальный режим (раз в час)"), true);
                    return 1;
                })));
    }
}