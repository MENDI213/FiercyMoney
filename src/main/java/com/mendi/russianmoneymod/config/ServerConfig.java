package com.mendi.russianmoneymod.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Arrays;
import java.util.List;

public class ServerConfig {
    public static final Common COMMON;
    public static final ModConfigSpec SPEC;

    static {
        Pair<Common, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(Common::new);
        COMMON = pair.getLeft();
        SPEC = pair.getRight();
    }

    public static class Common {
        public final Police police;
        public final Jail jail;
        public final Salaries salaries;
        public final Casino casino;
        public final Lottery lottery;
        public final Faction faction;
        public final Jobs jobs;
        public final Miner miner;

        public Common(ModConfigSpec.Builder builder) {
            police = new Police(builder, "police");
            jail = new Jail(builder, "jail");
            salaries = new Salaries(builder, "salaries");
            casino = new Casino(builder, "casino");
            lottery = new Lottery(builder, "lottery");
            faction = new Faction(builder, "faction");
            jobs = new Jobs(builder, "jobs");
            miner = new Miner(builder, "miner");
        }
    }

    // ----- Police -----
    public static class Police {
        public final ModConfigSpec.ConfigValue<String> npcName;
        public final ModConfigSpec.BooleanValue npcInvulnerable;
        public final ModConfigSpec.IntValue minRankForArrest;
        public final ModConfigSpec.IntValue arrestCooldownSeconds;
        public final ModConfigSpec.IntValue baseSalary;
        public final ModConfigSpec.IntValue bonusPerArrest;
        public final ModConfigSpec.IntValue jailTime1Star, jailTime2Star, jailTime3Star,
                jailTime4Star, jailTime5Star, jailTime6Star;
        public final ModConfigSpec.ConfigValue<String> helmetItem, chestplateItem, leggingsItem, bootsItem;
        public final ModConfigSpec.ConfigValue<List<? extends String>> hotbarItems;

        public Police(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            npcName = builder.define("npc_name", "§9§lНачальник полиции");
            npcInvulnerable = builder.define("npc_invulnerable", true);
            minRankForArrest = builder.defineInRange("min_rank_for_arrest", 1, 1, 5);
            arrestCooldownSeconds = builder.defineInRange("arrest_cooldown", 30, 1, 300);
            baseSalary = builder.defineInRange("base_salary", 1000, 0, 100000);
            bonusPerArrest = builder.defineInRange("bonus_per_arrest", 500, 0, 10000);
            jailTime1Star = builder.defineInRange("jail_time_1_star", 20, 1, 1000);
            jailTime2Star = builder.defineInRange("jail_time_2_star", 40, 1, 1000);
            jailTime3Star = builder.defineInRange("jail_time_3_star", 60, 1, 1000);
            jailTime4Star = builder.defineInRange("jail_time_4_star", 90, 1, 1000);
            jailTime5Star = builder.defineInRange("jail_time_5_star", 120, 1, 1000);
            jailTime6Star = builder.defineInRange("jail_time_6_star", 150, 1, 1000);
            helmetItem = builder.define("helmet", "minecraft:iron_helmet");
            chestplateItem = builder.define("chestplate", "minecraft:iron_chestplate");
            leggingsItem = builder.define("leggings", "minecraft:iron_leggings");
            bootsItem = builder.define("boots", "minecraft:iron_boots");
            hotbarItems = builder.defineList("hotbar_items",
                    Arrays.asList("minecraft:wooden_sword:1", "russianmoneymod:handcuffs:1", "russianmoneymod:handcuff_key:1"),
                    obj -> obj instanceof String);
            builder.pop();
        }
    }

    // ----- Jail -----
    public static class Jail {
        public final ModConfigSpec.IntValue maxCells;
        public final ModConfigSpec.BooleanValue notifyOnJail;
        public final ModConfigSpec.BooleanValue notifyOnRelease;
        public final ModConfigSpec.IntValue defaultJailTime;

