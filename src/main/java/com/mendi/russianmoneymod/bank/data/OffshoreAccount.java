package com.mendi.russianmoneymod.bank.data;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

public class OffshoreAccount {
    private final UUID accountId;
    private final UUID playerId;
    private long balance;
    private final String accountNumber;
    private boolean isActive;

    public OffshoreAccount(UUID playerId) {
        this.accountId = UUID.randomUUID();
        this.playerId = playerId;
        this.balance = 0;
        this.accountNumber = generateAccountNumber();
        this.isActive = true;
    }

    public OffshoreAccount(CompoundTag tag) {
        this.accountId = UUID.fromString(tag.getString("accountId"));
        this.playerId = UUID.fromString(tag.getString("playerId"));
        this.balance = Math.max(0, tag.getLong("balance"));
        this.accountNumber = tag.getString("accountNumber");
        this.isActive = tag.getBoolean("isActive");
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("accountId", accountId.toString());
        tag.putString("playerId", playerId.toString());
        tag.putLong("balance", balance);
        tag.putString("accountNumber", accountNumber);
        tag.putBoolean("isActive", isActive);
        return tag;
    }

    public UUID getAccountId() { return accountId; }
    public UUID getPlayerId() { return playerId; }
    public long getBalance() { return balance; }
    public String getAccountNumber() { return accountNumber; }
    public boolean isActive() { return isActive; }

    public boolean deposit(long amount) {
        if (amount <= 0 || balance > Long.MAX_VALUE - amount) return false;
        balance += amount;
        return true;
    }

    public boolean withdraw(long amount) {
        if (amount <= 0 || balance < amount) return false;
        balance -= amount;
        return true;
    }

    public void deactivate() { this.isActive = false; }

    private static String generateAccountNumber() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            sb.append((int) (Math.random() * 10));
            if ((i + 1) % 4 == 0 && i != 11) sb.append("-");
        }
        return sb.toString();
    }
}