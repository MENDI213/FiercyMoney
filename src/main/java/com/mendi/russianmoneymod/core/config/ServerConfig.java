package com.mendi.russianmoneymod.core.config;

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
        public final Loader loader;
        public final Transport transport;
        public final Taxi taxi;
        public final Farm farm;
        public final Handcuffs handcuffs;
        public final Bandit bandit;
        public final Bank bank;
        public final BankCards bankCards;
        public final Tax tax;
        public final Crypto crypto;
        public final Offshore offshore;
        public final Phone phone;
        public final Market market;
        public final Garage garage;

        public Common(ModConfigSpec.Builder builder) {
            police = new Police(builder, "police");
            jail = new Jail(builder, "jail");
            salaries = new Salaries(builder, "salaries");
            casino = new Casino(builder, "casino");
            lottery = new Lottery(builder, "lottery");
            faction = new Faction(builder, "faction");
            jobs = new Jobs(builder, "jobs");
            miner = new Miner(builder, "miner");
            loader = new Loader(builder, "loader");
            transport = new Transport(builder, "transport");
            taxi = new Taxi(builder, "taxi");
            farm = new Farm(builder, "farm");
            handcuffs = new Handcuffs(builder, "handcuffs");
            bandit = new Bandit(builder, "bandit");
            bank = new Bank(builder, "bank");
            bankCards = new BankCards(builder, "bank_cards");
            tax = new Tax(builder, "tax");
            garage = new Garage(builder, "garage");
            this.crypto = new Crypto(builder, "crypto");
            this.offshore = new Offshore(builder, "offshore");
            this.phone = new Phone(builder, "phone");
            this.market = new Market(builder, "market");
        }
    }

    // ===== ПОЛИЦИЯ =====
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

    // ===== ТЮРЬМА =====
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

    // ===== ЗАРПЛАТЫ =====
    public static class Salaries {
        public final ModConfigSpec.IntValue salaryIntervalMinutes;
        public final ModConfigSpec.BooleanValue payDayNormalMode;

        public Salaries(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            salaryIntervalMinutes = builder.defineInRange("salary_interval_minutes", 60, 1, 10080);
            payDayNormalMode = builder.define("payday_normal_mode", true);
            builder.pop();
        }
    }

    // ===== КАЗИНО =====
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

    // ===== ЛОТЕРЕЯ =====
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

    // ===== ФРАКЦИИ =====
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

    // ===== РАБОТЫ =====
    public static class Jobs {
        public final ModConfigSpec.IntValue maxLevel;
        public final Courier courier;
        public final LoaderJob loaderJob;

        public Jobs(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            maxLevel = builder.defineInRange("max_level", 10, 1, 100);
            courier = new Courier(builder, "courier");
            loaderJob = new LoaderJob(builder, "loader");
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

        public static class LoaderJob {
            public final ModConfigSpec.IntValue rewardPerBox;
            public final ModConfigSpec.IntValue slownessLevel;

            public LoaderJob(ModConfigSpec.Builder builder, String section) {
                builder.push(section);
                rewardPerBox = builder.defineInRange("reward_per_box", 250, 10, 10000);
                slownessLevel = builder.defineInRange("slowness_level", 3, 1, 4);
                builder.pop();
            }
        }
    }

    // ===== ШАХТЁР =====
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

    // ===== ГРУЗЧИК =====
    public static class Loader {
        public final ModConfigSpec.ConfigValue<List<? extends Integer>> levelUpRequirements;
        public final ModConfigSpec.ConfigValue<List<? extends Integer>> levelRewards;
        public final ModConfigSpec.IntValue maxLevel;
        public final ModConfigSpec.IntValue slownessLevel;

        public Loader(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            levelUpRequirements = builder
                    .comment("Количество коробок для перехода на следующий уровень")
                    .defineList("level_up_requirements", List.of(150, 300), o -> o instanceof Integer);
            levelRewards = builder
                    .comment("Зарплата за одну коробку для каждого уровня")
                    .defineList("level_rewards", List.of(250, 300, 400), o -> o instanceof Integer);
            maxLevel = builder
                    .comment("Максимальный уровень грузчика")
                    .defineInRange("max_level", 3, 1, 10);
            slownessLevel = builder
                    .comment("Уровень замедления при переноске груза (1-4)")
                    .defineInRange("slowness_level", 3, 1, 4);
            builder.pop();
        }
    }

    // ===== ПЕРЕВОЗЧИК =====
    public static class Transport {
        public final ModConfigSpec.IntValue loadTimeSeconds;
        public final ModConfigSpec.IntValue unloadTimeSeconds;
        public final ModConfigSpec.IntValue baseReward;
        public final ModConfigSpec.BooleanValue requireVehicle;
        public final ModConfigSpec.IntValue vehicleEscapeTimeSeconds;

        public Transport(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            loadTimeSeconds = builder.defineInRange("load_time_seconds", 60, 5, 600);
            unloadTimeSeconds = builder.defineInRange("unload_time_seconds", 60, 5, 600);
            baseReward = builder.defineInRange("base_reward", 1000, 100, 10000);
            requireVehicle = builder.define("require_vehicle", true);
            vehicleEscapeTimeSeconds = builder.defineInRange("vehicle_escape_time", 120, 10, 600);
            builder.pop();
        }
    }

    // ===== ТАКСИ =====
    public static class Taxi {
        public final ModConfigSpec.IntValue rewardPerPoint;

        public Taxi(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            rewardPerPoint = builder.defineInRange("reward_per_point", 100, 10, 10000);
            builder.pop();
        }
    }

    // ===== ФЕРМА =====
    public static class Farm {
        public final ModConfigSpec.IntValue rewardPerCrop;
        public final ModConfigSpec.IntValue harvestTime;

        public Farm(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            rewardPerCrop = builder.defineInRange("reward_per_crop", 10, 1, 1000);
            harvestTime = builder.defineInRange("harvest_time", 15, 5, 60);
            builder.pop();
        }
    }

    // ===== НАРУЧНИКИ =====
    public static class Handcuffs {
        public final ModConfigSpec.IntValue pickpocketTimeSeconds;
        public final ModConfigSpec.IntValue pickpocketChancePercent;
        public final ModConfigSpec.BooleanValue removeLockpickOnPickpocket;
        public final ModConfigSpec.DoubleValue followTeleportDistance;
        public final ModConfigSpec.DoubleValue followPullDistance;

        public Handcuffs(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            pickpocketTimeSeconds = builder
                    .comment("Время взлома наручников отмычкой (в секундах)")
                    .defineInRange("pickpocket_time_seconds", 15, 1, 120);
            pickpocketChancePercent = builder
                    .comment("Шанс успешного взлома (в процентах)")
                    .defineInRange("pickpocket_chance_percent", 75, 1, 100);
            removeLockpickOnPickpocket = builder
                    .comment("Удалять отмычку после попытки взлома (успешной или нет)")
                    .define("remove_lockpick_on_pickpocket", true);
            followTeleportDistance = builder
                    .comment("Дистанция, при которой игрока в наручниках телепортирует к офицеру")
                    .defineInRange("follow_teleport_distance", 8.0, 2.0, 20.0);
            followPullDistance = builder
                    .comment("Дистанция, при которой игрока в наручниках подтягивает к офицеру")
                    .defineInRange("follow_pull_distance", 2.0, 0.5, 5.0);
            builder.pop();
        }
    }

    // ===== БАНДИТЫ =====
    public static class Bandit {
        public final ModConfigSpec.IntValue untieTimeSeconds;
        public final ModConfigSpec.IntValue untieChancePercent;
        public final ModConfigSpec.IntValue scissorsUntieTimeSeconds;
        public final ModConfigSpec.IntValue clicksPerSecond; // НОВОЕ

        public Bandit(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            untieTimeSeconds = builder
                .comment("Время освобождения от верёвки (секунды)")
                .defineInRange("untie_time_seconds", 15, 1, 120);
            untieChancePercent = builder
                .comment("Шанс освобождения от верёвки (в процентах)")
                .defineInRange("untie_chance_percent", 5, 1, 100);
            scissorsUntieTimeSeconds = builder
                .comment("Время освобождения ножницами (секунды)")
                .defineInRange("scissors_untie_time_seconds", 5, 1, 30);
            clicksPerSecond = builder
                .comment("Количество кликов в секунду для освобождения (рекомендуется 10)")
                .defineInRange("clicks_per_second", 10, 5, 20);
            builder.pop();
        }
    }

    // ===== БАНК (PayDay и офшор) =====
    public static class Bank {
        public final ModConfigSpec.DoubleValue offshoreCommission;
        public final ModConfigSpec.IntValue paydayAmount;

        public Bank(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            offshoreCommission = builder
                    .comment("Комиссия за перевод на/с офшорного счёта (в процентах)")
                    .defineInRange("offshore_commission_percent", 10.0, 0.0, 50.0);
            paydayAmount = builder
                    .comment("Сумма PayDay для всех игроков")
                    .defineInRange("payday_amount", 500, 0, 10000);
            builder.pop();
        }
    }

    // ===== БАНКОВСКИЕ КАРТЫ =====
    public static class BankCards {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.ConfigValue<List<? extends String>> cards;

        public BankCards(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            enabled = builder
                    .comment("Включить систему банковских карт")
                    .define("enabled", true);
            cards = builder
                    .comment("Список карт. Формат: имя:цвет:комиссия_офшор")
                    .defineList("cards", List.of(
                            "Standart:§7:10",
                            "Gold:§6:7",
                            "Platinum:§b:5"
                    ), o -> o instanceof String);
            builder.pop();
        }
    }

    // ===== НАЛОГОВАЯ СИСТЕМА =====
    public static class Tax {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.IntValue taxIntervalHours;
        public final ModConfigSpec.IntValue warnMinutes;
        public final ModConfigSpec.IntValue blockMinutes;

        public Tax(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            enabled = builder
                    .comment("Включить налоговую систему")
                    .define("enabled", true);
            taxIntervalHours = builder
                    .comment("Интервал между налоговыми периодами (в часах)")
                    .defineInRange("tax_interval_hours", 3, 1, 24);
            warnMinutes = builder
                    .comment("Через сколько минут после истечения срока отправлять предупреждение")
                    .defineInRange("warn_minutes", 20, 1, 60);
            blockMinutes = builder
                    .comment("Через сколько минут после истечения срока блокировать счёт")
                    .defineInRange("block_minutes", 30, 1, 120);
            builder.pop();
        }
    }
    public static class Crypto {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.IntValue maxDailyChangePercent;
        public final ModConfigSpec.DoubleValue maxPriceMultiplier;
        public final ModConfigSpec.DoubleValue minPriceMultiplier;
        public Crypto(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            enabled = builder.define("enabled", true);
            maxDailyChangePercent = builder.defineInRange("max_daily_change_percent", 20, 1, 200);
            maxPriceMultiplier = builder.defineInRange("max_price_multiplier", 20.0, 1.0, 100.0);
            minPriceMultiplier = builder.defineInRange("min_price_multiplier", 0.05, 0.01, 0.9);
            builder.pop();
        }
    }

    public static class Offshore {
        public final ModConfigSpec.BooleanValue enabled;
        public Offshore(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            enabled = builder.define("enabled", true);
            builder.pop();
        }
    }

    public static class Phone {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.IntValue standartCardPrice;
        public final ModConfigSpec.IntValue goldCardPrice;
        public final ModConfigSpec.IntValue platinumCardPrice;
        public Phone(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            enabled = builder.define("enabled", true);
            standartCardPrice = builder.defineInRange("standart_card_price", 0, 0, 1000000);
            goldCardPrice = builder.defineInRange("gold_card_price", 5000, 0, 1000000);
            platinumCardPrice = builder.defineInRange("platinum_card_price", 15000, 0, 1000000);
            builder.pop();
        }
    }

    public static class Market {
        public final ModConfigSpec.BooleanValue enabled;
        public Market(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            enabled = builder.define("enabled", true);
            builder.pop();
        }
    }
    public static class Garage {
        public final ModConfigSpec.IntValue maxVehiclesPerPlayer;
        public final ModConfigSpec.IntValue parkCooldownSeconds;
        public final ModConfigSpec.IntValue unparkCooldownSeconds;
        public final ModConfigSpec.IntValue teleportCooldownSeconds;
        public final ModConfigSpec.IntValue teleportCost;
        public final ModConfigSpec.BooleanValue allowTrading;
        public final ModConfigSpec.IntValue maxSalePrice;
        public final ModConfigSpec.BooleanValue allowCapturingUnownedVehicles;
        public final ModConfigSpec.BooleanValue autoRecoverOnDestroy;

        public Garage(ModConfigSpec.Builder builder, String section) {
            builder.push(section);
            maxVehiclesPerPlayer = builder
                .comment("Максимум машин у одного игрока")
                .defineInRange("max_vehicles_per_player", 3, 1, 1000);
            parkCooldownSeconds = builder
                .comment("КД на парковку (сек)")
                .defineInRange("park_cooldown_seconds", 5, 0, 300);
            unparkCooldownSeconds = builder
                .comment("КД на выезд (сек)")
                .defineInRange("unpark_cooldown_seconds", 5, 0, 300);
            teleportCooldownSeconds = builder
                .comment("КД на телепорт машины (сек)")
                .defineInRange("teleport_cooldown_seconds", 30, 0, 3600);
            teleportCost = builder
                .comment("Стоимость телепорта (0 = бесплатно)")
                .defineInRange("teleport_cost", 500, 0, 100000);
            allowTrading = builder
                .comment("Разрешить продажу машин игрокам")
                .define("allow_trading", true);
            maxSalePrice = builder
                .comment("Макс. цена машины на продаже")
                .defineInRange("max_sale_price", 1000000, 1000, 100000000);
            allowCapturingUnownedVehicles = builder
                .comment("Разрешить игрокам забирать машины без владельца через /garage park")
                .define("allow_capturing_unowned", false);
            autoRecoverOnDestroy = builder
                .comment("Авто-парковать машину при разрушении (иначе - удаляется)")
                .define("auto_recover_on_destroy", true);
            builder.pop();
        }
    }
}