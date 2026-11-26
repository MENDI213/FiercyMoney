package com.mendi.russianmoneymod.market;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class MarketCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        
        // ===== ИГРОКИ =====
        dispatcher.register(Commands.literal("ah")
            // === ПРОДАЖА 1 ПРЕДМЕТА ===
            .then(Commands.literal("sell")
                .then(Commands.argument("price", IntegerArgumentType.integer(1))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ItemStack held = player.getMainHandItem();
                        if (held.isEmpty()) {
                            player.sendSystemMessage(Component.literal("§c✖ Держите предмет в руке!"));
                            return 0;
                        }
                        int price = IntegerArgumentType.getInteger(ctx, "price");
                        MarketManager mm = MarketManager.get(player.level());
                        mm.addItem(player, held, price, 1); // 1 предмет
                        return 1;
                    })
                )
            )
            // === ПРОДАЖА ВСЕГО СТАКА ===
            .then(Commands.literal("sellall")
                .then(Commands.argument("price", IntegerArgumentType.integer(1))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ItemStack held = player.getMainHandItem();
                        if (held.isEmpty()) {
                            player.sendSystemMessage(Component.literal("§c✖ Держите предмет в руке!"));
                            return 0;
                        }
                        int count = held.getCount();
                        if (count <= 0) {
                            player.sendSystemMessage(Component.literal("§c✖ Ничего нет!"));
                            return 0;
                        }
                        int price = IntegerArgumentType.getInteger(ctx, "price");
                        MarketManager mm = MarketManager.get(player.level());
                        mm.addItem(player, held, price, count); // ВЕСЬ СТАК
                        return 1;
                    })
                )
            )
            // === ПРОДАЖА КОНКРЕТНОГО КОЛИЧЕСТВА ===
            .then(Commands.literal("sellamount")
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                    .then(Commands.argument("price", IntegerArgumentType.integer(1))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ItemStack held = player.getMainHandItem();
                            if (held.isEmpty()) {
                                player.sendSystemMessage(Component.literal("§c✖ Держите предмет в руке!"));
                                return 0;
                            }
                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                            int maxCount = held.getCount();
                            if (amount > maxCount) {
                                player.sendSystemMessage(Component.literal("§c✖ У вас только " + maxCount + " предметов!"));
                                return 0;
                            }
                            int price = IntegerArgumentType.getInteger(ctx, "price");
                            MarketManager mm = MarketManager.get(player.level());
                            mm.addItem(player, held, price, amount);
                            return 1;
                        })
                    )
                )
            )
            // === СПИСОК СВОИХ ТОВАРОВ ===
            .then(Commands.literal("list")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    MarketManager mm = MarketManager.get(player.level());
                    var items = mm.getPlayerItems(player.getUUID());
                    if (items.isEmpty()) {
                        player.sendSystemMessage(Component.literal("§7У вас нет товаров на продаже"));
                    } else {
                        player.sendSystemMessage(Component.literal("§6§l=== ВАШИ ТОВАРЫ ==="));
                        int total = 0;
                        for (MarketItem item : items) {
                            total += item.amount;
                            player.sendSystemMessage(Component.literal(
                                "§f• " + item.itemStack.getDisplayName().getString() +
                                " §7x" + item.amount +
                                " §7- §a" + item.price + "₽ §7(ID: " + item.itemId.toString().substring(0, 8) + ")"
                            ));
                        }
                        player.sendSystemMessage(Component.literal("§7Всего предметов: §e" + total));
                    }
                    return 1;
                })
            )
            // === СНЯТЬ ТОВАР ===
            .then(Commands.literal("remove")
                .then(Commands.argument("id", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String idStr = StringArgumentType.getString(ctx, "id");
                        try {
                            UUID id = UUID.fromString(idStr);
                            MarketManager mm = MarketManager.get(player.level());
                            mm.removeItem(player, id);
                        } catch (IllegalArgumentException e) {
                            player.sendSystemMessage(Component.literal("§c✖ Неверный ID!"));
                        }
                        return 1;
                    })
                )
            )
        );

        // ===== АДМИНЫ =====
        dispatcher.register(Commands.literal("ahadmin")
            .requires(s -> s.hasPermission(2))
            .then(Commands.literal("remove")
                .then(Commands.argument("id", StringArgumentType.word())
                    .executes(ctx -> {
                        String idStr = StringArgumentType.getString(ctx, "id");
                        try {
                            UUID id = UUID.fromString(idStr);
                            MarketManager mm = MarketManager.get(ctx.getSource().getLevel());
                            mm.adminRemoveItem(id);
                            ctx.getSource().sendSuccess(() -> 
                                Component.literal("§a✓ Товар удален"), true);
                        } catch (IllegalArgumentException e) {
                            ctx.getSource().sendFailure(Component.literal("§c✖ Неверный ID!"));
                        }
                        return 1;
                    })
                )
            )
            .then(Commands.literal("block")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        MarketManager mm = MarketManager.get(ctx.getSource().getLevel());
                        mm.blockSeller(target.getUUID());
                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Игрок " + target.getName().getString() + " заблокирован"), true);
                        target.sendSystemMessage(Component.literal("§c✖ Вам запрещено выставлять товары!"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("unblock")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        MarketManager mm = MarketManager.get(ctx.getSource().getLevel());
                        mm.unblockSeller(target.getUUID());
                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Игрок " + target.getName().getString() + " разблокирован"), true);
                        target.sendSystemMessage(Component.literal("§a✓ Вам разрешено выставлять товары"));
                        return 1;
                    })
                )
            )
            .then(Commands.literal("clear")
                .executes(ctx -> {
                    MarketManager mm = MarketManager.get(ctx.getSource().getLevel());
                    mm.clearAll();
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ Все товары удалены"), true);
                    return 1;
                })
            )
        );
    }
}