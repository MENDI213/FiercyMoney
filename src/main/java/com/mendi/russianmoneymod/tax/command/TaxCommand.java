package com.mendi.russianmoneymod.tax.command;

import com.mendi.russianmoneymod.tax.data.TaxManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public class TaxCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        // ============================================================
        // ADMIN
        // ============================================================
        dispatcher.register(Commands.literal("taxadmin")
            .requires(s -> s.hasPermission(2))
            .then(Commands.literal("create")
                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                    .then(Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                            String reason = StringArgumentType.getString(ctx, "reason");
                            TaxManager.get(admin.level()).createAdminTax(amount, reason, admin.level());
                            ok(ctx, "Создан налог " + amount + "₽: " + reason);
                            return 1;
                        }))))
            .then(Commands.literal("list")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        TaxManager tm = TaxManager.get(target.level());
                        StringBuilder sb = new StringBuilder("§6§l=== НАЛОГИ " + target.getName().getString() + " ===\n");
                        for (TaxManager.TaxEntry e : tm.getTaxes(target.getUUID())) {
                            sb.append("§f").append(e.id).append(" §7• ").append(e.name)
                                .append(" • §a").append(e.getCurrentAmount()).append("₽")
                                .append(" • §e").append(e.getStatus())
                                .append(" §7(").append(e.getFormattedTimeLeft()).append(")\n");
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                        return 1;
                    })))
                    .then(Commands.literal("forceoverdueall")
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                    TaxManager tm = TaxManager.get(target.level());
                    int count = tm.forceOverdueAll(target.getUUID());
                    if (count > 0) {
                        ok(ctx, "Принудительно просрочено " + count + " налогов для " + target.getName().getString());
                    } else {
                        fail(ctx, "У игрока нет неоплаченных налогов.");
                    }
                    return count > 0 ? 1 : 0;
                }))
        )
            .then(Commands.literal("forcepay")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("taxId", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            boolean result = TaxManager.get(target.level()).payTax(target,
                                StringArgumentType.getString(ctx, "taxId"));
                            if (result) ok(ctx, "Налог оплачен.");
                            else fail(ctx, "Не удалось оплатить налог.");
                            return result ? 1 : 0;
                        }))))
            .then(Commands.literal("forcepayall")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        boolean result = TaxManager.get(target.level()).payAllTaxes(target);
                        if (result) ok(ctx, "Все налоги оплачены.");
                        else fail(ctx, "Не удалось оплатить налоги.");
                        return result ? 1 : 0;
                    })))
            .then(Commands.literal("remove")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("taxId", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            boolean result = TaxManager.get(target.level()).removeTax(target.getUUID(),
                                StringArgumentType.getString(ctx, "taxId"));
                            if (result) ok(ctx, "Налог удален.");
                            else fail(ctx, "Налог не найден.");
                            return result ? 1 : 0;
                        }))))
            .then(Commands.literal("clear")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        TaxManager.get(target.level()).clearAllTaxes(target.getUUID());
                        ok(ctx, "Налоги игрока очищены.");
                        return 1;
                    })))
            .then(Commands.literal("clearall")
                .executes(ctx -> {
                    TaxManager.get(ctx.getSource().getLevel()).clearAllPlayersTaxes();
                    ok(ctx, "Налоги всех игроков очищены.");
                    return 1;
                }))
            .then(Commands.literal("testplot")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("plotName", StringArgumentType.word())
                        .then(Commands.argument("price", IntegerArgumentType.integer(1))
                            .executes(ctx -> {
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                TaxManager.get(target.level()).addPlotTax(target.getUUID(),
                                    StringArgumentType.getString(ctx, "plotName"),
                                    IntegerArgumentType.getInteger(ctx, "price"));
                                ok(ctx, "Налог за участок добавлен.");
                                return 1;
                            })))))
            .then(Commands.literal("reset")
                .executes(ctx -> {
                    TaxManager.get(ctx.getSource().getLevel()).resetAllTaxTimers();
                    ok(ctx, "Все таймеры налогов сброшены.");
                    return 1;
                }))
            .then(Commands.literal("extend")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("taxId", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            boolean result = TaxManager.get(target.level()).extendTax(target.getUUID(),
                                StringArgumentType.getString(ctx, "taxId"));
                            if (result) ok(ctx, "Налог продлен на новый цикл.");
                            else fail(ctx, "Налог не найден.");
                            return result ? 1 : 0;
                        }))))
            .then(Commands.literal("stats")
                .executes(ctx -> {
                    TaxManager tm = TaxManager.get(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.literal(tm.getStats()), false);
                    return 1;
                }))
            .then(Commands.literal("give")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            boolean result = TaxManager.get(target.level()).giveMoneyToAccount(target,
                                IntegerArgumentType.getInteger(ctx, "amount"));
                            if (result) ok(ctx, "Деньги начислены.");
                            else fail(ctx, "Ошибка начисления.");
                            return result ? 1 : 0;
                        }))))
            .then(Commands.literal("testmass")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("count", IntegerArgumentType.integer(1, 20))
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            TaxManager tm = TaxManager.get(target.level());
                            int count = IntegerArgumentType.getInteger(ctx, "count");
                            for (int i = 1; i <= count; i++)
                                tm.createAdminTaxForPlayer(target.getUUID(), 50 + i * 100, "Тестовый налог #" + i);
                            ok(ctx, "Создано " + count + " тестовых налогов.");
                            return 1;
                        }))))
        );

        // ============================================================
        // НАЛОГОВЫЕ ИНСПЕКТОРЫ
        // ============================================================
        dispatcher.register(Commands.literal("taxinspector")
            .requires(s -> s.hasPermission(2))
            .then(Commands.literal("add")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        TaxManager tm = TaxManager.get(target.level());
                        boolean result = tm.addInspector(target.getUUID());
                        if (result) {
                            ok(ctx, target.getName().getString() + " назначен инспектором.");
                            target.sendSystemMessage(Component.literal(
                                "§6[ФНС] Вы назначены налоговым инспектором. Используйте /taxcase."
                            ));
                        } else fail(ctx, "Игрок уже инспектор.");
                        return result ? 1 : 0;
                    })))
            .then(Commands.literal("remove")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        boolean result = TaxManager.get(target.level()).removeInspector(target.getUUID());
                        if (result) ok(ctx, target.getName().getString() + " лишен полномочий.");
                        else fail(ctx, "Игрок не является инспектором.");
                        return result ? 1 : 0;
                    })))
            .then(Commands.literal("list")
                .executes(ctx -> {
                    TaxManager tm = TaxManager.get(ctx.getSource().getLevel());
                    StringBuilder sb = new StringBuilder("§6§l=== ИНСПЕКТОРЫ ФНС ===\n");
                    for (UUID id : tm.getInspectors()) {
                        ServerPlayer p = ctx.getSource().getServer().getPlayerList().getPlayer(id);
                        sb.append("§f• ").append(p != null ? p.getName().getString() : "офлайн").append('\n');
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    return 1;
                }))
        );

        // ============================================================
        // ДЕЛА ФНС — ТОЛЬКО ИНСПЕКТОРЫ
        // ============================================================
        dispatcher.register(Commands.literal("taxcase")
            .then(Commands.literal("list")
                .requires(TaxCommand::isInspectorOrAdmin)
                .executes(ctx -> {
                    TaxManager tm = TaxManager.get(ctx.getSource().getLevel());
                    StringBuilder sb = new StringBuilder("§6§l=== ДЕЛА ФНС ===\n");
                    if (tm.getOpenCases().isEmpty()) sb.append("§7Открытых дел нет.");
                    else for (TaxManager.TaxCase c : tm.getOpenCases()) {
                        ServerPlayer p = ctx.getSource().getServer().getPlayerList().getPlayer(c.playerId);
                        sb.append("§f").append(c.id).append(" §7• ").append(p != null ? p.getName().getString() : c.playerId)
                            .append(" • §e").append(c.status).append('\n');
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    return 1;
                }))
            .then(Commands.literal("inspect")
                .requires(TaxCommand::isInspectorOrAdmin)
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        TaxManager tm = TaxManager.get(target.level());
                        TaxManager.TaxCase c = tm.getCase(target.getUUID());
                        StringBuilder sb = new StringBuilder("§6§l=== ПРОВЕРКА ФНС ===\n");
                        sb.append("§fИгрок: §e").append(target.getName().getString()).append('\n');
                        sb.append("§fДолг: §c").append(tm.getTotalTaxAmount(target.getUUID())).append("₽\n");
                        sb.append("§fПросрочка: §c").append(tm.getOverdueAmount(target.getUUID())).append("₽\n");
                        if (c != null) sb.append("§fДело: §e").append(c.id).append(" • ").append(c.status).append('\n');
                        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                        return 1;
                    })))
            .then(Commands.literal("assign")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer inspector = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        return TaxManager.get(inspector.level()).assignCase(inspector, target) ? 1 : 0;
                    })))
            .then(Commands.literal("notice")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer inspector = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            return TaxManager.get(inspector.level()).issueNotice(inspector, target,
                                StringArgumentType.getString(ctx, "reason")) ? 1 : 0;
                        }))))
            .then(Commands.literal("freeze")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer inspector = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            return TaxManager.get(inspector.level()).freezePlayer(inspector, target,
                                StringArgumentType.getString(ctx, "reason")) ? 1 : 0;
                        }))))
            .then(Commands.literal("freezehours")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("hours", IntegerArgumentType.integer(1, TaxManager.MAX_INSPECTOR_FREEZE_HOURS))
                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                ServerPlayer inspector = ctx.getSource().getPlayerOrException();
                                ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                return TaxManager.get(inspector.level()).freezeAccount(inspector, target,
                                    IntegerArgumentType.getInteger(ctx, "hours"),
                                    StringArgumentType.getString(ctx, "reason")) ? 1 : 0;
                            })))))
            .then(Commands.literal("unfreeze")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer inspector = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        return TaxManager.get(inspector.level()).unfreezePlayer(inspector, target) ? 1 : 0;
                    })))
            .then(Commands.literal("collect")
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer inspector = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        return TaxManager.get(inspector.level()).collectDebt(inspector, target) ? 1 : 0;
                    })))
                    // Добавить в метод register, после остальных команд taxadmin
            .then(Commands.literal("forceoverdue")
                .then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("taxId", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            String taxId = StringArgumentType.getString(ctx, "taxId");
                            TaxManager tm = TaxManager.get(target.level());
                            if (tm.forceOverdue(target.getUUID(), taxId)) {
                                ok(ctx, "Налог принудительно просрочен для " + target.getName().getString());
                            } else {
                                fail(ctx, "Налог не найден или уже просрочен");
                            }
                            return 1;
                        })))
            )
        );

        // ============================================================
        // ИГРОК
        // ============================================================
        dispatcher.register(Commands.literal("taxinfo")
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                TaxManager tm = TaxManager.get(player.level());
                StringBuilder sb = new StringBuilder("§6§l=== МОИ НАЛОГИ ===\n");
                int total = 0;
                for (TaxManager.TaxEntry e : tm.getTaxes(player.getUUID())) {
                    if (!e.isPaid()) total += e.getCurrentAmount();
                    sb.append("§f").append(e.name).append(" §7• §a").append(e.getCurrentAmount())
                        .append("₽ • §e").append(e.getStatus())
                        .append(" §7(").append(e.getFormattedTimeLeft()).append(")\n");
                }
                sb.append("§fИтого к оплате: §c").append(total).append("₽");
                if (tm.isBlocked(player.getUUID()))
                    sb.append("\n§cСчет заморожен: ").append(tm.getBlockTimeLeft(player.getUUID()) / 60).append(" мин.");
                player.sendSystemMessage(Component.literal(sb.toString()));
                return 1;
            }));

        dispatcher.register(Commands.literal("taxpayall")
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                return TaxManager.get(player.level()).payAllTaxes(player) ? 1 : 0;
            }));
    }

    private static boolean isInspectorOrAdmin(CommandSourceStack source) {
        if (source.hasPermission(2)) return true;
        ServerPlayer p = source.getPlayer();
        return p != null && TaxManager.get(p.level()).isInspector(p.getUUID());
    }

    private static void ok(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal("§a[ФНС] " + text), true);
    }

    private static void fail(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendFailure(Component.literal("§c[ФНС] " + text));
    }
}