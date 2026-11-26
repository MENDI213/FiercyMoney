package com.mendi.russianmoneymod.core.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.List;

public class AdventCalendarConfig {
    public static final Common COMMON;
    public static final ModConfigSpec SPEC;
    private static boolean loaded = false;

    static {
        Pair<Common, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(Common::new);
        COMMON = pair.getLeft();
        SPEC = pair.getRight();
    }

    public static void markLoaded() {
        loaded = true;
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static class Common {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.IntValue requiredOnlineHours;
        public final ModConfigSpec.ConfigValue<List<? extends String>> rewards;

        public Common(ModConfigSpec.Builder builder) {
            builder.push("advent_calendar");
            enabled = builder
                    .comment("Включить адвент-календарь")
                    .define("enabled", true);
            requiredOnlineHours = builder
                    .comment("Сколько часов нужно отыграть для открытия одного билета")
                    .defineInRange("required_online_hours", 4, 1, 24);
            List<String> defaultRewards = new ArrayList<>();
            for (int i = 1; i <= 30; i++) {
                defaultRewards.add("minecraft:stick:" + i + ":День " + i);
            }
            rewards = builder
                    .comment("Список наград для 30 дней. Формат: \"item_id:count:custom_name:lore1|lore2\"")
                    .defineList("rewards", defaultRewards, o -> o instanceof String);
            builder.pop();
        }
    }
}