        public Jail(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            maxCells = builder.defineInRange("max_cells", 50, 1, 1000);
            notifyOnJail = builder.define("notify_on_jail", true);
            notifyOnRelease = builder.define("notify_on_release", true);
            defaultJailTime = builder.defineInRange("default_jail_time", 10, 1, 43200);
            builder.pop();
        }
    }

    // ----- Salaries -----
    public static class Salaries {
        public final ModConfigSpec.IntValue salaryIntervalMinutes;
        public final ModConfigSpec.BooleanValue payDayNormalMode; // true = раз в час

        public Salaries(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            salaryIntervalMinutes = builder.defineInRange("salary_interval_minutes", 60, 1, 10080);
            payDayNormalMode = builder.define("payday_normal_mode", true);
            builder.pop();
        }
    }

    // ----- Casino -----
    public static class Casino {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.IntValue minBet;
        public final ModConfigSpec.IntValue maxBet;

        public Casino(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            enabled = builder.define("enabled", true);
            minBet = builder.defineInRange("min_bet", 50, 1, 10000);
            maxBet = builder.defineInRange("max_bet", 1000000, 100, 10000000);
            builder.pop();
        }
    }

    // ----- Lottery -----
    public static class Lottery {
        public final CommonTicket common;
        public final RareTicket rare;
        public final EpicTicket epic;
        public final LegendaryTicket legendary;

        public Lottery(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            common = new CommonTicket(builder, "common_ticket");
            rare = new RareTicket(builder, "rare_ticket");
            epic = new EpicTicket(builder, "epic_ticket");
            legendary = new LegendaryTicket(builder, "legendary_ticket");
            builder.pop();
        }

        public static class CommonTicket {
            public final ModConfigSpec.IntValue price;
            public final ModConfigSpec.DoubleValue loseChance;
            public final ModConfigSpec.IntValue win1Amount; public final ModConfigSpec.DoubleValue win1Chance;
            public final ModConfigSpec.IntValue win2Amount; public final ModConfigSpec.DoubleValue win2Chance;
            public final ModConfigSpec.IntValue win3Amount; public final ModConfigSpec.DoubleValue win3Chance;

            public CommonTicket(ModConfigSpec.Builder builder, String section) {
                builder.push(section);
                price = builder.defineInRange("price", 50, 1, 10000);
                loseChance = builder.defineInRange("lose_chance", 0.7, 0.0, 1.0);
                win1Amount = builder.defineInRange("win1_amount", 25, 0, 100000);
                win1Chance = builder.defineInRange("win1_chance", 0.15, 0.0, 1.0);
                win2Amount = builder.defineInRange("win2_amount", 50, 0, 100000);
                win2Chance = builder.defineInRange("win2_chance", 0.1, 0.0, 1.0);
                win3Amount = builder.defineInRange("win3_amount", 100, 0, 100000);
                win3Chance = builder.defineInRange("win3_chance", 0.05, 0.0, 1.0);
                builder.pop();
            }
        }

        public static class RareTicket {
            public final ModConfigSpec.IntValue price;
            public final ModConfigSpec.DoubleValue loseChance;
            public final ModConfigSpec.IntValue win1Amount; public final ModConfigSpec.DoubleValue win1Chance;
            public final ModConfigSpec.IntValue win2Amount; public final ModConfigSpec.DoubleValue win2Chance;
            public final ModConfigSpec.IntValue win3Amount; public final ModConfigSpec.DoubleValue win3Chance;
            public final ModConfigSpec.IntValue win4Amount; public final ModConfigSpec.DoubleValue win4Chance;

            public RareTicket(ModConfigSpec.Builder builder, String section) {
                builder.push(section);
                price = builder.defineInRange("price", 200, 1, 10000);
                loseChance = builder.defineInRange("lose_chance", 0.65, 0.0, 1.0);
                win1Amount = builder.defineInRange("win1_amount", 100, 0, 100000);
                win1Chance = builder.defineInRange("win1_chance", 0.15, 0.0, 1.0);
                win2Amount = builder.defineInRange("win2_amount", 200, 0, 100000);
                win2Chance = builder.defineInRange("win2_chance", 0.1, 0.0, 1.0);
                win3Amount = builder.defineInRange("win3_amount", 500, 0, 100000);
                win3Chance = builder.defineInRange("win3_chance", 0.07, 0.0, 1.0);
                win4Amount = builder.defineInRange("win4_amount", 1000, 0, 100000);
                win4Chance = builder.defineInRange("win4_chance", 0.03, 0.0, 1.0);
                builder.pop();
            }
        }

