package com.mendi.russianmoneymod.economy;

import com.mendi.russianmoneymod.bank.BankSystem;
import com.mendi.russianmoneymod.item.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class EconomyUtils {

    // Получить номинал предмета в рублях
    public static int getValue(ItemStack stack) {
        if (stack.is(ModItems.RUBLE_5000.get())) return 5000;
        if (stack.is(ModItems.RUBLE_1000.get())) return 1000;
        if (stack.is(ModItems.RUBLE_500.get())) return 500;
        if (stack.is(ModItems.RUBLE_200.get())) return 200;
        if (stack.is(ModItems.RUBLE_100.get())) return 100;
        if (stack.is(ModItems.RUBLE_50.get())) return 50;
        return 0;
    }

    // ПОПОЛНЕНИЕ СЧЁТА - списывает наличные из инвентаря и зачисляет на счёт
    public static boolean withdrawCash(ServerPlayer player, int amountRub) {
        var bank = BankSystem.get(player.level());
        var account = bank.getOrCreateAccount(player.getUUID());
        
        // Сначала проверяем, хватает ли денег в инвентаре
        int totalCash = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            totalCash += getValue(stack) * stack.getCount();
        }
        
        if (totalCash < amountRub) {
            int missing = amountRub - totalCash;
            player.sendSystemMessage(Component.literal("§c✗ Не хватает " + missing + "₽"));
            return false;
        }
        
        // Списываем деньги из инвентаря (от крупных к мелким)
        int remaining = amountRub;
        int[] values = {5000, 1000, 500, 200, 100, 50};
        
        for (int value : values) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.isEmpty()) continue;
                
                if (getValue(stack) == value && remaining >= value) {
                    int need = remaining / value;
                    int take = Math.min(need, stack.getCount());
                    
                    if (take > 0) {
                        stack.shrink(take);
                        remaining -= take * value;
                    }
                    
                    if (remaining <= 0) break;
                }
            }
            if (remaining <= 0) break;
        }
        
        if (remaining <= 0) {
            account.deposit(amountRub);
            bank.setDirty();
            player.sendSystemMessage(Component.literal("§a✓ Внесено " + amountRub + "₽ на счёт"));
            return true;
        } else {
            player.sendSystemMessage(Component.literal("§c✗ Ошибка при списании (осталось: " + remaining + "₽)"));
            return false;
        }
    }

    // СНЯТИЕ СО СЧЁТА - списывает со счёта и выдаёт купюрами в инвентарь
    public static boolean withdrawFromBank(ServerPlayer player, int amountRub) {
        var bank = BankSystem.get(player.level());
        var account = bank.getAccount(player.getUUID());
        
        if (account == null) {
            player.sendSystemMessage(Component.literal("§cНет счёта"));
            return false;
        }
        
        if (account.getBalance() < amountRub) {
            player.sendSystemMessage(Component.literal("§cНедостаточно средств на счету"));
            return false;
        }
        
        // Списываем со счёта
        if (!account.withdraw(amountRub)) {
            player.sendSystemMessage(Component.literal("§cОшибка при списании со счёта"));
            return false;
        }
        bank.setDirty();
        
        // Выдаём купюры
        int remaining = amountRub;
        int[] values = {5000, 1000, 500, 200, 100, 50};
        
        for (int value : values) {
            while (remaining >= value) {
                ItemStack moneyStack = getMoneyStackForValue(value);
                if (!moneyStack.isEmpty()) {
                    if (!player.getInventory().add(moneyStack)) {
                        player.drop(moneyStack, false);
                    }
                    remaining -= value;
                } else {
                    break;
                }
            }
        }
        
        player.sendSystemMessage(Component.literal("§a✓ Снято " + amountRub + "₽"));
        return true;
    }
    
    // Вспомогательный метод для получения ItemStack по номиналу
    private static ItemStack getMoneyStackForValue(int value) {
        switch (value) {
            case 5000: return new ItemStack(ModItems.RUBLE_5000.get());
            case 1000: return new ItemStack(ModItems.RUBLE_1000.get());
            case 500: return new ItemStack(ModItems.RUBLE_500.get());
            case 200: return new ItemStack(ModItems.RUBLE_200.get());
            case 100: return new ItemStack(ModItems.RUBLE_100.get());
            case 50: return new ItemStack(ModItems.RUBLE_50.get());
            default: return ItemStack.EMPTY;
        }
    }

    // ПРОСТО СПИСАТЬ НАЛИЧНЫЕ (для участков)
    public static boolean takeCash(ServerPlayer player, int amountRub) {
        // Проверяем, хватает ли денег
        int totalCash = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            totalCash += getValue(stack) * stack.getCount();
        }
        
        if (totalCash < amountRub) {
            int missingRub = amountRub - totalCash;
            player.sendSystemMessage(Component.literal("§c✗ Не хватает " + missingRub + "₽"));
            return false;
        }
        
        // Списываем деньги
        int remaining = amountRub;
        int[] values = {5000, 1000, 500, 200, 100, 50};
        
        for (int value : values) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.isEmpty()) continue;
                
                if (getValue(stack) == value && remaining >= value) {
                    int need = remaining / value;
                    int take = (int) Math.min(need, stack.getCount());
                    
                    if (take > 0) {
                        stack.shrink(take);
                        remaining -= take * value;
                    }
                    
                    if (remaining <= 0) break;
                }
            }
            if (remaining <= 0) break;
        }
        
        if (remaining <= 0) {
            player.sendSystemMessage(Component.literal("§a✓ Списано " + amountRub + "₽"));
            return true;
        } else {
            player.sendSystemMessage(Component.literal("§c✗ Ошибка при списании"));
            return false;
        }
    }

    // Перевод между игроками (банковский)
    public static boolean transferBank(ServerPlayer from, ServerPlayer to, int amountRub) {
        return BankSystem.get(from.level()).transferMoney(from.getUUID(), to.getUUID(), amountRub, from);
    }

    // Зачисление на счёт (без списания наличных)
    public static boolean depositToBank(ServerPlayer player, int amountRub) {
        var bank = BankSystem.get(player.level());
        var account = bank.getOrCreateAccount(player.getUUID());
        
        account.deposit(amountRub);
        bank.setDirty();
        
        player.sendSystemMessage(Component.literal("§a✓ На счёт зачислено " + amountRub + "₽"));
        return true;
    }
    
    // Выдать деньги игроку (без списания со счёта)
    public static void giveMoneyItems(ServerPlayer player, int amountRub) {
        int remaining = amountRub;
        int[] values = {5000, 1000, 500, 200, 100, 50};
        
        for (int value : values) {
            while (remaining >= value) {
                ItemStack moneyStack = getMoneyStackForValue(value);
                if (!moneyStack.isEmpty()) {
                    if (!player.getInventory().add(moneyStack)) {
                        player.drop(moneyStack, false);
                    }
                    remaining -= value;
                } else {
                    break;
                }
            }
        }
    }
}