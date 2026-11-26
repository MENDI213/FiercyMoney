package com.mendi.russianmoneymod.market;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class MarketItem {
    public UUID itemId;
    public UUID sellerUUID;
    public String sellerName;
    public ItemStack itemStack;
    public int price;
    public int amount; // Количество предметов в лоте
    public long createdAt;
    public boolean isActive;

    public MarketItem(UUID sellerUUID, String sellerName, ItemStack itemStack, int price, int amount) {
        this.itemId = UUID.randomUUID();
        this.sellerUUID = sellerUUID;
        this.sellerName = sellerName;
        this.itemStack = itemStack.copy();
        this.price = Math.max(1, price);
        this.amount = Math.max(1, amount);
        this.createdAt = System.currentTimeMillis();
        this.isActive = true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("itemId", itemId);
        tag.putUUID("sellerUUID", sellerUUID);
        tag.putString("sellerName", sellerName);
        tag.put("itemStack", itemStack.save(RegistryAccess.EMPTY));
        tag.putInt("price", price);
        tag.putInt("amount", amount);
        tag.putLong("createdAt", createdAt);
        tag.putBoolean("isActive", isActive);
        return tag;
    }

    public static MarketItem load(CompoundTag tag) {
        int amount = tag.contains("amount") ? tag.getInt("amount") : 1;
        MarketItem item = new MarketItem(
            tag.getUUID("sellerUUID"),
            tag.getString("sellerName"),
            ItemStack.parse(RegistryAccess.EMPTY, tag.getCompound("itemStack")).orElse(ItemStack.EMPTY),
            tag.getInt("price"),
            amount
        );
        item.itemId = tag.getUUID("itemId");
        item.createdAt = tag.getLong("createdAt");
        item.isActive = tag.getBoolean("isActive");
        return item;
    }
}