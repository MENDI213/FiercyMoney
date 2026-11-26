package com.mendi.russianmoneymod.core.util;

import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.items.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class EconomyUtils {

    public static int getValue(ItemStack stack) {
        if (stack.is(ModItems.RUBLE_5000.get())) return 5000;
        if (stack.is(ModItems.RUBLE_1000.get())) return 1000;
        if (stack.is(ModItems.RUBLE_500.get())) return 500;
        if (stack.is(ModItems.RUBLE_200.get())) return 200;
        if (stack.is(ModItems.RUBLE_100.get())) return 100;
        if (stack.is(ModItems.RUBLE_50.get())) return 50;
        return 0;
    }

    public static long calculateTransferCommission(int amount) {
        if (amount <= 100000) {
            return Math.round(amount * 0.01); // 1%
        } else if (amount <= 500000) {
            return Math.round(amount * 0.05); // 5%
        } else {
            return Math.round(amount * 0.10); // 10%
        }
    }

    public static boolean withdrawCash(ServerPlayer player, int amountRub) {
        var bank = BankSystem.get(player.level());
        var account = bank.getOrCreateAccount(player.getUUID());
        
        int totalCash = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            totalCash += getValue(stack) * stack.getCount();
        }
        
        if (totalCash < amountRub) {
            int missing = amountRub - totalCash;
            player.sendSystemMessage(Component.literal("§c✗ Не хватает " + missing + "₽ наличных"));
            return false;
        }
        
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

    /**
     * СНЯТИЕ НАЛИЧНЫХ СО СЧЁТА — с проверкой лимита карты!
     */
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
        
        // Используем withdrawCash — с проверкой лимита!
        if (!account.withdrawCash(player, amountRub)) {
            return false;
        }
        bank.setDirty();
        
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
        
        player.sendSystemMessage(Component.literal("§a✓ Снято " + amountRub + "₽ наличными"));
        return true;
    }

    /**
     * БЕЗНАЛИЧНЫЙ ПЛАТЕЖ — без проверки лимита (покупки, налоги, переводы)
     */
    public static boolean paymentFromBank(ServerPlayer player, int amountRub) {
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
        
        if (!account.withdrawPayment(player, amountRub)) {
            return false;
        }
        bank.setDirty();
        return true;
    }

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

    public static boolean takeCash(ServerPlayer player, int amountRub) {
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

    public static boolean transferBank(ServerPlayer from, ServerPlayer to, int amountRub) {
        long commission = calculateTransferCommission(amountRub);
        long amountWithCommission = amountRub + commission;
        
        if (amountWithCommission > Integer.MAX_VALUE) {
            from.sendSystemMessage(Component.literal("§c✗ Слишком большая сумма!"));
            return false;
        }
        
        var bank = BankSystem.get(from.level());
        var fromAccount = bank.getAccount(from.getUUID());
        
        if (fromAccount == null || fromAccount.getBalance() < amountWithCommission) {
            from.sendSystemMessage(Component.literal("§c✗ Недостаточно средств с учётом комиссии!"));
            return false;
        }
        
        // Используем withdrawPayment — БЕЗ проверки лимита!
        if (!fromAccount.withdrawPayment(from, (int) amountWithCommission)) {
            return false;
        }
        
        if (bank.transferMoney(from.getUUID(), to.getUUID(), amountRub, from)) {
            from.sendSystemMessage(Component.literal(
                "§a✓ Переведено " + amountRub + "₽ игроку " + to.getName().getString() +
                " §7(комиссия: §c" + commission + "₽§7)"
            ));
            bank.setDirty();
            return true;
        }
        
        fromAccount.deposit((int) amountWithCommission);
        bank.setDirty();
        return false;
    }

    public static boolean depositToBank(ServerPlayer player, int amountRub) {
        var bank = BankSystem.get(player.level());
        var account = bank.getOrCreateAccount(player.getUUID());
        
        account.deposit(amountRub);
        bank.setDirty();
        
        player.sendSystemMessage(Component.literal("§a✓ На счёт зачислено " + amountRub + "₽"));
        return true;
    }
    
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