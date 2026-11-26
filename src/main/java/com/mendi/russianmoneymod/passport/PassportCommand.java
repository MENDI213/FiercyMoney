package com.mendi.russianmoneymod.passport;

import com.mendi.russianmoneymod.police.data.PoliceRankManager;
import com.mendi.russianmoneymod.police.entity.PoliceNPC;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class PassportCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        // ===== ВЫДАТЬ ПАСПОРТ (админ) =====
        dispatcher.register(Commands.literal("givepassport")
            .requires(s -> s.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    
                    for (ItemStack stack : target.getInventory().items) {
                        if (stack.getItem() instanceof PassportItem && PassportItem.isValid(stack)) {
                            admin.sendSystemMessage(Component.literal("§c✖ У игрока уже есть паспорт!"));
                            return 0;
                        }
                    }
                    
                    ItemStack passport = PassportItem.createForPlayer(target);
                    if (!target.getInventory().add(passport)) {
                        target.drop(passport, false);
                    }
                    
                    admin.sendSystemMessage(Component.literal("§a✓ Паспорт выдан игроку " + target.getName().getString()));
                    target.sendSystemMessage(Component.literal("§a✓ Вы получили паспорт! Нажмите ПКМ чтобы открыть."));
                    return 1;
                })
            )
        );

        // ===== ПОКАЗАТЬ СВОЙ ПАСПОРТ (все игроки) =====
        dispatcher.register(Commands.literal("passport")
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                PassportManager pm = PassportManager.get(player.level());
                PassportData data = pm.getOrCreate(player.getUUID(), player.getName().getString());
                pm.syncFromSystems(player);
                String info = data.getFormattedInfo();
                player.sendSystemMessage(Component.literal(info));
                return 1;
            })
        );

        // ===== ПРОВЕРИТЬ ПАСПОРТ (ПОЛИЦИЯ НА СМЕНЕ И АДМИНЫ) =====
        dispatcher.register(Commands.literal("passportcheck")
            .executes(ctx -> {
                ctx.getSource().sendFailure(Component.literal("§c✖ Использование: /passportcheck <игрок>"));
                return 0;
            })
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer officer = ctx.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    
                    // ===== ПРОВЕРКА ПРАВ =====
                    boolean isAdmin = ctx.getSource().hasPermission(2);
                    boolean isPolice = PoliceRankManager.get(officer.level()).getOfficer(officer.getUUID()) != null;
                    
                    if (!isAdmin && !isPolice) {
                        officer.sendSystemMessage(Component.literal("§c✖ Только полиция и администраторы могут проверять паспорта!"));
                        return 0;
                    }
                    
                    // ===== ПРОВЕРКА ЧТО ПОЛИЦЕЙСКИЙ НА СМЕНЕ =====
                    if (!isAdmin && !PoliceNPC.isOnDuty(officer)) {
                        officer.sendSystemMessage(Component.literal("§c✖ Вы не на смене! Начните смену у начальника полиции."));
                        return 0;
                    }
                    
                    // Проверка что цель рядом (15 блоков) для полиции
                    if (!isAdmin && officer.distanceTo(target) > 15) {
                        officer.sendSystemMessage(Component.literal("§c✖ Игрок слишком далеко! Подойдите ближе."));
                        return 0;
                    }

                    PassportManager pm = PassportManager.get(officer.level());
                    PassportData data = pm.getOrCreate(target.getUUID(), target.getName().getString());
                    pm.syncFromSystems(target);

                    // ===== КРАСИВЫЙ ВЫВОД =====
                    officer.sendSystemMessage(Component.literal(""));
                    officer.sendSystemMessage(Component.literal("§6§l╔═══════════════════════════════════════════════════════╗"));
                    officer.sendSystemMessage(Component.literal("§6§l║  ПРОВЕРКА ПАСПОРТА                                       ║"));
                    officer.sendSystemMessage(Component.literal("§6§l╠═══════════════════════════════════════════════════════╣"));
                    officer.sendSystemMessage(Component.literal("§f║  §7Игрок:        §e" + target.getName().getString()));
                    officer.sendSystemMessage(Component.literal("§f║  §7Статус:       " + data.getStatus()));
                    officer.sendSystemMessage(Component.literal("§f║  §7Розыск:       " + (data.getWantedLevel() > 0 ? "§c" + data.getWantedLevel() + "★" : "§aНет")));
                    
                    long hours = data.getTotalPlayTime() / 3600;
                    long minutes = (data.getTotalPlayTime() % 3600) / 60;
                    officer.sendSystemMessage(Component.literal("§f║  §7Игровое время: §e" + hours + "ч " + minutes + "м"));
                    officer.sendSystemMessage(Component.literal("§f║  §7Посадок:      §e" + data.getTimesJailed()));
                    officer.sendSystemMessage(Component.literal("§f║  §7Штрафов:      §e" + data.getTotalFines() + "₽"));
                    officer.sendSystemMessage(Component.literal("§6§l╠═══════════════════════════════════════════════════════╣"));
                    
                    if (!data.getViolations().isEmpty()) {
                        officer.sendSystemMessage(Component.literal("§f║  §7Последние нарушения:"));
                        int count = 0;
                        for (Violation v : data.getViolations()) {
                            if (count >= 3) break;
                            officer.sendSystemMessage(Component.literal("§f║    §7▸ " + v.getFormatted()));
                            count++;
                        }
                    } else {
                        officer.sendSystemMessage(Component.literal("§f║  §a✓ Нарушений нет"));
                    }
                    
                    officer.sendSystemMessage(Component.literal("§6§l╚═══════════════════════════════════════════════════════╝"));
                    officer.sendSystemMessage(Component.literal(""));
                    return 1;
                })
            )
        );

        // ===== СБРОСИТЬ ПАСПОРТ (админ) =====
        dispatcher.register(Commands.literal("passportreset")
            .requires(s -> s.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    PassportManager pm = PassportManager.get(target.level());
                    pm.resetPassport(target.getUUID());
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ Паспорт игрока " + target.getName().getString() + " сброшен"), true);
                    return 1;
                })
            )
        );
        
        // ===== СБРОСИТЬ ВСЕ ПАСПОРТА (админ) =====
        dispatcher.register(Commands.literal("passportresetall")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                PassportManager pm = PassportManager.get(ctx.getSource().getLevel());
                pm.resetAllPassports();
                ctx.getSource().sendSuccess(() -> 
                    Component.literal("§a✓ Все паспорта сброшены"), true);
                return 1;
            })
        );
    }
}