        public static class EpicTicket {
            public final ModConfigSpec.IntValue price;
            public final ModConfigSpec.DoubleValue loseChance;
            public final ModConfigSpec.IntValue win1Amount; public final ModConfigSpec.DoubleValue win1Chance;
            public final ModConfigSpec.IntValue win2Amount; public final ModConfigSpec.DoubleValue win2Chance;
            public final ModConfigSpec.IntValue win3Amount; public final ModConfigSpec.DoubleValue win3Chance;
            public final ModConfigSpec.IntValue win4Amount; public final ModConfigSpec.DoubleValue win4Chance;
            public final ModConfigSpec.IntValue win5Amount; public final ModConfigSpec.DoubleValue win5Chance;

            public EpicTicket(ModConfigSpec.Builder builder, String section) {
                builder.push(section);
                price = builder.defineInRange("price", 1000, 1, 10000);
                loseChance = builder.defineInRange("lose_chance", 0.6, 0.0, 1.0);
                win1Amount = builder.defineInRange("win1_amount", 500, 0, 100000);
                win1Chance = builder.defineInRange("win1_chance", 0.15, 0.0, 1.0);
                win2Amount = builder.defineInRange("win2_amount", 1000, 0, 100000);
                win2Chance = builder.defineInRange("win2_chance", 0.1, 0.0, 1.0);
                win3Amount = builder.defineInRange("win3_amount", 2500, 0, 100000);
                win3Chance = builder.defineInRange("win3_chance", 0.08, 0.0, 1.0);
                win4Amount = builder.defineInRange("win4_amount", 5000, 0, 100000);
                win4Chance = builder.defineInRange("win4_chance", 0.05, 0.0, 1.0);
                win5Amount = builder.defineInRange("win5_amount", 10000, 0, 100000);
                win5Chance = builder.defineInRange("win5_chance", 0.02, 0.0, 1.0);
                builder.pop();
            }
        }

        public static class LegendaryTicket {
            public final ModConfigSpec.IntValue price;
            public final ModConfigSpec.DoubleValue loseChance;
            public final ModConfigSpec.IntValue win1Amount; public final ModConfigSpec.DoubleValue win1Chance;
            public final ModConfigSpec.IntValue win2Amount; public final ModConfigSpec.DoubleValue win2Chance;
            public final ModConfigSpec.IntValue win3Amount; public final ModConfigSpec.DoubleValue win3Chance;
            public final ModConfigSpec.IntValue win4Amount; public final ModConfigSpec.DoubleValue win4Chance;
            public final ModConfigSpec.IntValue win5Amount; public final ModConfigSpec.DoubleValue win5Chance;
            public final ModConfigSpec.IntValue win6Amount; public final ModConfigSpec.DoubleValue win6Chance;

            public LegendaryTicket(ModConfigSpec.Builder builder, String section) {
                builder.push(section);
                price = builder.defineInRange("price", 5000, 1, 10000);
                loseChance = builder.defineInRange("lose_chance", 0.5, 0.0, 1.0);
                win1Amount = builder.defineInRange("win1_amount", 1000, 0, 1000000);
                win1Chance = builder.defineInRange("win1_chance", 0.2, 0.0, 1.0);
                win2Amount = builder.defineInRange("win2_amount", 5000, 0, 1000000);
                win2Chance = builder.defineInRange("win2_chance", 0.12, 0.0, 1.0);
                win3Amount = builder.defineInRange("win3_amount", 10000, 0, 1000000);
                win3Chance = builder.defineInRange("win3_chance", 0.08, 0.0, 1.0);
                win4Amount = builder.defineInRange("win4_amount", 25000, 0, 1000000);
                win4Chance = builder.defineInRange("win4_chance", 0.05, 0.0, 1.0);
                win5Amount = builder.defineInRange("win5_amount", 50000, 0, 1000000);
                win5Chance = builder.defineInRange("win5_chance", 0.03, 0.0, 1.0);
                win6Amount = builder.defineInRange("win6_amount", 100000, 0, 1000000);
                win6Chance = builder.defineInRange("win6_chance", 0.02, 0.0, 1.0);
                builder.pop();
            }
        }
    }

