// Файл: TaxFreezeCommand.java
package com.mendi.russianmoneymod.command;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.BankSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class TaxFreezeCommand {

    private static final Set<UUID> taxInspectors = new HashSet<>();

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        // ===== ВЫДАЧА ПРАВ НАЛОГОВОЙ (админ) =====
        dispatcher.register(Commands.literal("givetax")
            .requires(s -> s.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                    taxInspectors.add(target.getUUID());

                    admin.sendSystemMessage(Component.literal("§a✓ Игрок §e" + target.getName().getString() + " §aполучил доступ к налоговой блокировке!"));

                    target.sendSystemMessage(Component.literal(""));
                    target.sendSystemMessage(Component.literal("§6§l╔══════════════════════════╗"));
                    target.sendSystemMessage(Component.literal("§6§l║     НАЛОГОВАЯ СЛУЖБА      ║"));
                    target.sendSystemMessage(Component.literal("§6§l╚══════════════════════════╝"));
                    target.sendSystemMessage(Component.literal(" §fВы получили доступ к блокировке счетов!"));
                    target.sendSystemMessage(Component.literal(" §fКоманды:"));
                    target.sendSystemMessage(Component.literal("   §e/taxfreeze <игрок> <причина>"));
                    target.sendSystemMessage(Component.literal("   §e/taxunfreeze <игрок>"));
                    target.sendSystemMessage(Component.literal(" §fСрок блокировки: §c2 часа"));
                    target.sendSystemMessage(Component.literal(""));

                    return 1;
                })));

        // ===== БЛОКИРОВКА НА 2 ЧАСА (налоговая) =====
        dispatcher.register(Commands.literal("taxfreeze")
            .requires(s -> {
                if (s.getPlayer() == null) return false;
                return taxInspectors.contains(s.getPlayer().getUUID());
            })
            .then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("reason", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        ServerPlayer taxman = ctx.getSource().getPlayerOrException();
                        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                        String reason = StringArgumentType.getString(ctx, "reason");

                        var bank = BankSystem.get(target.level());
                        var account = bank.getAccount(target.getUUID());

                        if (account == null) {
                            taxman.sendSystemMessage(Component.literal("§c✖ У игрока нет банковского счета!"));
                            return 0;
                        }

                        account.freeze("§6НАЛОГОВАЯ", 2, reason);
                        bank.setDirty();

                        taxman.sendSystemMessage(Component.literal(""));
                        taxman.sendSystemMessage(Component.literal("§6§l╔══════════════════════════╗"));
                        taxman.sendSystemMessage(Component.literal("§6§l║     СЧЁТ ЗАБЛОКИРОВАН     ║"));
                        taxman.sendSystemMessage(Component.literal("§6§l╚══════════════════════════╝"));
                        taxman.sendSystemMessage(Component.literal(" §fИгрок: §e" + target.getName().getString()));
                        taxman.sendSystemMessage(Component.literal(" §fСрок: §c2 часа"));
                        taxman.sendSystemMessage(Component.literal(" §fПричина: §7" + reason));
                        taxman.sendSystemMessage(Component.literal(""));

                        target.sendSystemMessage(Component.literal(""));
                        target.sendSystemMessage(Component.literal("§c§l╔═══════════════════════════════════╗"));
                        target.sendSystemMessage(Component.literal("§c§l║     ФЕДЕРАЛЬНАЯ НАЛОГОВАЯ СЛУЖБА   ║"));
                        target.sendSystemMessage(Component.literal("§c§l╚═══════════════════════════════════╝"));
                        target.sendSystemMessage(Component.literal(" §fУважаемый налогоплательщик!"));
                        target.sendSystemMessage(Component.literal(""));
                        target.sendSystemMessage(Component.literal(" §fВаш банковский счёт §cЗАБЛОКИРОВАН §fна §c2 часа"));
                        target.sendSystemMessage(Component.literal(" §fв связи с выявленными нарушениями:"));
                        target.sendSystemMessage(Component.literal(" §7" + reason));
                        target.sendSystemMessage(Component.literal(""));
                        target.sendSystemMessage(Component.literal(" §c⚠ Любые банковские операции временно недоступны! ⚠"));
                        target.sendSystemMessage(Component.literal(""));

                        return 1;
                    }))));

        // ===== РАЗБЛОКИРОВКА (налоговая) =====
        dispatcher.register(Commands.literal("taxunfreeze")
            .requires(s -> {
                if (s.getPlayer() == null) return false;
                return taxInspectors.contains(s.getPlayer().getUUID());
            })
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer taxman = ctx.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                    var bank = BankSystem.get(target.level());
                    var account = bank.getAccount(target.getUUID());

                    if (account == null) {
                        taxman.sendSystemMessage(Component.literal("§c✖ У игрока нет банковского счета!"));
                        return 0;
                    }

                    account.unfreeze();
                    bank.setDirty();

                    taxman.sendSystemMessage(Component.literal("§a✓ Счёт игрока §e" + target.getName().getString() + " §aразблокирован"));
                    target.sendSystemMessage(Component.literal("§a✓ ФНС разблокировала ваш банковский счёт!"));

                    return 1;
                })));

        // ===== УДАЛЕНИЕ ИЗ НАЛОГОВОЙ (админ) =====
        dispatcher.register(Commands.literal("removetax")
            .requires(s -> s.hasPermission(2))
            .then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> {
                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                    if (taxInspectors.remove(target.getUUID())) {
                        admin.sendSystemMessage(Component.literal("§a✓ Игрок §e" + target.getName().getString() + " §aудалён из налоговой"));
                        target.sendSystemMessage(Component.literal("§c✖ Вы больше не сотрудник налоговой"));
                    } else {
                        admin.sendSystemMessage(Component.literal("§c✖ Игрок не является сотрудником налоговой"));
                    }

                    return 1;
                })));

        // ===== СПИСОК НАЛОГОВОЙ =====
        dispatcher.register(Commands.literal("taxlist")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                StringBuilder sb = new StringBuilder();
                sb.append("§6§l╔══════════════════════════╗\n");
                sb.append("§6§l║     НАЛОГОВАЯ СЛУЖБА     ║\n");
                sb.append("§6§l╚══════════════════════════╝\n");

                if (taxInspectors.isEmpty()) {
                    sb.append("§7Налоговых инспекторов нет\n");
                } else {
                    for (UUID uuid : taxInspectors) {
                        Player player = ctx.getSource().getServer().getPlayerList().getPlayer(uuid);
                        if (player != null) {
                            sb.append("§f• §e").append(player.getName().getString()).append("\n");
                        } else {
                            sb.append("§f• §7Офлайн игрок\n");
                        }
                    }
                }

                ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                return 1;
            }));
    }
}