// Файл: JailCommand.java
package com.mendi.russianmoneymod.jail.command;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.jail.block.PrisonWallBlock;
import com.mendi.russianmoneymod.jail.data.JailSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class JailCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // Админские команды
        dispatcher.register(Commands.literal("jailadmin")
                .requires(s -> s.hasPermission(2))

                // Создать камеру
                .then(Commands.literal("createcell")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            String id = StringArgumentType.getString(ctx, "id");
                                            String name = StringArgumentType.getString(ctx, "name");

                                            var jail = JailSystem.get(p.level());
                                            if (jail.createCell(id, name, p.blockPosition())) {
                                                ctx.getSource().sendSuccess(() -> 
                                                    Component.literal("§a✓ Камера '" + name + "' создана!"), true);
                                            } else {
                                                ctx.getSource().sendFailure(
                                                    Component.literal("§c✖ Не удалось создать камеру (возможно, уже существует или достигнут лимит)"));
                                            }
                                            return 1;
                                        }))))

                // Удалить камеру
                .then(Commands.literal("deletecell")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String id = StringArgumentType.getString(ctx, "id");

                                    if (JailSystem.get(p.level()).deleteCell(id)) {
                                        ctx.getSource().sendSuccess(() -> 
                                            Component.literal("§a✓ Камера удалена"), true);
                                    } else {
                                        ctx.getSource().sendFailure(
                                            Component.literal("§c✖ Камера не найдена"));
                                    }
                                    return 1;
                                })))

                // Список камер
                .then(Commands.literal("cells")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String list = JailSystem.get(p.level()).getCellsList();
                            ctx.getSource().sendSuccess(() -> Component.literal(list), false);
                            return 1;
                        }))

                // Установить зону передачи
                .then(Commands.literal("settransferzone")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            JailSystem.get(p.level()).setTransferZone(p.blockPosition());
                            ctx.getSource().sendSuccess(() -> 
                                Component.literal("§a✓ Зона передачи установлена на вашей позиции (радиус 10 блоков)"), true);

                            for (int x = -10; x <= 10; x+=2) {
                                for (int z = -10; z <= 10; z+=2) {
                                    if (Math.abs(x) == 10 || Math.abs(z) == 10) {
                                        p.level().addParticle(
                                            net.minecraft.core.particles.ParticleTypes.END_ROD,
                                            p.getX() + x, p.getY() + 1, p.getZ() + z,
                                            0, 0.1, 0
                                        );
                                    }
                                }
                            }
                            return 1;
                        }))

                // Установить точку выхода из тюрьмы
                .then(Commands.literal("setreleasepoint")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            JailSystem.get(p.level()).setReleasePoint(p.blockPosition());
                            ctx.getSource().sendSuccess(() -> 
                                Component.literal("§a✓ Точка выхода из тюрьмы установлена"), true);

                            for (int i = 0; i < 20; i++) {
                                p.level().addParticle(
                                    net.minecraft.core.particles.ParticleTypes.HEART,
                                    p.getX() + (Math.random() - 0.5) * 2,
                                    p.getY() + 1 + Math.random() * 2,
                                    p.getZ() + (Math.random() - 0.5) * 2,
                                    0, 0.1, 0
                                );
                            }
                            return 1;
                        }))

                // Посадить игрока
                .then(Commands.literal("jail")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("minutes", IntegerArgumentType.integer(1))
                                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                    int minutes = IntegerArgumentType.getInteger(ctx, "minutes");
                                                    String reason = StringArgumentType.getString(ctx, "reason");

                                                    JailSystem.get(admin.level()).jailPlayer(admin, target, minutes, reason);
                                                    return 1;
                                                }))
                                        .executes(ctx -> {
                                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int minutes = IntegerArgumentType.getInteger(ctx, "minutes");

                                            JailSystem.get(admin.level()).jailPlayer(admin, target, minutes, null);
                                            return 1;
                                        }))))

                // Освободить игрока
                .then(Commands.literal("release")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                                    if (JailSystem.get(admin.level()).releasePrisoner(target.getUUID(), true)) {
                                        admin.sendSystemMessage(Component.literal(" §a✓ Игрок освобожден"));
                                    } else {
                                        admin.sendSystemMessage(Component.literal(" §c✖ Игрок не в тюрьме"));
                                    }
                                    return 1;
                                })))

                // Информация о камере
                .then(Commands.literal("cellinfo")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String id = StringArgumentType.getString(ctx, "id");

                                    var jail = JailSystem.get(p.level());
                                    var cell = jail.getCell(id);

                                    if (cell != null) {
                                        ctx.getSource().sendSuccess(() -> 
                                            Component.literal(cell.getFormattedInfo()), false);
                                    } else {
                                        ctx.getSource().sendFailure(
                                            Component.literal("§c✖ Камера не найдена"));
                                    }
                                    return 1;
                                })))

                // Изменить срок заключенному
                .then(Commands.literal("settime")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("minutes", IntegerArgumentType.integer(1))
                                        .executes(ctx -> {
                                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int newMinutes = IntegerArgumentType.getInteger(ctx, "minutes");

                                            var jail = JailSystem.get(admin.level());

                                            if (!jail.isInJail(target.getUUID())) {
                                                admin.sendSystemMessage(Component.literal(" §c✖ Игрок не в тюрьме!"));
                                                return 0;
                                            }

                                            var prisoner = jail.getPrisoner(target.getUUID());
                                            if (prisoner == null) {
                                                admin.sendSystemMessage(Component.literal(" §c✖ Ошибка получения данных!"));
                                                return 0;
                                            }

                                            long oldMinutes = prisoner.getRemainingMinutes();

                                            long newReleaseTime = System.currentTimeMillis() + (newMinutes * 60 * 1000);
                                            prisoner.releaseTime = newReleaseTime;
                                            jail.setDirty();

                                            target.getPersistentData().putLong("jail_time", prisoner.getRemainingSeconds());

                                            admin.sendSystemMessage(Component.literal(""));
                                            admin.sendSystemMessage(Component.literal("§e§l╔══════════════════════════╗"));
                                            admin.sendSystemMessage(Component.literal("§e§l║     СРОК ИЗМЕНЕН         ║"));
                                            admin.sendSystemMessage(Component.literal("§e§l╚══════════════════════════╝"));
                                            admin.sendSystemMessage(Component.literal(" §fИгрок: §e" + target.getName().getString()));
                                            admin.sendSystemMessage(Component.literal(" §fБыло: §7" + oldMinutes + " мин"));
                                            admin.sendSystemMessage(Component.literal(" §fСтало: §a" + newMinutes + " мин"));
                                            admin.sendSystemMessage(Component.literal(""));

                                            target.sendSystemMessage(Component.literal(""));
                                            target.sendSystemMessage(Component.literal("§e§l╔══════════════════════════╗"));
                                            target.sendSystemMessage(Component.literal("§e§l║     СРОК ИЗМЕНЕН         ║"));
                                            target.sendSystemMessage(Component.literal("§e§l╚══════════════════════════╝"));
                                            target.sendSystemMessage(Component.literal(" §fНовый срок: §e" + newMinutes + " мин"));
                                            target.sendSystemMessage(Component.literal(""));

                                            RussianMoneyMod.LOGGER.info("Администратор {} изменил срок игроку {} с {} мин на {} мин",
                                                admin.getName().getString(), target.getName().getString(), oldMinutes, newMinutes);

                                            return 1;
                                        }))))

                // Список заключенных
                .then(Commands.literal("prisoners")
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String list = JailSystem.get(p.level()).getPrisonersList();
                            ctx.getSource().sendSuccess(() -> Component.literal(list), false);
                            return 1;
                        }))

                // Информация о игроке
                .then(Commands.literal("info")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                                    String info = JailSystem.get(p.level()).getPrisonerInfo(target.getUUID());
                                    if (info != null) {
                                        ctx.getSource().sendSuccess(() -> Component.literal(info), false);
                                    } else {
                                        ctx.getSource().sendFailure(
                                            Component.literal("§c✖ Игрок не в тюрьме"));
                                    }
                                    return 1;
                                })))

                // Установить точку побега
                .then(Commands.literal("setescapepoint")
                    .requires(s -> s.hasPermission(2))
                    .executes(ctx -> {
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        JailSystem.get(p.level()).setEscapePoint(p.blockPosition());
                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Точка побега установлена на вашей позиции"), true);

                        for (int i = 0; i < 30; i++) {
                            p.level().addParticle(
                                net.minecraft.core.particles.ParticleTypes.FIREWORK,
                                p.getX() + (Math.random() - 0.5) * 3,
                                p.getY() + 1 + Math.random() * 2,
                                p.getZ() + (Math.random() - 0.5) * 3,
                                0, 0.1, 0
                            );
                        }
                        return 1;
                    }))

                // Сбросить счетчик побегов игрока
                .then(Commands.literal("resetescapestats")
                    .requires(s -> s.hasPermission(2))
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                            admin.sendSystemMessage(Component.literal(
                                "§a✓ Статистика побегов игрока " + target.getName().getString() + " сброшена"
                            ));
                            return 1;
                        })))
        );

        // Команда для полиции
        dispatcher.register(Commands.literal("transferprisoner")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer officer = ctx.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                            JailSystem.get(officer.level()).transferPrisoner(officer, target);
                            return 1;
                        })));

        // Информационная команда для игроков
        dispatcher.register(Commands.literal("jailtime")
                .executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    var jail = JailSystem.get(p.level());

                    if (jail.isInJail(p.getUUID())) {
                        String info = jail.getPrisonerInfo(p.getUUID());
                        ctx.getSource().sendSuccess(() -> Component.literal(info), false);
                    } else {
                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✓ Вы не в тюрьме"), false);
                    }
                    return 1;
                }));
    }
}