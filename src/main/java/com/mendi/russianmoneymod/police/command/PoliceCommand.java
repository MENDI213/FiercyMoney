package com.mendi.russianmoneymod.police.command;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ConfigManager;
import com.mendi.russianmoneymod.police.item.PoliceCompassItem;
import com.mendi.russianmoneymod.jail.data.JailSystem;
import com.mendi.russianmoneymod.jail.event.JailZone;
import com.mendi.russianmoneymod.passport.PassportManager;
import com.mendi.russianmoneymod.wanted.data.WantedSystem;
import com.mendi.russianmoneymod.police.data.PoliceRankManager;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import com.mendi.russianmoneymod.police.entity.PoliceNPC;
import com.mendi.russianmoneymod.police.gear.PoliceGearStorage;
import com.mendi.russianmoneymod.police.data.PoliceRank;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;

public class PoliceCommand {

    private static boolean isAdmin(CommandSourceStack source) {
        return source.hasPermission(2);
    }

    private static boolean isPoliceOfficer(CommandSourceStack source) {
        if (isAdmin(source)) return true;
        ServerPlayer player = source.getPlayer();
        if (player == null) return false;
        PoliceRankManager ranks = PoliceRankManager.get(source.getLevel());
        PoliceRankManager.PoliceOfficer officer = ranks.getOfficer(player.getUUID());
        return officer != null;
    }

    private static boolean canAddWanted(CommandSourceStack source) {
        if (isAdmin(source)) return true;
        ServerPlayer player = source.getPlayer();
        if (player == null) return false;
        PoliceRankManager ranks = PoliceRankManager.get(source.getLevel());
        PoliceRankManager.PoliceOfficer officer = ranks.getOfficer(player.getUUID());
        return officer != null && officer.rank.getLevel() >= 3;
    }

