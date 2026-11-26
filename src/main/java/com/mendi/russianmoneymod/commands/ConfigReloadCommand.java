package com.mendi.russianmoneymod.commands;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ConfigManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ConfigReloadCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rmreload")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                try {
                    CommandSourceStack source = ctx.getSource();

                    source.sendSuccess(() -> Component.literal("§e⚡ Перезагрузка конфигов..."), true);

                    ConfigManager.reloadAll();

                    if (source.getServer() != null) {
                        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
                            player.sendSystemMessage(Component.literal("§a✓ Конфиги мода перезагружены!"));
                            player.level().addParticle(
                                net.minecraft.core.particles.ParticleTypes.FIREWORK,
                                player.getX(), player.getY() + 1, player.getZ(),
                                0, 0.1, 0
                            );
                        }
                    }

                    source.sendSuccess(() -> Component.literal("§a✓ Конфиги успешно перезагружены!"), true);

                    RussianMoneyMod.LOGGER.info("Конфиги перезагружены по команде от {}",
                        source.getPlayer() != null ? source.getPlayer().getName().getString() : "CONSOLE");

                    return 1;

                } catch (Exception e) {
                    ctx.getSource().sendFailure(
                        Component.literal("§c✖ Ошибка при перезагрузке: " + e.getMessage())
                    );
                    RussianMoneyMod.LOGGER.error("Ошибка перезагрузки конфигов", e);
                    return 0;
                }
            }));

        // Дополнительная команда для просмотра некоторых параметров (уже была в исходном коде)
        dispatcher.register(Commands.literal("rmconfig")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                try {
                    ConfigManager.ensureLoaded();

                    StringBuilder configInfo = new StringBuilder();
                    configInfo.append("§6§l╔══════════════════════════╗\n");
                    configInfo.append("§6§l║     КОНФИГИ МОДА         ║\n");
                    configInfo.append("§6§l╚══════════════════════════╝\n");

                    configInfo.append("§f┌────────────────────────────┐\n");
                    configInfo.append("§f│ §7Премия за арест: §a").append(ConfigManager.BONUS_PER_ARREST).append("₽\n");
                    configInfo.append("§f│ §7Базовая зарплата: §a").append(ConfigManager.BASE_SALARY).append("₽\n");
                    configInfo.append("§f├────────────────────────────┤\n");
                    configInfo.append("§f│ §7Сроки за ключение:\n");
                    configInfo.append("§f│   1★: §e").append(ConfigManager.JAIL_TIME_1).append(" мин\n");
                    configInfo.append("§f│   2★: §e").append(ConfigManager.JAIL_TIME_2).append(" мин\n");
                    configInfo.append("§f│   3★: §e").append(ConfigManager.JAIL_TIME_3).append(" мин\n");
                    configInfo.append("§f│   4★: §e").append(ConfigManager.JAIL_TIME_4).append(" мин\n");
                    configInfo.append("§f│   5★: §e").append(ConfigManager.JAIL_TIME_5).append(" мин\n");
                    configInfo.append("§f│   6★: §e").append(ConfigManager.JAIL_TIME_6).append(" мин\n");
                    configInfo.append("§f└────────────────────────────┘\n");

                    ctx.getSource().sendSuccess(() -> Component.literal(configInfo.toString()), false);

                    return 1;

                } catch (Exception e) {
                    ctx.getSource().sendFailure(Component.literal("§c✖ Ошибка: " + e.getMessage()));
                    return 0;
                }
            }));
    }
}