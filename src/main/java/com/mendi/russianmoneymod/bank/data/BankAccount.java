package com.mendi.russianmoneymod.bank.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.item.BankCardItem;
import com.mendi.russianmoneymod.notification.NotificationSystem;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class BankAccount {
    private final UUID accountId;
    private final UUID playerId;
    private long balance;
    private final String accountNumber;
    private boolean isActive;

    private boolean isFrozen = false;
    private long frozenUntil = 0;
    private String frozenBy = "";
    private String frozenReason = "";

    // Кэш для лимитов
    private transient String cardType = null;
    private transient long lastCardCheck = 0;
    private transient long withdrawCooldownUntil = 0;
    private transient long cooldownLimit = 0;

    public BankAccount(UUID playerId) {
        this.accountId = UUID.randomUUID();
        this.playerId = playerId;
        this.balance = 0;
        this.accountNumber = generateAccountNumber();
        this.isActive = true;
    }

    public BankAccount(CompoundTag tag) {
        this.accountId = UUID.fromString(tag.getString("accountId"));
        this.playerId = UUID.fromString(tag.getString("playerId"));
        this.balance = Math.max(0, tag.getLong("balance"));
        this.accountNumber = tag.getString("accountNumber");
        this.isActive = tag.getBoolean("isActive");
        this.isFrozen = tag.getBoolean("isFrozen");
        this.frozenUntil = tag.getLong("frozenUntil");
        this.frozenBy = tag.getString("frozenBy");
        this.frozenReason = tag.getString("frozenReason");
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("accountId", accountId.toString());
        tag.putString("playerId", playerId.toString());
        tag.putLong("balance", balance);
        tag.putString("accountNumber", accountNumber);
        tag.putBoolean("isActive", isActive);
        tag.putBoolean("isFrozen", isFrozen);
        tag.putLong("frozenUntil", frozenUntil);
        tag.putString("frozenBy", frozenBy);
        tag.putString("frozenReason", frozenReason);
        return tag;
    }

    // ===== КАРТА И ЛИМИТЫ =====

    private String getCardType(ServerPlayer player) {
        if (player == null) return "Standart";
        if (System.currentTimeMillis() - lastCardCheck > 5000) {
            cardType = null;
            for (ItemStack stack : player.getInventory().items) {
                if (stack.getItem() instanceof BankCardItem) {
                    UUID owner = BankCardItem.getOwner(stack);
                    if (owner != null && owner.equals(playerId)) {
                        cardType = BankCardItem.getCardType(stack);
                        break;
                    }
                }
            }
            if (cardType == null) {
                cardType = "Standart";
            }
            lastCardCheck = System.currentTimeMillis();
        }
        return cardType;
    }

    /**
     * Проверка лимита на СНЯТИЕ НАЛИЧНЫХ (только для банкомата)
     */
    public boolean canWithdrawCash(ServerPlayer player, long amount) {
        if (player == null) return true;
        
        long currentTime = System.currentTimeMillis();
        
        if (isFrozen()) {
            player.sendSystemMessage(Component.literal("§c✖ Счет заморожен!"));
            return false;
        }

        // Если КД активен
        if (currentTime < withdrawCooldownUntil) {
            long remaining = (withdrawCooldownUntil - currentTime) / 1000;
            long hours = remaining / 3600;
            long minutes = (remaining % 3600) / 60;
            player.sendSystemMessage(Component.literal(
                "§c✖ Лимит снятия наличных исчерпан! Подождите " + hours + "ч " + minutes + "м"
            ));
            return false;
        }

        // Получаем тип карты
        String card = getCardType(player);
        long limit;

        switch (card) {
            case "Platinum":
                limit = 1000000;
                break;
            case "Gold":
                limit = 300000;
                break;
            default:
                limit = 50000;
                break;
        }

        // Проверка что сумма не больше лимита
        if (amount > limit) {
            player.sendSystemMessage(Component.literal(
                "§c✖ Лимит снятия наличных: " + limit + "₽ за 3 часа!"
            ));
            return false;
        }

        // Проверка что не превышен лимит с учётом уже снятого
        if (cooldownLimit > 0 && (amount + cooldownLimit) > limit) {
            long remaining = limit - cooldownLimit;
            player.sendSystemMessage(Component.literal(
                "§c✖ Вы уже сняли " + cooldownLimit + "₽. Можно снять ещё " + remaining + "₽"
            ));
            return false;
        }

        return true;
    }

    public void resetWithdrawLimit() {
        this.withdrawCooldownUntil = 0;
        this.cooldownLimit = 0;
        this.cardType = null;
        this.lastCardCheck = 0;
    }

    public void updateWithdrawCooldown(ServerPlayer player, long amount) {
        if (player == null) return;
        long currentTime = System.currentTimeMillis();
        
        if (currentTime >= withdrawCooldownUntil) {
            withdrawCooldownUntil = currentTime + 3 * 60 * 60 * 1000; // 3 часа
            cooldownLimit = amount;
        } else {
            cooldownLimit += amount;
        }
    }

    // ===== ОСНОВНЫЕ МЕТОДЫ =====

    public boolean deposit(long amountRub) {
        if (amountRub <= 0 || balance > Long.MAX_VALUE - amountRub) return false;
        balance += amountRub;
        return true;
    }

    /**
     * СНЯТИЕ НАЛИЧНЫХ — с проверкой лимита (только банкомат)
     */
    public boolean withdrawCash(ServerPlayer player, long amountRub) {
        if (isFrozen()) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("§c✖ Счет заморожен!"));
            }
            return false;
        }
        if (amountRub <= 0 || balance < amountRub) return false;
        balance -= amountRub;
        return true;
    }

    /**
     * БЕЗНАЛИЧНЫЙ ПЛАТЕЖ — БЕЗ проверки лимита (покупки, налоги, переводы, карты)
     */
    public boolean withdrawPayment(ServerPlayer player, long amountRub) {
        if (isFrozen()) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("§c✖ Счет заморожен!"));
            }
            return false;
        }
        if (amountRub <= 0 || balance < amountRub) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("§c✖ Недостаточно средств!"));
            }
            return false;
        }
        balance -= amountRub;
        return true;
    }

    /**
     * СНЯТИЕ ДЛЯ НАЛОГОВ — разрешено даже при заморозке
     */
    public boolean withdrawForTax(long amountRub) {
        if (amountRub <= 0 || balance < amountRub) return false;
        balance -= amountRub;
        return true;
    }

    public void deactivate() { this.isActive = false; }

    private static String generateAccountNumber() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append((int) (Math.random() * 10));
            if ((i + 1) % 4 == 0 && i != 15) sb.append(" ");
        }
        return sb.toString();
    }

    public void setBalance(long newBalance) {
        this.balance = Math.max(0, newBalance);
    }

    public boolean isFrozen() {
        return isFrozen && System.currentTimeMillis() < frozenUntil;
    }

    public String getFrozenInfo() {
        if (!isFrozen()) return null;
        long minutes = Math.max(0, (frozenUntil - System.currentTimeMillis()) / 60000);
        return "§c§lЗАБЛОКИРОВАН\n§fКем: §7" + frozenBy +
            "\n§fПричина: §7" + frozenReason +
            "\n§fОсталось: §c" + minutes + " мин";
    }

    public boolean freeze(String by, int hours, String reason) {
        if (hours <= 0) return false;
        this.isFrozen = true;
        this.frozenUntil = System.currentTimeMillis() + hours * 60L * 60 * 1000;
        this.frozenBy = by == null ? "" : by;
        this.frozenReason = reason == null ? "" : reason;
        
        // Отправляем уведомление игроку
        ServerPlayer player = getPlayer(playerId);
        if (player != null) {
            NotificationSystem.notifyAccountFrozen(player, reason, hours);
        }
        
        return true;
    }

    public boolean unfreeze() {
        if (!this.isFrozen) return false;
        this.isFrozen = false;
        this.frozenUntil = 0;
        this.frozenBy = "";
        this.frozenReason = "";
        
        // Отправляем уведомление игроку
        ServerPlayer player = getPlayer(playerId);
        if (player != null) {
            NotificationSystem.notifyAccountUnfrozen(player);
        }
        
        return true;
    }
    private ServerPlayer getPlayer(UUID uuid) {
        if (RussianMoneyMod.getServer() == null) return null;
        return RussianMoneyMod.getServer().getPlayerList().getPlayer(uuid);
    }

    public UUID getAccountId() { return accountId; }
    public UUID getPlayerId() { return playerId; }
    public long getBalance() { return balance; }
    public String getAccountNumber() { return accountNumber; }
    public boolean isActive() { return isActive; }
}