    private static boolean canRemoveWanted(CommandSourceStack source) {
        if (isAdmin(source)) return true;
        ServerPlayer player = source.getPlayer();
        if (player == null) return false;
        PoliceRankManager ranks = PoliceRankManager.get(source.getLevel());
        PoliceRankManager.PoliceOfficer officer = ranks.getOfficer(player.getUUID());
        return officer != null && officer.rank.getLevel() >= 4;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("police")
            // ========== ИНФОРМАЦИОННЫЕ КОМАНДЫ ==========
            .then(Commands.literal("info")
                .executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    PoliceRankManager ranks = PoliceRankManager.get(p.level());
                    PoliceRankManager.PoliceOfficer officer = ranks.getOfficer(p.getUUID());
                    if (officer == null) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ Вы не в полиции!"));
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> officer.getFormattedInfo(ranks), false);
                    return 1;
                }))
            .then(Commands.literal("list")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() ->
                        Component.literal(PoliceRankManager.get(ctx.getSource().getLevel()).getPoliceList()), false);
                    return 1;
                }))
            .then(Commands.literal("salaries")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() ->
                        Component.literal(PoliceRankManager.get(ctx.getSource().getLevel()).getSalariesList()), false);
                    return 1;
                }))
            .then(Commands.literal("wantedlist")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() ->
                        Component.literal(WantedSystem.get(ctx.getSource().getLevel()).getWantedList()), false);
                    return 1;
                }))
            // ========== КОМАНДЫ ДЛЯ ПОЛИЦИИ ==========
            .then(Commands.literal("shift")
                .requires(PoliceCommand::isPoliceOfficer)
                .executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    if (!isAdmin(ctx.getSource()) && !PoliceNPC.isOnDuty(p)) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ Вы не на смене!"));
                        return 0;
                    }
                    long shiftStart = p.getPersistentData().getLong("rm_police_shift_start");
                    long shiftTime = System.currentTimeMillis() - shiftStart;
                    long minutesWorked = shiftTime / (60 * 1000);
                    long secondsWorked = (shiftTime / 1000) % 60;
                    int arrests = p.getPersistentData().getInt("rm_police_shift_arrests");
                    int earned = p.getPersistentData().getInt("rm_police_shift_earned");
                    p.sendSystemMessage(Component.literal(""));
                    p.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
                    p.sendSystemMessage(Component.literal("§9§l║     ТЕКУЩАЯ СМЕНА         ║"));
                    p.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
                    p.sendSystemMessage(Component.literal(" §fВремя: §e" + minutesWorked + " мин " + secondsWorked + " сек"));
                    p.sendSystemMessage(Component.literal(" §fАрестов: §e" + arrests));
                    p.sendSystemMessage(Component.literal(" §fЗаработано: §a" + earned + "₽"));
                    p.sendSystemMessage(Component.literal(""));
                    return 1;
                }))
            .then(Commands.literal("arrest")
                .requires(PoliceCommand::isPoliceOfficer)
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer officer = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        if (!isAdmin(ctx.getSource()) && !PoliceNPC.isOnDuty(officer)) {
                            officer.sendSystemMessage(Component.literal("§c✖ Вы не на смене!"));
                            return 0;
                        }
                        if (officer.distanceTo(target) > 5.0) {
                            officer.sendSystemMessage(Component.literal("§c✖ Слишком далеко! Подойдите ближе"));
                            return 0;
                        }
                        if (!HandcuffManager.isCuffed(target)) {
                            officer.sendSystemMessage(Component.literal("§c✖ Сначала наденьте наручники!"));
                            return 0;
                        }
                        JailZone jailZone = JailZone.get(officer.level());
                        if (!jailZone.isInZone(officer.getX(), officer.getY(), officer.getZ())) {
                            officer.sendSystemMessage(Component.literal("§c✖ Вы не в зоне КПЗ!"));
                            return 0;
                        }
                        if (JailSystem.get(officer.level()).isInJail(target.getUUID())) {
                            officer.sendSystemMessage(Component.literal("§c✖ Игрок уже в тюрьме!"));
                            return 0;
                        }
                        WantedSystem wanted = WantedSystem.get(officer.level());
                        WantedSystem.WantedPlayer wantedPlayer = wanted.getWanted(target.getUUID());
                        int jailMinutes;
                        String reason;
                        if (wantedPlayer != null) {
                            jailMinutes = wantedPlayer.getJailMinutes();
                            reason = "Розыск: " + wantedPlayer.reason;
                            String message = String.format(
                                "§a§l✓ ПРЕСТУПНИК АРЕСТОВАН!\n" +
                                " §fОфицер: §b%s\n" +
                                " §fПреступник: §c%s\n" +
                                " §fСрок: §e%d мин\n" +
                                " §fНаграда: §a%d₽",
                                officer.getName().getString(),
                                target.getName().getString(),
                                jailMinutes,
                                wantedPlayer.level.getBountyReward()
                            );
                            PoliceRankManager ranks = PoliceRankManager.get(officer.level());
                            for (ServerPlayer player : officer.getServer().getPlayerList().getPlayers()) {
                                if (ranks.getOfficer(player.getUUID()) != null) {
                                    player.sendSystemMessage(Component.literal(message));
                                }
                            }
                        } else {
                            jailMinutes = ConfigManager.getJailTimeForStars(1);
                            reason = "Задержание";
                        }
                        HandcuffManager.releaseSuspect(target);
                        JailSystem.get(officer.level()).jailPlayer(officer, target, jailMinutes, reason);
                        if (wantedPlayer != null) {
                            wanted.arrestWanted(officer, target);
                            if (!isAdmin(ctx.getSource())) {
                                PoliceRankManager.get(officer.level()).addArrestBonus(officer);
                                int bonus = ConfigManager.getBonusPerArrest();
                                int currentEarned = officer.getPersistentData().getInt("rm_police_shift_earned");
                                officer.getPersistentData().putInt("rm_police_shift_earned", currentEarned + bonus);
                                int arrests = officer.getPersistentData().getInt("rm_police_shift_arrests");
                                officer.getPersistentData().putInt("rm_police_shift_arrests", arrests + 1);
                            }
                            PassportManager.get(officer.level()).recordJail(target, jailMinutes, reason);
                        }
                        return 1;
                    })))
            // ========== КОМАНДА ОТСЛЕЖИВАНИЯ (track) ==========
            .then(Commands.literal("track")
                .requires(PoliceCommand::isPoliceOfficer)
                .then(Commands.argument("target", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer officer = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                        if (!isAdmin(ctx.getSource()) && !PoliceNPC.isOnDuty(officer)) {
                            officer.sendSystemMessage(Component.literal("§c✖ Вы не на смене!"));
                            return 0;
                        }
                        WantedSystem wanted = WantedSystem.get(officer.level());
                        if (!wanted.isWanted(target.getUUID())) {
                            officer.sendSystemMessage(Component.literal("§c✖ Игрок не в розыске!"));
                            return 0;
                        }
                        removeOldTrackingCompass(officer);
                        ItemStack compass = PoliceCompassItem.createForTarget(target.getUUID(), target.getName().getString());
                        if (!officer.getInventory().add(compass)) {
                            officer.drop(compass, false);
                        }
                        officer.sendSystemMessage(Component.literal("§a✓ Компас настроен на §e" + target.getName().getString()));
                        return 1;
                    })))
            // ========== КОМАНДЫ ДЛЯ ВЫСШЕГО СОСТАВА (МАЙОР+) ==========
            .then(Commands.literal("su")
                .requires(PoliceCommand::canAddWanted)
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("stars", IntegerArgumentType.integer(0, 6))
                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                ServerPlayer executor = ctx.getSource().getPlayerOrException();
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                int stars = IntegerArgumentType.getInteger(ctx, "stars");
                                String reason = StringArgumentType.getString(ctx, "reason");
                                if (stars == 0) {
                                    if (!canRemoveWanted(ctx.getSource())) {
                                        executor.sendSystemMessage(Component.literal("§c✖ Недостаточно прав для снятия розыска!"));
                                        return 0;
                                    }
                                    WantedSystem.get(executor.level()).removeWanted(executor, target);
                                } else {
                                    WantedSystem.get(executor.level()).addWanted(executor, target, stars, reason);
                                }
                                return 1;
                            })))))
            // ========== АДМИН КОМАНДЫ (OP 2+) ==========
            .then(Commands.literal("join")
                .requires(PoliceCommand::isAdmin)
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer admin = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        PoliceRankManager.get(admin.level()).joinPolice(target);
                        admin.sendSystemMessage(Component.literal("§a✓ " + target.getName().getString() + " принят в полицию"));
                        return 1;
                    })))
            .then(Commands.literal("setchief")
                .requires(PoliceCommand::isAdmin)
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer admin = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        PoliceRankManager.get(admin.level()).setChief(admin, target);
                        return 1;
                    })))
            .then(Commands.literal("promote")
                .requires(PoliceCommand::isAdmin)
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer admin = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        PoliceRankManager.get(admin.level()).promote(admin, target);
                        return 1;
                    })))
            .then(Commands.literal("demote")
                .requires(PoliceCommand::isAdmin)
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer admin = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        PoliceRankManager.get(admin.level()).demote(admin, target);
                        return 1;
                    })))
            .then(Commands.literal("fire")
                .requires(PoliceCommand::isAdmin)
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer admin = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        if (PoliceRankManager.get(admin.level()).leavePolice(target)) {
                            PoliceGearStorage.restoreInventory(target);
                            admin.sendSystemMessage(Component.literal("§a✓ " + target.getName().getString() + " уволен"));
                        }
                        return 1;
                    })))
            .then(Commands.literal("setsalary")
                .requires(PoliceCommand::isAdmin)
                .then(Commands.argument("rank", IntegerArgumentType.integer(1, 5))
                    .then(Commands.argument("amount", IntegerArgumentType.integer(100, 100000))
                        .executes(ctx -> {
                            int rank = IntegerArgumentType.getInteger(ctx, "rank");
                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                            PoliceRankManager ranks = PoliceRankManager.get(ctx.getSource().getLevel());
                            ranks.setSalaryForRank(rank, amount);
                            PoliceRank policeRank = PoliceRank.getByLevel(rank);
                            ctx.getSource().sendSuccess(() ->
                                Component.literal("§a✓ Зарплата для " + policeRank.getDisplayName() + ": " + amount + "₽"), true);
                            return 1;
                        }))))
            .then(Commands.literal("paysalaries")
                .requires(PoliceCommand::isAdmin)
                .executes(ctx -> {
                    int paid = PoliceRankManager.get(ctx.getSource().getLevel()).paySalaries();
                    ctx.getSource().sendSuccess(() ->
                        Component.literal("§a✓ Выплачено жалованье " + paid + " полицейским"), true);
                    return 1;
                }))
            .then(Commands.literal("spawnchief")
                .requires(PoliceCommand::isAdmin)
                .executes(ctx -> {
                    try {
                        var source = ctx.getSource();
                        var level = source.getLevel();
                        var pos = source.getPosition();
                        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
                            source.sendFailure(Component.literal("§c✖ Можно спавнить только в серверном мире"));
                            return 0;
                        }
                        PoliceNPC.spawn(serverLevel, pos.x, pos.y, pos.z);
                        source.sendSuccess(() -> Component.literal("§a✓ Начальник полиции заспавнен!"), true);
                        return 1;
                    } catch (Exception e) {
                        RussianMoneyMod.LOGGER.error("Ошибка при спавне: ", e);
                        ctx.getSource().sendFailure(Component.literal("§c✖ Ошибка: " + e.getMessage()));
                        return 0;
                    }
                }))
                // В PoliceCommand.java, в блоке админских команд:
            .then(Commands.literal("removechief")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    var level = ctx.getSource().getLevel();
                    int removed = 0;
                    for (var entity : level.getAllEntities()) {
                        if (entity instanceof PoliceNPC) {
                            entity.remove(Entity.RemovalReason.DISCARDED);
                            entity.discard();
                            removed++;
                        }
                    }
                    final int finalRemoved = removed; // <-- создаём финальную копию
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ Удалено полицейских: " + finalRemoved), true);
                    return 1;
                }))
        );

        // ========== АЛИАСЫ ДЛЯ УДОБСТВА ==========
        dispatcher.register(Commands.literal("su")
            .requires(PoliceCommand::canAddWanted)
            .redirect(dispatcher.getRoot().getChild("police").getChild("su")));

        dispatcher.register(Commands.literal("wantedlist")
            .redirect(dispatcher.getRoot().getChild("police").getChild("wantedlist")));

        dispatcher.register(Commands.literal("arrest")
            .requires(PoliceCommand::isPoliceOfficer)
            .redirect(dispatcher.getRoot().getChild("police").getChild("arrest")));

        dispatcher.register(Commands.literal("policeinfo")
            .executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                PoliceRankManager ranks = PoliceRankManager.get(p.level());
                PoliceRankManager.PoliceOfficer officer = ranks.getOfficer(p.getUUID());
                if (officer == null) {
                    ctx.getSource().sendFailure(Component.literal("§c✖ Вы не в полиции!"));
                    return 0;
                }
                ctx.getSource().sendSuccess(() -> officer.getFormattedInfo(ranks), false);
                return 1;
            }));

        dispatcher.register(Commands.literal("leavepolice")
            .executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                PoliceRankManager ranks = PoliceRankManager.get(p.level());
                PoliceRankManager.PoliceOfficer officer = ranks.getOfficer(p.getUUID());
                if (officer == null) {
                    ctx.getSource().sendFailure(Component.literal("§c✖ Вы не в полиции!"));
                    return 0;
                }
                if (ranks.isChief(p.getUUID())) {
                    ctx.getSource().sendFailure(Component.literal("§c✖ Начальник не может уволиться! Обратитесь к администратору."));
                    return 0;
                }
                if (PoliceNPC.isOnDuty(p) && !isAdmin(ctx.getSource())) {
                    ctx.getSource().sendFailure(Component.literal("§c✖ Сначала закончите смену через NPC!"));
                    return 0;
                }
                if (ranks.leavePolice(p)) {
                    PoliceGearStorage.restoreInventory(p);
                    ctx.getSource().sendSuccess(() ->
                        Component.literal("§a✓ Вы покинули полицию"), false);
                }
                return 1;
            }));
    }

    private static void removeOldTrackingCompass(ServerPlayer officer) {
        for (ItemStack stack : officer.getInventory().items) {
            if (stack.getItem() instanceof PoliceCompassItem) {
                stack.shrink(1);
                return;
            }
        }
    }
}