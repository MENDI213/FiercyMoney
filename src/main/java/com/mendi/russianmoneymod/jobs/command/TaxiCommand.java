package com.mendi.russianmoneymod.jobs.command;

import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.jobs.data.TaxiManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class TaxiCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // ============================================================
        // АДМИНСКИЕ КОМАНДЫ (OP 2+)
        // ============================================================

        // ---- Создать маршрут ----
        dispatcher.register(Commands.literal("taxiroute")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            TaxiManager tm = TaxiManager.get(player.level());
                            if (tm.createRoute(name)) {
                                ctx.getSource().sendSuccess(() ->
                                        Component.literal("§a✓ Маршрут '" + name + "' создан!"), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("§c✖ Маршрут с таким именем уже существует"));
                            }
                            return 1;
                        })));

        // ---- Добавить точку в маршрут ----
        dispatcher.register(Commands.literal("taxiaddpoint")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("route", StringArgumentType.word())
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String routeName = StringArgumentType.getString(ctx, "route");
                                    String pointName = StringArgumentType.getString(ctx, "name");
                                    TaxiManager tm = TaxiManager.get(player.level());
                                    if (tm.addPoint(routeName, player.blockPosition(), pointName)) {
                                        ctx.getSource().sendSuccess(() ->
                                                Component.literal("§a✓ Точка '" + pointName + "' добавлена в маршрут '" + routeName + "'"), true);
                                    } else {
                                        ctx.getSource().sendFailure(Component.literal("§c✖ Маршрут не найден"));
                                    }
                                    return 1;
                                }))));

        // ---- Удалить точку из маршрута ----
        dispatcher.register(Commands.literal("taxiremovepoint")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("route", StringArgumentType.word())
                        .then(Commands.argument("index", IntegerArgumentType.integer(0))
                                .executes(ctx -> {
                                    String routeName = StringArgumentType.getString(ctx, "route");
                                    int index = IntegerArgumentType.getInteger(ctx, "index");
                                    TaxiManager tm = TaxiManager.get(ctx.getSource().getLevel());
                                    if (tm.removePoint(routeName, index)) {
                                        ctx.getSource().sendSuccess(() ->
                                                Component.literal("§a✓ Точка " + index + " удалена"), true);
                                    } else {
                                        ctx.getSource().sendFailure(Component.literal("§c✖ Ошибка удаления"));
                                    }
                                    return 1;
                                }))));

        // ---- Список маршрутов ----
        dispatcher.register(Commands.literal("taxiroutes")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    TaxiManager tm = TaxiManager.get(ctx.getSource().getLevel());
                    if (tm.getRouteNames().isEmpty()) {
                        ctx.getSource().sendSuccess(() -> Component.literal("§7Маршрутов нет"), false);
                    } else {
                        StringBuilder sb = new StringBuilder();
                        sb.append("§6§l╔═══════════════════════════════════╗\n");
                        sb.append("§6§l║        МАРШРУТЫ ТАКСИ            ║\n");
                        sb.append("§6§l╚═══════════════════════════════════╝\n");
                        for (String routeName : tm.getRouteNames()) {
                            int points = tm.getPointCount(routeName);
                            sb.append("§f┌────────────────────────────────────┐\n");
                            sb.append("§f│ §7Название: §e").append(routeName).append("\n");
                            sb.append("§f│ §7Точек: §e").append(points).append("\n");
                            sb.append("§f└────────────────────────────────────┘\n");
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    }
                    return 1;
                }));

        // ---- Удалить маршрут ----
        dispatcher.register(Commands.literal("taxideleteroute")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            TaxiManager tm = TaxiManager.get(ctx.getSource().getLevel());
                            if (tm.deleteRoute(name)) {
                                ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Маршрут '" + name + "' удалён"), true);
                            } else {
                                ctx.getSource().sendFailure(Component.literal("§c✖ Маршрут не найден"));
                            }
                            return 1;
                        })));

        // ============================================================
        // ИГРОВЫЕ КОМАНДЫ
        // ============================================================

        // ---- Взять заказ (начать работу) ----
        dispatcher.register(Commands.literal("taxitake")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    TaxiManager tm = TaxiManager.get(player.level());

                    if (tm.hasActiveTrip(player.getUUID())) {
                        player.sendSystemMessage(Component.literal("§c✖ У вас уже есть активный заказ!"));
                        return 0;
                    }

                    String routeName = tm.getFirstRoute();
                    if (routeName == null) {
                        player.sendSystemMessage(Component.literal("§c✖ Нет доступных маршрутов!"));
                        return 0;
                    }

                    if (tm.getPointCount(routeName) < 2) {
                        player.sendSystemMessage(Component.literal("§c✖ В маршруте должно быть минимум 2 точки!"));
                        return 0;
                    }

                    if (tm.startTrip(player.getUUID())) {
                        TaxiManager.ActiveTaxiTrip trip = tm.getActiveTrip(player.getUUID());
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("§a§l╔═══════════════════════════════════╗"));
                        player.sendSystemMessage(Component.literal("§a§l║        ЗАКАЗ ПРИНЯТ!               ║"));
                        player.sendSystemMessage(Component.literal("§a§l╚═══════════════════════════════════╝"));
                        player.sendSystemMessage(Component.literal(" §fМаршрут: §e" + routeName));
                        player.sendSystemMessage(Component.literal(" §fТочек на маршруте: §e" + trip.totalPoints));
                        player.sendSystemMessage(Component.literal(" §7Езжайте к первой точке!"));
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal(" §e/taxiend §7- завершить заказ"));
                        player.sendSystemMessage(Component.literal(" §e/taxicancel §7- отменить заказ"));
                        player.sendSystemMessage(Component.literal(""));

                        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1.0F, 1.0F);
                    } else {
                        player.sendSystemMessage(Component.literal("§c✖ Не удалось начать заказ"));
                    }
                    return 1;
                }));

        // ---- Завершить заказ (с выплатой) ----
        dispatcher.register(Commands.literal("taxiend")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    TaxiManager tm = TaxiManager.get(player.level());

                    if (!tm.hasActiveTrip(player.getUUID())) {
                        player.sendSystemMessage(Component.literal("§c✖ У вас нет активного заказа!"));
                        return 0;
                    }

                    int earned = tm.getEarnedMoney(player.getUUID());
                    int points = tm.getCompletedPoints(player.getUUID());

                    if (earned > 0) {
                        EconomyUtils.depositToBank(player, earned);
                    }

                    tm.cancelTrip(player.getUUID());

                    player.sendSystemMessage(Component.literal(""));
                    player.sendSystemMessage(Component.literal("§a§l╔═══════════════════════════════════╗"));
                    player.sendSystemMessage(Component.literal("§a§l║        ЗАКАЗ ЗАВЕРШЁН!             ║"));
                    player.sendSystemMessage(Component.literal("§a§l╚═══════════════════════════════════╝"));
                    player.sendSystemMessage(Component.literal(" §fТочек пройдено: §e" + points));
                    player.sendSystemMessage(Component.literal(" §fЗаработано: §a" + earned + "₽"));
                    if (earned > 0) {
                        player.sendSystemMessage(Component.literal(" §7Деньги зачислены на банковский счёт."));
                    }
                    player.sendSystemMessage(Component.literal(""));

                    player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                    return 1;
                }));

        // ---- Отменить заказ (без выплаты) ----
        dispatcher.register(Commands.literal("taxicancel")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    TaxiManager tm = TaxiManager.get(player.level());

                    if (!tm.hasActiveTrip(player.getUUID())) {
                        player.sendSystemMessage(Component.literal("§c✖ У вас нет активного заказа!"));
                        return 0;
                    }

                    tm.cancelTrip(player.getUUID());
                    player.sendSystemMessage(Component.literal("§a✓ Заказ отменён"));
                    return 1;
                }));
    }
}