package com.mendi.russianmoneymod.police.search;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class SearchCommand {
    private SearchCommand() {
    }

    private static boolean isPoliceOrAdmin(CommandSourceStack source) {
        return source.hasPermission(2) || (source.getEntity() instanceof ServerPlayer player
                && SearchSecurity.isPoliceOrAdmin(player));
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("search")
                .requires(SearchCommand::isPoliceOrAdmin)
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer officer = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");

                            String error = SearchSecurity.validate(officer, target);
                            if (error != null && !officer.hasPermissions(2)) {
                                officer.sendSystemMessage(Component.literal(error));
                                return 0;
                            }
                            if (officer.hasPermissions(2)) {
                                // Админ всё равно должен быть рядом, но может обыскивать без наручников.
                                if (officer == target) {
                                    officer.sendSystemMessage(Component.literal("§c✖ Нельзя обыскать самого себя!"));
                                    return 0;
                                }
                                if (officer.level() != target.level()) {
                                    officer.sendSystemMessage(Component.literal("§c✖ Игрок находится в другом измерении!"));
                                    return 0;
                                }
                                if (officer.distanceToSqr(target) > SearchSecurity.MAX_DISTANCE * SearchSecurity.MAX_DISTANCE) {
                                    officer.sendSystemMessage(Component.literal("§c✖ Слишком далеко! Подойдите ближе."));
                                    return 0;
                                }
                            }

                            SearchOpenPacket.send(officer, target);
                            officer.sendSystemMessage(Component.literal(
                                    "§a✓ Обыск игрока §e" + target.getName().getString() + " §aоткрыт!"));
                            target.sendSystemMessage(Component.literal(
                                    "§c⚠ Вас обыскивает полиция!"));
                            return 1;
                        })));

        dispatcher.register(Commands.literal("returnitem")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("itemId", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            String itemId = StringArgumentType.getString(ctx, "itemId");
                            SearchManager sm = SearchManager.get(admin.level());

                            for (var entry : sm.getSeizedItemsMap().entrySet()) {
                                UUID playerId = entry.getKey();
                                for (SearchManager.SeizedItem item : entry.getValue()) {
                                    if (item.id.equals(itemId)) {
                                        if (sm.returnItem(admin, playerId, itemId)) {
                                            return 1;
                                        }
                                    }
                                }
                            }

                            admin.sendSystemMessage(Component.literal("§c✖ Предмет с ID " + itemId + " не найден!"));
                            return 0;
                        })));

        dispatcher.register(Commands.literal("returnall")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            return SearchManager.get(admin.level()).returnAllItems(admin, target.getUUID()) ? 1 : 0;
                        })));

        dispatcher.register(Commands.literal("seizedlist")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            admin.sendSystemMessage(Component.literal(
                                    SearchManager.get(admin.level()).getSeizedList(target.getUUID())));
                            return 1;
                        })));

        dispatcher.register(Commands.literal("seizedall")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    SearchManager sm = SearchManager.get(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.literal(sm.getAllSeizedList()), false);
                    return 1;
                }));

        dispatcher.register(Commands.literal("clearseized")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                            SearchManager.get(admin.level()).clearSeizedItems(target.getUUID());
                            admin.sendSystemMessage(Component.literal(
                                    "§a✓ Все изъятые предметы игрока §e" + target.getName().getString() + " §aудалены."));
                            return 1;
                        })));
    }
}
