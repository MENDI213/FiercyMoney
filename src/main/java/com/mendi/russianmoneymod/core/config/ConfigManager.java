package com.mendi.russianmoneymod.core.config;

import com.mendi.russianmoneymod.RussianMoneyMod;

public class ConfigManager {
    private static boolean isLoaded = false;

    public static int BONUS_PER_ARREST;
    public static int BASE_SALARY;
    public static int JAIL_TIME_1, JAIL_TIME_2, JAIL_TIME_3, JAIL_TIME_4, JAIL_TIME_5, JAIL_TIME_6;

    public static void loadConfigs() {
        try {
            if (!isConfigAvailable()) {
                RussianMoneyMod.LOGGER.warn("Конфиги еще не доступны, пропускаем загрузку");
                return;
            }

            BONUS_PER_ARREST = ServerConfig.COMMON.police.bonusPerArrest.get();
            BASE_SALARY = ServerConfig.COMMON.police.baseSalary.get();
            JAIL_TIME_1 = ServerConfig.COMMON.police.jailTime1Star.get();
            JAIL_TIME_2 = ServerConfig.COMMON.police.jailTime2Star.get();
            JAIL_TIME_3 = ServerConfig.COMMON.police.jailTime3Star.get();
            JAIL_TIME_4 = ServerConfig.COMMON.police.jailTime4Star.get();
            JAIL_TIME_5 = ServerConfig.COMMON.police.jailTime5Star.get();
            JAIL_TIME_6 = ServerConfig.COMMON.police.jailTime6Star.get();

            isLoaded = true;
            RussianMoneyMod.LOGGER.info("Конфиги загружены: Премия={}, База={}", BONUS_PER_ARREST, BASE_SALARY);

        } catch (IllegalStateException e) {
            RussianMoneyMod.LOGGER.warn("Конфиги еще не готовы к загрузке: {}", e.getMessage());
            isLoaded = false;
        } catch (Exception e) {
            RussianMoneyMod.LOGGER.error("Ошибка при загрузке конфигов: ", e);
            isLoaded = false;
        }
    }

    private static boolean isConfigAvailable() {
        try {
            ServerConfig.COMMON.police.bonusPerArrest.get();
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    public static void ensureLoaded() {
        if (!isLoaded) {
            loadConfigs();
        }
    }

    public static void reloadAll() {
        RussianMoneyMod.LOGGER.info("Перезагрузка всех конфигов...");
        loadConfigs();
        RussianMoneyMod.LOGGER.info("Конфиги перезагружены.");
    }

    public static int getBonusPerArrest() { ensureLoaded(); return BONUS_PER_ARREST; }
    public static int getBaseSalary() { ensureLoaded(); return BASE_SALARY; }
    public static int getJailTimeForStars(int stars) {
        ensureLoaded();
        switch (stars) {
            case 1: return JAIL_TIME_1;
            case 2: return JAIL_TIME_2;
            case 3: return JAIL_TIME_3;
            case 4: return JAIL_TIME_4;
            case 5: return JAIL_TIME_5;
            case 6: return JAIL_TIME_6;
            default: return 20;
        }
    }
    public static boolean isLoaded() { return isLoaded; }
}