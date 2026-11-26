package com.mendi.russianmoneymod.garage.command;

import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.garage.data.GarageManager;
import com.mendi.russianmoneymod.garage.data.OwnedVehicle;
import com.mendi.russianmoneymod.garage.data.VehicleState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;

public class GarageCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("garage")
            .executes(GarageCommand::listVehicles)
            .then(Commands.literal("list").executes(GarageCommand::listVehicles))
            .then(Commands.literal("help").executes(GarageCommand::showHelp))
            .then(Commands.literal("park")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                    .executes(c -> park(c, StringArgumentType.getString(c, "name")))))
            .then(Commands.literal("market").executes(GarageCommand::market))
            .then(Commands.literal("unpark")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                    .executes(c -> unpark(c, StringArgumentType.getString(c, "name")))))
            .then(Commands.literal("tp")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                    .executes(c -> teleport(c, StringArgumentType.getString(c, "name")))))
            .then(Commands.literal("info")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                    .executes(c -> info(c, StringArgumentType.getString(c, "name")))))
            .then(Commands.literal("rename")
                .then(Commands.argument("oldname", StringArgumentType.string())
                    .then(Commands.argument("newname", StringArgumentType.greedyString())
                        .executes(c -> rename(c, StringArgumentType.getString(c, "oldname"),
                            StringArgumentType.getString(c, "newname"))))))
            .then(Commands.literal("sell")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                    .then(Commands.argument("price", LongArgumentType.longArg(1))
                        .executes(c -> sell(c, StringArgumentType.getString(c, "name"),
                            LongArgumentType.getLong(c, "price"))))))
            .then(Commands.literal("unsell")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                    .executes(c -> unsell(c, StringArgumentType.getString(c, "name")))))
            .then(Commands.literal("buy")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                    .executes(c -> buy(c, StringArgumentType.getString(c, "name")))))
            .then(Commands.literal("destroy")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                    .executes(c -> destroy(c, StringArgumentType.getString(c, "name")))))
        );
    }

    private static int listVehicles(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        List<OwnedVehicle> list = gm.getPlayerVehicles(p.getUUID());
        int max = ServerConfig.COMMON.garage.maxVehiclesPerPlayer.get();
        p.sendSystemMessage(Component.literal(""));
        p.sendSystemMessage(Component.literal("§6§l╔══════════════════════════════════════╗"));
        p.sendSystemMessage(Component.literal("§6§l║             ВАШ ГАРАЖ                 ║"));
        p.sendSystemMessage(Component.literal("§6§l╚══════════════════════════════════════╝"));
        if (list.isEmpty()) {
            p.sendSystemMessage(Component.literal(" §7Машин нет. Сядь в машину и §e/garage park <имя>"));
        } else {
            p.sendSystemMessage(Component.literal(" §7Машин: §e" + list.size() + "§7/§e" + max));
            for (OwnedVehicle v : list) {
                String col = v.getState() == VehicleState.PARKED ? "§a" : "§e";
                String sale = v.isForSale() ? " §c[ПРОДАЖА " + v.getSalePrice() + "₽]" : "";
                String type = v.isItemBased() ? " §7[IV]" : "";
                p.sendSystemMessage(Component.literal(" §e" + v.getParkedName() + type + " " + col
                    + "(" + v.getState().getDisplay() + "§r" + col + ")" + sale));
            }
        }
        p.sendSystemMessage(Component.literal(""));
        return 1;
    }

    private static int showHelp(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        p.sendSystemMessage(Component.literal(""));
        p.sendSystemMessage(Component.literal("§6§l=== ГАРАЖ ==="));
        p.sendSystemMessage(Component.literal("§eIV-машины: сломай ключом (Shift+ЛКМ), потом /garage park <имя>"));
        p.sendSystemMessage(Component.literal("§e/garage unpark <имя> §7— выдать предмет IV или спавн обычной"));
        p.sendSystemMessage(Component.literal("§e/garage tp <имя> §7— то же, но издалека (платно)"));
        p.sendSystemMessage(Component.literal("§e/garage info <имя>"));
        p.sendSystemMessage(Component.literal("§e/garage rename <старое> <новое>"));
        p.sendSystemMessage(Component.literal("§e/garage sell <имя> <цена>"));
        p.sendSystemMessage(Component.literal("§e/garage unsell <имя>"));
        p.sendSystemMessage(Component.literal("§e/garage market"));
        p.sendSystemMessage(Component.literal("§e/garage buy <имя>"));
        p.sendSystemMessage(Component.literal("§e/garage destroy <имя>"));
        p.sendSystemMessage(Component.literal(""));
        return 1;
    }

    private static int park(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        Entity v = p.getVehicle();
        if (v == null) {
            // Может быть, игрок уже сломал машину ключом и предмет в инвентаре?
            // Тогда park без сидения в машине — пробуем найти IV-предмет.
            // Но для простоты требуем сесть в машину, либо использовать /garageadmin give.
            p.sendSystemMessage(Component.literal("§c✖ Сядьте в машину! (IV: сломай ключом, потом сядь в предмет? Нет — см. help)"));
            return 0;
        }
        return GarageManager.get(p.level()).parkVehicle(p, v, name.trim()) ? 1 : 0;
    }

    private static int unpark(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        OwnedVehicle v = gm.findByName(p, name.trim());
        if (v == null) { p.sendSystemMessage(Component.literal("§c✖ Не найдено.")); return 0; }
        return gm.unparkVehicle(p, v) ? 1 : 0;
    }

    private static int teleport(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        OwnedVehicle v = gm.findByName(p, name.trim());
        if (v == null) { p.sendSystemMessage(Component.literal("§c✖ Не найдено.")); return 0; }
        return gm.teleportVehicleToPlayer(p, v) ? 1 : 0;
    }

    private static int info(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        OwnedVehicle v = gm.findByName(p, name.trim());
        if (v == null) { p.sendSystemMessage(Component.literal("§c✖ Не найдено.")); return 0; }
        p.sendSystemMessage(Component.literal(""));
        p.sendSystemMessage(Component.literal("§6§l=== " + v.getParkedName() + " ==="));
        p.sendSystemMessage(Component.literal(" §fТип: §7" + v.getVehicleTypeId() + (v.isItemBased() ? " §7(IV)" : "")));
        p.sendSystemMessage(Component.literal(" §fСостояние: " + v.getState().getDisplay()));
        p.sendSystemMessage(Component.literal(" §fВладелец: §e" + v.getOwnerName()));
        if (v.getParkedDimension() != null) {
            p.sendSystemMessage(Component.literal(" §fПозиция: §e" + String.format("%.1f, %.1f, %.1f",
                v.getParkedX(), v.getParkedY(), v.getParkedZ())));
        }
        if (v.isForSale()) p.sendSystemMessage(Component.literal(" §c§lПродажа: §e" + v.getSalePrice() + "₽"));
        p.sendSystemMessage(Component.literal(""));
        return 1;
    }

    private static int rename(CommandContext<CommandSourceStack> ctx, String oldName, String newName) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        OwnedVehicle v = gm.findByName(p, oldName.trim());
        if (v == null) { p.sendSystemMessage(Component.literal("§c✖ Не найдено.")); return 0; }
        return gm.renameVehicle(p, v, newName.trim()) ? 1 : 0;
    }

    private static int sell(CommandContext<CommandSourceStack> ctx, String name, long price) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        OwnedVehicle v = gm.findByName(p, name.trim());
        if (v == null) { p.sendSystemMessage(Component.literal("§c✖ Не найдено.")); return 0; }
        return gm.listForSale(p, v, price) ? 1 : 0;
    }

    private static int unsell(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        OwnedVehicle v = gm.findByName(p, name.trim());
        if (v == null) { p.sendSystemMessage(Component.literal("§c✖ Не найдено.")); return 0; }
        return gm.cancelSale(p, v) ? 1 : 0;
    }

    private static int buy(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        OwnedVehicle v = gm.findForSaleByName(name.trim());
        if (v == null) { p.sendSystemMessage(Component.literal("§c✖ Нет на продаже.")); return 0; }
        return gm.buyVehicle(p, v) ? 1 : 0;
    }

    private static int market(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        List<OwnedVehicle> list = GarageManager.get(p.level()).getVehiclesForSale();
        p.sendSystemMessage(Component.literal(""));
        p.sendSystemMessage(Component.literal("§6§l=== МАШИНЫ НА ПРОДАЖЕ ==="));
        if (list.isEmpty()) p.sendSystemMessage(Component.literal(" §7Пусто."));
        else for (OwnedVehicle v : list)
            p.sendSystemMessage(Component.literal(" §e" + v.getParkedName()
                + " §7— §a" + v.getSalePrice() + "₽ §7(§e" + v.getOwnerName() + "§7)"));
        p.sendSystemMessage(Component.literal(""));
        return 1;
    }

    private static int destroy(CommandContext<CommandSourceStack> ctx, String name) {
        ServerPlayer p = ctx.getSource().getPlayer(); if (p == null) return 0;
        GarageManager gm = GarageManager.get(p.level());
        OwnedVehicle v = gm.findByName(p, name.trim());
        if (v == null) { p.sendSystemMessage(Component.literal("§c✖ Не найдено.")); return 0; }
        return gm.destroyVehicle(p, v) ? 1 : 0;
    }
}