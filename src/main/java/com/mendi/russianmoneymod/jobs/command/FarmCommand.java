package com.mendi.russianmoneymod.jobs.command;

import com.mendi.russianmoneymod.jobs.data.FarmManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class FarmCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // ============================================================
        // АДМИНСКИЕ КОМАНДЫ (OP 2+)
        // ============================================================

        // ---- Добавить точку сбора урожая ----
        dispatcher.register(Commands.literal("farmaddcrop")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    FarmManager fm = FarmManager.get(player.level());
                    fm.addCropSpot(player.blockPosition());
                    ctx.getSource().sendSuccess(() ->
                            Component.literal("§a✓ Точка сбора урожая добавлена!"), true);
                    return 1;
                }));

        // ---- Добавить точку мельницы ----
        dispatcher.register(Commands.literal("farmaddmill")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    FarmManager fm = FarmManager.get(player.level());
                    fm.addMillSpot(player.blockPosition());
                    ctx.getSource().sendSuccess(() ->
                            Component.literal("§a✓ Точка мельницы добавлена!"), true);
                    return 1;
                }));

        // ---- Информация о ферме ----
        dispatcher.register(Commands.literal("farminfo")
                .executes(ctx -> {
                    FarmManager fm = FarmManager.get(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§6§l╔═══════════════════════════════════╗\n" +
                                    "§6§l║        ИНФОРМАЦИЯ О ФЕРМЕ        ║\n" +
                                    "§6§l╚═══════════════════════════════════╝\n" +
                                    "§f┌────────────────────────────────────┐\n" +
                                    "§f│ §7Собрано: §e" + fm.getCurrentHarvest() + "/" + fm.getMaxHarvestGoal() + "\n" +
                                    "§f│ §7Всего собрано: §e" + fm.getTotalHarvested() + "\n" +
                                    "§f│ §7Точек сбора: §e" + fm.getCropSpots().size() + "\n" +
                                    "§f│ §7Точек мельницы: §e" + fm.getMillSpots().size() + "\n" +
                                    "§f│ §7Статус: " + (fm.getCurrentHarvest() >= fm.getMaxHarvestGoal() ? "§aГОТОВА К ВЫВОЗУ" : "§eИДЁТ СБОР") + "\n" +
                                    "§f└────────────────────────────────────┘\n"
                    ), false);
                    return 1;
                }));

        // ============================================================
        // ИГРОВЫЕ КОМАНДЫ
        // ============================================================

        // ---- Начать работу на ферме ----
        dispatcher.register(Commands.literal("farmstart")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    FarmManager fm = FarmManager.get(player.level());

                    if (fm.getActiveTask(player.getUUID()) != null) {
                        player.sendSystemMessage(Component.literal("§c✖ У вас уже есть задание!"));
                        return 0;
                    }

                    if (fm.getCropSpots().isEmpty() || fm.getMillSpots().isEmpty()) {
                        player.sendSystemMessage(Component.literal("§c✖ Ферма ещё не настроена администратором!"));
                        return 0;
                    }

                    if (fm.startTask(player.getUUID())) {
                        FarmManager.ActiveFarmTask task = fm.getActiveTask(player.getUUID());
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("§a§l╔═══════════════════════════════════╗"));
                        player.sendSystemMessage(Component.literal("§a§l║        РАБОТА НА ФЕРМЕ           ║"));
                        player.sendSystemMessage(Component.literal("§a§l╚═══════════════════════════════════╝"));
                        player.sendSystemMessage(Component.literal(" §fСоберите урожай и отнесите на мельницу!"));
                        player.sendSystemMessage(Component.literal(" §7Следуйте к точке сбора урожая."));
                        player.sendSystemMessage(Component.literal(""));
                    } else {
                        player.sendSystemMessage(Component.literal("§c✖ Не удалось начать работу"));
                    }
                    return 1;
                }));

        // ---- Отменить работу на ферме ----
        dispatcher.register(Commands.literal("farmcancel")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    FarmManager fm = FarmManager.get(player.level());
                    if (fm.getActiveTask(player.getUUID()) == null) {
                        player.sendSystemMessage(Component.literal("§c✖ У вас нет задания"));
                        return 0;
                    }
                    fm.cancelTask(player.getUUID());
                    player.sendSystemMessage(Component.literal("§a✓ Задание отменено"));
                    return 1;
                }));
    }
}