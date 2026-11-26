package com.mendi.russianmoneymod.commands;

import com.mendi.russianmoneymod.bandit.BanditManager;
import com.mendi.russianmoneymod.blindfold.BlindfoldManager;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Административное управление наручниками и верёвкой. */
public final class RestraintCommand {
    private RestraintCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("handcuff")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    ServerPlayer admin = ctx.getSource().getPlayer();
                    if (admin == null) {
                        ctx.getSource().sendFailure(Component.literal("§cКоманду должен выполнять игрок."));
                        return 0;
                    }
                    if (HandcuffManager.isCuffed(target)) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ Игрок уже в наручниках."));
                        return 0;
                    }
                    HandcuffManager.cuffSuspect(admin, target);
                    ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Наручники надеты на §e" + target.getName().getString()), true);
                    return 1;
                })));

        dispatcher.register(Commands.literal("unhandcuff")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    if (!HandcuffManager.isCuffed(target)) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ Игрок не в наручниках."));
                        return 0;
                    }
                    HandcuffManager.releaseSuspect(target);
                    ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Наручники сняты с §e" + target.getName().getString()), true);
                    return 1;
                })));

        dispatcher.register(Commands.literal("tie")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    ServerPlayer admin = ctx.getSource().getPlayer();
                    if (admin == null) {
                        ctx.getSource().sendFailure(Component.literal("§cКоманду должен выполнять игрок."));
                        return 0;
                    }
                    if (BanditManager.isTied(target)) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ Игрок уже связан."));
                        return 0;
                    }
                    BanditManager.tiePlayer(admin, target);
                    ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Игрок §e" + target.getName().getString() + " §aсвязан."), true);
                    return 1;
                })));

        dispatcher.register(Commands.literal("untie")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    if (!BanditManager.isTied(target)) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ Игрок не связан."));
                        return 0;
                    }
                    BanditManager.untiePlayer(target);
                    ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Игрок §e" + target.getName().getString() + " §aразвязан."), true);
                    return 1;
                })));
        // ===== МЕШОК =====
        dispatcher.register(Commands.literal("bag")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    if (BlindfoldManager.isBlindfolded(target)) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ Игрок уже в мешке."));
                        return 0;
                    }
                    BlindfoldManager.equip(admin, target);
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ Мешок надет на §e" + target.getName().getString()), true);
                    return 1;
                })));

        dispatcher.register(Commands.literal("unbag")
            .requires(source -> source.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    if (!BlindfoldManager.isBlindfolded(target)) {
                        ctx.getSource().sendFailure(Component.literal("§c✖ Игрок не в мешке."));
                        return 0;
                    }
                    BlindfoldManager.remove(target);
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ Мешок снят с §e" + target.getName().getString()), true);
                    return 1;
                })));
    }
}
