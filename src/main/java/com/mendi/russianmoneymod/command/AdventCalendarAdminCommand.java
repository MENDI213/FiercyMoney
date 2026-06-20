package com.mendi.russianmoneymod.command;

import com.mendi.russianmoneymod.advent.AdventCalendarManager;
import com.mendi.russianmoneymod.config.AdventCalendarConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class AdventCalendarAdminCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("adventadmin")
            .requires(s -> s.hasPermission(2))
            .then(Commands.literal("reload")
                .executes(ctx -> {
                    // Принудительно обновляем список наград
                    AdventCalendarManager mgr = AdventCalendarManager.get(ctx.getSource().getLevel());
                    mgr.loadConfigRewards();
                    ctx.getSource().sendSuccess(() -> Component.literal("§aКонфиг адвент-календаря перезагружен"), true);
                    return 1;
                }))
            .then(Commands.literal("reset")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        AdventCalendarManager.get(target.level()).resetPlayer(target.getUUID());
                        ctx.getSource().sendSuccess(() -> Component.literal("§aПрогресс игрока сброшен"), true);
                        return 1;
                    })))
            .then(Commands.literal("setday")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("day", IntegerArgumentType.integer(1, 30))
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            int day = IntegerArgumentType.getInteger(ctx, "day");
                            AdventCalendarManager mgr = AdventCalendarManager.get(target.level());
                            if (mgr.openDay(target, day-1)) {
                                ctx.getSource().sendSuccess(() -> Component.literal("§aДень " + day + " открыт"), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("§cНе удалось открыть день (возможно, конфиг не загружен или день уже открыт)"));
                            }
                            return 1;
                        }))))
            .then(Commands.literal("give")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("day", IntegerArgumentType.integer(1, 30))
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            int day = IntegerArgumentType.getInteger(ctx, "day");
                            AdventCalendarManager mgr = AdventCalendarManager.get(target.level());
                            var shuffled = mgr.getShuffledRewards(target.getUUID());
                            if (shuffled == null || shuffled.isEmpty()) {
                                ctx.getSource().sendFailure(Component.literal("§cОшибка: список наград пуст"));
                                return 0;
                            }
                            if (day-1 < shuffled.size()) {
                                var reward = shuffled.get(day-1);
                                var stack = reward.createStack();
                                target.getInventory().add(stack);
                                target.sendSystemMessage(Component.literal("§aАдминистратор выдал вам награду за день " + day));
                                ctx.getSource().sendSuccess(() -> Component.literal("§aНаграда выдана"), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("§cОшибка: день вне диапазона (доступно " + shuffled.size() + " дней)"));
                            }
                            return 1;
                        })))));
    }
}