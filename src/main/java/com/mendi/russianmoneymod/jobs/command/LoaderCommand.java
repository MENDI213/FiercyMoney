package com.mendi.russianmoneymod.jobs.command;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.jobs.data.DeliveryPoint;
import com.mendi.russianmoneymod.jobs.data.LoaderProgressManager;
import com.mendi.russianmoneymod.jobs.data.TransportManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class LoaderCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // ============================================================
        // АДМИНСКИЕ КОМАНДЫ (OP 2+)
        // ============================================================
        
        // ---- Установить зону загрузки (А) ----
        dispatcher.register(Commands.literal("setloadzone")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    TransportManager.get(player.level()).setLoadZone(player.blockPosition());
                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ Зона загрузки установлена на вашей позиции!"), true);
                    
                    // Визуальный эффект
                    for (int i = 0; i < 30; i++) {
                        player.level().addParticle(
                            net.minecraft.core.particles.ParticleTypes.FIREWORK,
                            player.getX() + (Math.random() - 0.5) * 3,
                            player.getY() + 1 + Math.random() * 3,
                            player.getZ() + (Math.random() - 0.5) * 3,
                            0, 0.1, 0
                        );
                    }
                    return 1;
                }));

        // ---- Создать точку доставки (Б) с наградой ----
        dispatcher.register(Commands.literal("setdeliverypoint")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("reward", IntegerArgumentType.integer(100, 100000))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String name = StringArgumentType.getString(ctx, "name");
                                    int reward = IntegerArgumentType.getInteger(ctx, "reward");
                                    boolean added = TransportManager.get(player.level())
                                            .addDeliveryPoint(name, player.blockPosition(), reward);
                                    if (added) {
                                        ctx.getSource().sendSuccess(() -> 
                                            Component.literal("§a✓ Точка '" + name + "' создана! Награда: " + reward + "₽"), true);
                                        
                                        // Визуальный эффект
                                        for (int i = 0; i < 30; i++) {
                                            player.level().addParticle(
                                                net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                                                player.getX() + (Math.random() - 0.5) * 3,
                                                player.getY() + 1 + Math.random() * 3,
                                                player.getZ() + (Math.random() - 0.5) * 3,
                                                0, 0.1, 0
                                            );
                                        }
                                    } else {
                                        ctx.getSource().sendFailure(Component.literal("§c✖ Точка с таким именем уже существует"));
                                    }
                                    return 1;
                                }))));

        // ---- УДАЛИТЬ ТОЧКУ ДОСТАВКИ (НОВАЯ КОМАНДА) ----
        dispatcher.register(Commands.literal("removedeliverypoint")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            TransportManager tm = TransportManager.get(player.level());
                            
                            // Проверяем, существует ли точка
                            DeliveryPoint dp = tm.getDeliveryPoint(name);
                            if (dp == null) {
                                ctx.getSource().sendFailure(Component.literal("§c✖ Точка '" + name + "' не найдена!"));
                                ctx.getSource().sendFailure(Component.literal("§7Используйте /listdeliverypoints чтобы увидеть все точки"));
                                return 0;
                            }
                            
                            // Удаляем
                            boolean removed = tm.removeDeliveryPoint(name);
                            if (removed) {
                                ctx.getSource().sendSuccess(() -> 
                                    Component.literal("§a✓ Точка '" + name + "' удалена!"), true);
                                
                                // Визуальный эффект
                                for (int i = 0; i < 20; i++) {
                                    player.level().addParticle(
                                        net.minecraft.core.particles.ParticleTypes.SMOKE,
                                        dp.pos.getX() + 0.5 + (Math.random() - 0.5) * 3,
                                        dp.pos.getY() + 1 + Math.random() * 3,
                                        dp.pos.getZ() + 0.5 + (Math.random() - 0.5) * 3,
                                        0, 0.1, 0
                                    );
                                }
                            } else {
                                ctx.getSource().sendFailure(Component.literal("§c✖ Не удалось удалить точку"));
                            }
                            return 1;
                        })));

        // ---- Список всех точек доставки ----
        dispatcher.register(Commands.literal("listdeliverypoints")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    TransportManager tm = TransportManager.get(ctx.getSource().getLevel());
                    if (tm.getDeliveryPoints().isEmpty()) {
                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§7Точек доставки нет. Создайте через /setdeliverypoint"), false);
                    } else {
                        StringBuilder sb = new StringBuilder();
                        sb.append("§6§l╔═══════════════════════════════════════╗\n");
                        sb.append("§6§l║        ТОЧКИ ДОСТАВКИ               ║\n");
                        sb.append("§6§l╚═══════════════════════════════════════╝\n");
                        
                        int i = 1;
                        for (DeliveryPoint dp : tm.getDeliveryPoints()) {
                            sb.append("§f┌────────────────────────────────────┐\n");
                            sb.append("§f│ §7").append(i++).append(". §e").append(dp.name).append("\n");
                            sb.append("§f│   §7Координаты: §fX=").append(dp.pos.getX())
                                .append(" Y=").append(dp.pos.getY())
                                .append(" Z=").append(dp.pos.getZ()).append("\n");
                            sb.append("§f│   §7Награда: §a").append(dp.reward).append("₽\n");
                            sb.append("§f└────────────────────────────────────┘\n");
                        }
                        
                        sb.append("\n§7Для удаления: §e/removedeliverypoint <название>");
                        ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    }
                    return 1;
                }));

        // ---- Показать настройки конфига ----
        dispatcher.register(Commands.literal("loaderconfig")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    StringBuilder info = new StringBuilder();
                    info.append("§6§l╔═══════════════════════════════════════╗\n");
                    info.append("§6§l║        НАСТРОЙКИ ГРУЗЧИКА            ║\n");
                    info.append("§6§l╚═══════════════════════════════════════╝\n");
                    info.append("§f┌────────────────────────────────────┐\n");
                    info.append("§f│ §7Коробок для повышения: §e").append(ServerConfig.COMMON.loader.levelUpRequirements.get()).append("\n");
                    info.append("§f│ §7Зарплаты по уровням: §a").append(ServerConfig.COMMON.loader.levelRewards.get()).append("₽\n");
                    info.append("§f│ §7Макс. уровень: §e").append(ServerConfig.COMMON.loader.maxLevel.get()).append("\n");
                    info.append("§f├────────────────────────────────────┤\n");
                    info.append("§f│ §6§lНастройки перевозчика:            §f│\n");
                    info.append("§f│ §7Загрузка: §e").append(ServerConfig.COMMON.transport.loadTimeSeconds.get()).append(" сек\n");
                    info.append("§f│ §7Разгрузка: §e").append(ServerConfig.COMMON.transport.unloadTimeSeconds.get()).append(" сек\n");
                    info.append("§f└────────────────────────────────────┘\n");
                    ctx.getSource().sendSuccess(() -> Component.literal(info.toString()), false);
                    return 1;
                }));

        // ---- Выдать уровень игроку (админ) ----
        dispatcher.register(Commands.literal("loaderlevel")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 10))
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    int level = IntegerArgumentType.getInteger(ctx, "level");
                                    LoaderProgressManager lpm = LoaderProgressManager.get(target.level());
                                    int maxLevel = ServerConfig.COMMON.loader.maxLevel.get();
                                    if (level > maxLevel) {
                                        ctx.getSource().sendFailure(Component.literal("§c✖ Максимальный уровень: " + maxLevel));
                                        return 0;
                                    }
                                    lpm.setLevel(target.getUUID(), level);
                                    ctx.getSource().sendSuccess(() ->
                                            Component.literal("§a✓ Игроку " + target.getName().getString() + " установлен уровень: " + level), true);
                                    target.sendSystemMessage(Component.literal("§aАдминистратор установил ваш уровень грузчика: " + level));
                                    return 1;
                                }))));

        // ---- СНЯТЬ КД (админ) ----
        dispatcher.register(Commands.literal("loadercd")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            TransportManager tm = TransportManager.get(target.level());
                            tm.removeCooldown(target.getUUID());
                            ctx.getSource().sendSuccess(() -> 
                                Component.literal("§a✓ КД снят с игрока " + target.getName().getString()), true);
                            target.sendSystemMessage(Component.literal("§aАдминистратор снял с вас КД на заказы!"));
                            return 1;
                        })));

        // ============================================================
        // ИГРОВЫЕ КОМАНДЫ
        // ============================================================
        
        // ---- Информация о себе ----
        dispatcher.register(Commands.literal("loaderinfo")
                .then(Commands.argument("player", EntityArgument.player())
                        .requires(s -> s.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                            LoaderProgressManager lpm = LoaderProgressManager.get(target.level());
                            int level = lpm.getLevel(target.getUUID());
                            int boxes = lpm.getBoxesInLevel(target.getUUID());
                            int maxLevel = ServerConfig.COMMON.loader.maxLevel.get();
                            List<? extends Integer> req = ServerConfig.COMMON.loader.levelUpRequirements.get();
                            
                            StringBuilder info = new StringBuilder();
                            info.append("§6§l╔═══════════════════════════════════════╗\n");
                            info.append("§6§l║        ИНФОРМАЦИЯ О ГРУЗЧИКЕ          ║\n");
                            info.append("§6§l╚═══════════════════════════════════════╝\n");
                            info.append("§f┌────────────────────────────────────┐\n");
                            info.append("§f│ §7Игрок: §e").append(target.getName().getString()).append("\n");
                            info.append("§f│ §7Уровень: §e").append(level);
                            if (level >= maxLevel) info.append(" §a(МАКСИМУМ)");
                            info.append("\n");
                            info.append("§f│ §7Коробок на уровне: §e").append(boxes);
                            if (level < maxLevel && level - 1 < req.size()) {
                                int needed = req.get(level - 1);
                                info.append(" §7/ ").append(needed);
                            }
                            info.append("\n");
                            info.append("§f└────────────────────────────────────┘\n");
                            
                            ctx.getSource().sendSuccess(() -> Component.literal(info.toString()), false);
                            return 1;
                        }))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    LoaderProgressManager lpm = LoaderProgressManager.get(player.level());
                    int level = lpm.getLevel(player.getUUID());
                    int boxes = lpm.getBoxesInLevel(player.getUUID());
                    int maxLevel = ServerConfig.COMMON.loader.maxLevel.get();
                    List<? extends Integer> req = ServerConfig.COMMON.loader.levelUpRequirements.get();
                    List<? extends Integer> rewards = ServerConfig.COMMON.loader.levelRewards.get();
                    int rewardIndex = Math.min(level - 1, rewards.size() - 1);
                    int salary = rewards.get(rewardIndex);
                    
                    StringBuilder info = new StringBuilder();
                    info.append("§6§l╔═══════════════════════════════════════╗\n");
                    info.append("§6§l║        ВАШ ПРОГРЕСС                  ║\n");
                    info.append("§6§l╚═══════════════════════════════════════╝\n");
                    info.append("§f┌────────────────────────────────────┐\n");
                    info.append("§f│ §7Уровень: §e").append(level);
                    if (level >= maxLevel) info.append(" §a(МАКСИМУМ)");
                    info.append("\n");
                    info.append("§f│ §7Зарплата за коробку: §a").append(salary).append("₽\n");
                    info.append("§f│ §7Прогресс: §e");
                    if (level >= maxLevel) {
                        info.append("МАКСИМУМ");
                    } else if (level - 1 < req.size()) {
                        int needed = req.get(level - 1);
                        info.append(boxes).append("/").append(needed);
                    } else {
                        info.append("§cОшибка");
                    }
                    info.append("\n");
                    info.append("§f└────────────────────────────────────┘\n");
                    
                    if (level >= 3) {
                        info.append("§a✓ Вам доступна работа перевозчика!\n");
                        info.append(" §e/loadertake §7- взять случайный заказ\n");
                        info.append(" §e/loadercancel §7- отменить заказ\n");
                    }
                    
                    player.sendSystemMessage(Component.literal(info.toString()));
                    return 1;
                }));

        // ---- Взять случайный заказ ----
        dispatcher.register(Commands.literal("loadertake")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    LoaderProgressManager lpm = LoaderProgressManager.get(player.level());
                    int level = lpm.getLevel(player.getUUID());
                    if (level < 3) {
                        player.sendSystemMessage(Component.literal("§c✖ Для работы перевозчиком нужен 3-й уровень грузчика!"));
                        return 0;
                    }
                    TransportManager tm = TransportManager.get(player.level());
                    if (tm.getActiveOrder(player.getUUID()) != null) {
                        player.sendSystemMessage(Component.literal("§c✖ У вас уже есть активный заказ!"));
                        return 0;
                    }
                    if (tm.getLoadZone() == null) {
                        player.sendSystemMessage(Component.literal("§c✖ Зона загрузки не установлена администратором!"));
                        return 0;
                    }

                    DeliveryPoint randomPoint = tm.getRandomDeliveryPoint();
                    if (randomPoint == null) {
                        player.sendSystemMessage(Component.literal("§c✖ Нет доступных точек доставки!"));
                        return 0;
                    }
                    // ---- ПРОВЕРКА КД ПЕРЕД ВЗЯТИЕМ ЗАКАЗА ----
                    if (tm.hasCooldown(player.getUUID())) {
                        long remaining = tm.getCooldownRemaining(player.getUUID());
                        long minutes = remaining / 60;
                        long seconds = remaining % 60;
                        player.sendSystemMessage(Component.literal("§c✖ У вас КД " + minutes + " мин " + seconds + " сек!"));
                        return 0;
                    }

                    if (tm.startOrder(player.getUUID(), randomPoint.name)) {
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("§6§l╔═══════════════════════════╗"));
                        player.sendSystemMessage(Component.literal("§6§l║        ЗАКАЗ ПРИНЯТ!      ║"));
                        player.sendSystemMessage(Component.literal("§6§l╚═══════════════════════════╝"));
                        player.sendSystemMessage(Component.literal(" §fТочка: §e" + randomPoint.name));
                        player.sendSystemMessage(Component.literal(" §fНаграда: §a" + randomPoint.reward + "₽"));
                        player.sendSystemMessage(Component.literal(" §7У вас есть §e60 секунд §7чтобы подойти к зоне загрузки!"));
                        player.sendSystemMessage(Component.literal(""));
                    } else {
                        player.sendSystemMessage(Component.literal("§c✖ Не удалось создать заказ."));
                    }
                    return 1;
                }));

        // ---- Отменить заказ ----
        dispatcher.register(Commands.literal("loadercancel")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    TransportManager tm = TransportManager.get(player.level());
                    if (tm.getActiveOrder(player.getUUID()) == null) {
                        player.sendSystemMessage(Component.literal("§c✖ У вас нет активного заказа."));
                        return 0;
                    }
                    tm.cancelOrder(player.getUUID());
                    player.sendSystemMessage(Component.literal("§a✓ Заказ отменён."));
                    return 1;
                }));
    }
}