    // ----- Faction -----
    public static class Faction {
        public final ModConfigSpec.IntValue maxFactionNameLength;
        public final ModConfigSpec.IntValue minFactionNameLength;
        public final ModConfigSpec.IntValue maxSalary;
        public final ModConfigSpec.IntValue minSalary;
        public final ModConfigSpec.IntValue salaryIntervalMinutes;
        public final ModConfigSpec.ConfigValue<List<? extends String>> blacklistedNames;

        public Faction(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            maxFactionNameLength = builder.defineInRange("max_faction_name_length", 20, 3, 50);
            minFactionNameLength = builder.defineInRange("min_faction_name_length", 3, 2, 10);
            maxSalary = builder.defineInRange("max_salary", 100000, 1000, 1000000);
            minSalary = builder.defineInRange("min_salary", 1000, 100, 10000);
            salaryIntervalMinutes = builder.defineInRange("salary_interval_minutes", 60, 1, 10080);
            blacklistedNames = builder.defineList("blacklisted_names",
                    Arrays.asList("admin", "moder", "op", "server", "owner", "fuck", "shit"),
                    obj -> obj instanceof String);
            builder.pop();
        }
    }

    // ----- Jobs -----
    public static class Jobs {
        public final ModConfigSpec.IntValue maxLevel;
        public final Courier courier;
        public final Loader loader;

        public Jobs(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            maxLevel = builder.defineInRange("max_level", 10, 1, 100);
            courier = new Courier(builder, "courier");
            loader = new Loader(builder, "loader");
            builder.pop();
        }

        public static class Courier {
            public final ModConfigSpec.BooleanValue enabled;
            public final ModConfigSpec.IntValue baseReward;

            public Courier(ModConfigSpec.Builder builder, String section) {
                builder.push(section);
                enabled = builder.define("enabled", true);
                baseReward = builder.defineInRange("base_reward", 200, 0, 10000);
                builder.pop();
            }
        }

        public static class Loader {
            public final ModConfigSpec.BooleanValue enabled;
            public final ModConfigSpec.IntValue rewardPerBox;
            public final ModConfigSpec.IntValue slownessLevel;

            public Loader(ModConfigSpec.Builder builder, String section) {
                builder.push(section);
                enabled = builder.define("enabled", true);
                rewardPerBox = builder.defineInRange("reward_per_box", 250, 10, 10000);
                slownessLevel = builder.defineInRange("slowness_level", 3, 1, 4);
                builder.pop();
            }
        }
    }
    public static class Miner {
        public final ModConfigSpec.IntValue ironRespawnSeconds;
        public final ModConfigSpec.IntValue goldRespawnSeconds;
        public final ModConfigSpec.IntValue diamondRespawnSeconds;
        public final ModConfigSpec.IntValue ironPrice;
        public final ModConfigSpec.IntValue goldPrice;
        public final ModConfigSpec.IntValue diamondPrice;

        public Miner(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            
            ironRespawnSeconds = builder.defineInRange("iron_respawn_seconds", 180, 10, 3600);
            goldRespawnSeconds = builder.defineInRange("gold_respawn_seconds", 360, 10, 3600);
            diamondRespawnSeconds = builder.defineInRange("diamond_respawn_seconds", 720, 10, 3600);
            
            ironPrice = builder.defineInRange("iron_price", 50, 1, 10000);
            goldPrice = builder.defineInRange("gold_price", 150, 1, 10000);
            diamondPrice = builder.defineInRange("diamond_price", 500, 1, 10000);
            
            builder.pop();
        }
    }
}