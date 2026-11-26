package com.mendi.russianmoneymod.garage.command;

import com.mendi.russianmoneymod.garage.data.GarageManager;
import com.mendi.russianmoneymod.garage.data.OwnedVehicle;
import com.mendi.russianmoneymod.garage.util.VehicleStorageUtil;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

public class GarageAdminCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("garageadmin")
            .requires(s -> s.hasPermission(2))
            .then(Commands.literal("give")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("name", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            return giveVehicle(admin, target, StringArgumentType.getString(ctx, "name").trim());
                        }))))
            .then(Commands.literal("listall")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        GarageManager gm = GarageManager.get(ctx.getSource().getLevel());
                        List<OwnedVehicle> list = gm.getPlayerVehicles(target.getUUID());
                        ctx.getSource().sendSuccess(() -> Component.literal("§6Машины §e"
                            + target.getName().getString() + "§6: §e" + list.size()), false);
                        for (OwnedVehicle v : list)
                            ctx.getSource().sendSuccess(() -> Component.literal(" §e" + v.getParkedName()
                                + " §7(" + v.getState().getDisplay() + "§7)" + (v.isItemBased() ? " §7[IV]" : "")), false);
                        return 1;
                    })))
            .then(Commands.literal("remove")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("name", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            String name = StringArgumentType.getString(ctx, "name").trim();
                            GarageManager gm = GarageManager.get(ctx.getSource().getLevel());
                            OwnedVehicle v = gm.findByName(target, name);
                            if (v == null) { ctx.getSource().sendFailure(Component.literal("§c✖ Не найдено.")); return 0; }
                            String n = gm.adminDeleteVehicle(v);
                            ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Удалено: §e" + n), true);
                            return 1;
                        }))))
            .then(Commands.literal("stats")
                .executes(ctx -> {
                    GarageManager gm = GarageManager.get(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.literal("§6Всего: §e" + gm.getAllVehicles().size()), false);
                    return 1;
                }))
        );
    }

    private static int giveVehicle(ServerPlayer admin, ServerPlayer target, String name) {
        GarageManager gm = GarageManager.get(admin.level());
        if (!gm.isValidName(name)) { admin.sendSystemMessage(Component.literal("§c✖ Имя.")); return 0; }
        if (gm.isNameTaken(target.getUUID(), name)) { admin.sendSystemMessage(Component.literal("§c✖ Имя занято.")); return 0; }

        // Ищем IV-предмет в руке админа
        ItemStack heldItem = admin.getMainHandItem();
        if (VehicleStorageUtil.isIVVehicleItem(heldItem)) {
            var nbt = VehicleStorageUtil.saveItemToNbt(heldItem);
            if (nbt == null) { admin.sendSystemMessage(Component.literal("§c✖ Ошибка.")); return 0; }
            OwnedVehicle v = new OwnedVehicle(UUID.randomUUID(), target.getUUID(),
                target.getName().getString(), heldItem.getItem().toString(), name, nbt);
            v.setParkedName(name);
            v.setItemBased(true);
            gm.addVehicleFromAdmin(v);
            heldItem.shrink(1);
            admin.sendSystemMessage(Component.literal("§a✓ IV-предмет §e" + name + " §aвыдан §e" + target.getName().getString()));
            return 1;
        }

        // Иначе ищем сущность рядом
        Entity found = null;
        var eye = admin.getEyePosition();
        var lookEnd = eye.add(admin.getLookAngle().scale(10));
        for (Entity e : admin.level().getEntitiesOfClass(Entity.class, admin.getBoundingBox().inflate(10))) {
            if (e == admin) continue;
            if (e.position().distanceToSqr(lookEnd) < 4) { found = e; break; }
        }
        if (found == null) {
            for (Entity e : admin.level().getEntitiesOfClass(Entity.class, admin.getBoundingBox().inflate(5))) {
                if (e != admin) { found = e; break; }
            }
        }
        if (found == null) { admin.sendSystemMessage(Component.literal("§c✖ Нет сущности/предмета.")); return 0; }

        var nbt = VehicleStorageUtil.saveEntityToNbt(found);
        if (nbt == null) { admin.sendSystemMessage(Component.literal("§c✖ Ошибка.")); return 0; }
        OwnedVehicle v = new OwnedVehicle(UUID.randomUUID(), target.getUUID(),
            target.getName().getString(), found.getType().toString(), name, nbt);
        v.setParkedName(name);
        v.setItemBased(false);
        v.setParkedLocation(found.getX(), found.getY(), found.getZ(),
            found.getYRot(), found.getXRot(), found.level().dimension().location().toString());
        gm.addVehicleFromAdmin(v);
        VehicleStorageUtil.forceRemoveEntity(found);
        admin.sendSystemMessage(Component.literal("§a✓ §e" + name + " §aвыдано §e" + target.getName().getString()));
        return 1;
    }
}