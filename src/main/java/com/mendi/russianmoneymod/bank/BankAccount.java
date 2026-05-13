package com.mendi.russianmoneymod.bank;

import net.minecraft.nbt.CompoundTag;
import java.util.UUID;

public class BankAccount {
    private final UUID accountId;
    private final UUID playerId;
    private long balance; // теперь всегда в рублях!
    private final String accountNumber;
    private boolean isActive;
    private boolean isFrozen = false;
    private long frozenUntil = 0;
    private String frozenBy = "";
    private String frozenReason = "";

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
        this.balance = tag.getLong("balance");
        this.accountNumber = tag.getString("accountNumber");
        this.isActive = tag.getBoolean("isActive");
        // Новые поля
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
        // Новые поля
        tag.putBoolean("isFrozen", isFrozen);
        tag.putLong("frozenUntil", frozenUntil);
        tag.putString("frozenBy", frozenBy);
        tag.putString("frozenReason", frozenReason);
        return tag;
    }

    public UUID getAccountId() { return accountId; }
    public UUID getPlayerId() { return playerId; }
    public long getBalance() { return balance; }
    public String getAccountNumber() { return accountNumber; }
    public boolean isActive() { return isActive; }

    public boolean deposit(long amountRub) {
        if (isFrozen()) {
            return false; // Нельзя положить на замороженный счёт
        }
        if (amountRub <= 0) return false;
        if (balance > Long.MAX_VALUE - amountRub) return false;
        balance += amountRub;
        return true;
    }

    public boolean withdraw(long amountRub) {
        if (isFrozen()) {
            return false; // Нельзя снять с замороженного счёта
        }
        if (amountRub <= 0 || balance < amountRub) return false;
        balance -= amountRub;
        return true;
    }

    public void deactivate() {
        this.isActive = false;
    }

    private static String generateAccountNumber() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append((int)(Math.random() * 10));
            if ((i + 1) % 4 == 0 && i != 15) sb.append(" ");
        }
        return sb.toString();
    }

    public void setBalance(long newBalance) {
        this.balance = newBalance;
    }
    public boolean isFrozen() { 
        return isFrozen && System.currentTimeMillis() < frozenUntil; 
    }

    public String getFrozenInfo() {
        if (!isFrozen()) return null;
        long minutes = (frozenUntil - System.currentTimeMillis()) / (60 * 1000);
        return "§c§lЗАБЛОКИРОВАН\n§fКем: §7" + frozenBy + "\n§fПричина: §7" + frozenReason + "\n§fОсталось: §c" + minutes + " мин";
    }

    public boolean freeze(String adminName, int hours, String reason) {
        this.isFrozen = true;
        this.frozenUntil = System.currentTimeMillis() + (hours * 60 * 60 * 1000L);
        this.frozenBy = adminName;
        this.frozenReason = reason;
        return true;
    }

    public boolean unfreeze() {
        this.isFrozen = false;
        this.frozenUntil = 0;
        return true;
    }
}