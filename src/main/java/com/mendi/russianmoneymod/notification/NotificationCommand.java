package com.mendi.russianmoneymod.notification;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class NotificationCommand {

    private static final List<String> NOTIFICATION_TYPES = Arrays.stream(NotificationType.values())
        .map(Enum::name)
        .map(String::toLowerCase)
        .collect(Collectors.toList());

    private static final SuggestionProvider<CommandSourceStack> TYPE_SUGGESTIONS = 
        (context, builder) -> SharedSuggestionProvider.suggest(NOTIFICATION_TYPES, builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        
        // ===== ОСНОВНАЯ КОМАНДА /notify =====
        dispatcher.register(Commands.literal("notify")
            .requires(s -> s.hasPermission(2))
            
            // 1. /notify <тип> <заголовок>
            .then(Commands.argument("type", StringArgumentType.word())
                .suggests(TYPE_SUGGESTIONS)
                .then(Commands.argument("title", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String typeName = StringArgumentType.getString(ctx, "type");
                        String title = StringArgumentType.getString(ctx, "title");
                        NotificationType type = parseType(typeName);
                        NotificationSystem.sendNotification(player, title, null, type);
                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✅ Уведомление отправлено: §f" + title + " §7(" + type.name() + ")"), true);
                        return 1;
                    })))
            
            // 2. /notify <тип> <заголовок> <подзаголовок>
            .then(Commands.argument("type", StringArgumentType.word())
                .suggests(TYPE_SUGGESTIONS)
                .then(Commands.argument("title", StringArgumentType.word())
                    .then(Commands.argument("subtitle", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String typeName = StringArgumentType.getString(ctx, "type");
                            String title = StringArgumentType.getString(ctx, "title");
                            String subtitle = StringArgumentType.getString(ctx, "subtitle");
                            NotificationType type = parseType(typeName);
                            NotificationSystem.sendNotification(player, title, subtitle, type);
                            ctx.getSource().sendSuccess(() -> 
                                Component.literal("§a✅ Уведомление отправлено: §f" + title + " §7(" + type.name() + ")"), true);
                            return 1;
                        }))))
            
            // 3. /notify <тип> <заголовок> <подзаголовок> <длительность>
            .then(Commands.argument("type", StringArgumentType.word())
                .suggests(TYPE_SUGGESTIONS)
                .then(Commands.argument("title", StringArgumentType.word())
                    .then(Commands.argument("subtitle", StringArgumentType.word())
                        .then(Commands.argument("duration", IntegerArgumentType.integer(1, 60))
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String typeName = StringArgumentType.getString(ctx, "type");
                                String title = StringArgumentType.getString(ctx, "title");
                                String subtitle = StringArgumentType.getString(ctx, "subtitle");
                                int seconds = IntegerArgumentType.getInteger(ctx, "duration");
                                NotificationType type = parseType(typeName);
                                int ticks = seconds * 20;
                                NotificationSystem.sendNotification(player, title, subtitle, type, ticks);
                                ctx.getSource().sendSuccess(() -> 
                                    Component.literal("§a✅ Уведомление отправлено: §f" + title + 
                                        " §7(" + type.name() + ", " + seconds + " сек)"), true);
                                return 1;
                            })))))
        );

        // ===== ДЛЯ ВСЕХ ИГРОКОВ /notifyall =====
        dispatcher.register(Commands.literal("notifyall")
            .requires(s -> s.hasPermission(2))
            
            // /notifyall <тип> <заголовок>
            .then(Commands.argument("type", StringArgumentType.word())
                .suggests(TYPE_SUGGESTIONS)
                .then(Commands.argument("title", StringArgumentType.greedyString())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String typeName = StringArgumentType.getString(ctx, "type");
                        String title = StringArgumentType.getString(ctx, "title");
                        NotificationType type = parseType(typeName);
                        broadcastNotification(player, title, null, type);
                        ctx.getSource().sendSuccess(() -> 
                            Component.literal("§a✅ Уведомление отправлено всем: §f" + title + " §7(" + type.name() + ")"), true);
                        return 1;
                    })))
            
            // /notifyall <тип> <заголовок> <подзаголовок>
            .then(Commands.argument("type", StringArgumentType.word())
                .suggests(TYPE_SUGGESTIONS)
                .then(Commands.argument("title", StringArgumentType.word())
                    .then(Commands.argument("subtitle", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String typeName = StringArgumentType.getString(ctx, "type");
                            String title = StringArgumentType.getString(ctx, "title");
                            String subtitle = StringArgumentType.getString(ctx, "subtitle");
                            NotificationType type = parseType(typeName);
                            broadcastNotification(player, title, subtitle, type);
                            ctx.getSource().sendSuccess(() -> 
                                Component.literal("§a✅ Уведомление отправлено всем: §f" + title + " §7(" + type.name() + ")"), true);
                            return 1;
                        }))))
            
            // /notifyall <тип> <заголовок> <подзаголовок> <длительность>
            .then(Commands.argument("type", StringArgumentType.word())
                .suggests(TYPE_SUGGESTIONS)
                .then(Commands.argument("title", StringArgumentType.word())
                    .then(Commands.argument("subtitle", StringArgumentType.word())
                        .then(Commands.argument("duration", IntegerArgumentType.integer(1, 60))
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String typeName = StringArgumentType.getString(ctx, "type");
                                String title = StringArgumentType.getString(ctx, "title");
                                String subtitle = StringArgumentType.getString(ctx, "subtitle");
                                int seconds = IntegerArgumentType.getInteger(ctx, "duration");
                                NotificationType type = parseType(typeName);
                                int ticks = seconds * 20;
                                broadcastNotification(player, title, subtitle, type, ticks);
                                ctx.getSource().sendSuccess(() -> 
                                    Component.literal("§a✅ Уведомление отправлено всем: §f" + title + 
                                        " §7(" + type.name() + ", " + seconds + " сек)"), true);
                                return 1;
                            })))))
        );

        // ===== ОЧИСТКА =====
        dispatcher.register(Commands.literal("notifyclear")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                NotificationSystem.clearAll();
                ctx.getSource().sendSuccess(() -> 
                    Component.literal("§a🧹 Все уведомления очищены"), true);
                return 1;
            }));

        // ===== СПИСОК ТИПОВ =====
        dispatcher.register(Commands.literal("notifytypes")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                StringBuilder sb = new StringBuilder();
                sb.append("§6§l=== ДОСТУПНЫЕ ТИПЫ УВЕДОМЛЕНИЙ ===\n");
                sb.append("§7Используйте TAB для автодополнения\n\n");
                sb.append("§7Пример: §f/notify success \"Тест\"\n");
                sb.append("§7Пример: §f/notify bank \"Банк\" \"Перевод выполнен\"\n");
                sb.append("§7Пример: §f/notify error \"Ошибка\" \"Что-то пошло не так\" 5\n\n");
                for (NotificationType type : NotificationType.values()) {
                    sb.append(type.getColor()).append("• ").append(type.getEmoji())
                        .append(" ").append(type.name().toLowerCase())
                        .append("§r\n");
                }
                ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                return 1;
            }));
    }

    private static void broadcastNotification(ServerPlayer player, String title, String subtitle, NotificationType type) {
        if (player.getServer() == null) return;
        for (ServerPlayer p : player.getServer().getPlayerList().getPlayers()) {
            NotificationSystem.sendNotification(p, title, subtitle, type);
        }
    }

    private static void broadcastNotification(ServerPlayer player, String title, String subtitle, NotificationType type, int ticks) {
        if (player.getServer() == null) return;
        for (ServerPlayer p : player.getServer().getPlayerList().getPlayers()) {
            NotificationSystem.sendNotification(p, title, subtitle, type, ticks);
        }
    }

    private static NotificationType parseType(String name) {
        try {
            return NotificationType.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return NotificationType.INFO;
        }
    }
}