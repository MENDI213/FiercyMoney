package com.mendi.russianmoneymod.police.gear;

import com.mendi.russianmoneymod.RussianMoneyMod;
//import com.mendi.russianmoneymod.config.PoliceConfig;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.police.item.HandcuffKeyItem;
import com.mendi.russianmoneymod.police.item.HandcuffsItem;
import com.mendi.russianmoneymod.items.ModItems;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PoliceGearStorage {
    private static final Map<UUID, StoredPlayerInventory> storedInventories = new HashMap<>();
    
    public static class StoredPlayerInventory {
        public final NonNullList<ItemStack> mainInventory = NonNullList.withSize(36, ItemStack.EMPTY);
        public final NonNullList<ItemStack> armorInventory = NonNullList.withSize(4, ItemStack.EMPTY);
        public final NonNullList<ItemStack> offhandInventory = NonNullList.withSize(1, ItemStack.EMPTY);
        public int selectedSlot;
        
        public StoredPlayerInventory(ServerPlayer player) {
            for (int i = 0; i < 36; i++) {
                mainInventory.set(i, player.getInventory().items.get(i).copy());
            }
            for (int i = 0; i < 4; i++) {
                armorInventory.set(i, player.getInventory().armor.get(i).copy());
            }
            offhandInventory.set(0, player.getInventory().offhand.get(0).copy());
            this.selectedSlot = player.getInventory().selected;
        }
        
        public void restore(ServerPlayer player) {
            player.getInventory().clearContent();
            
            for (int i = 0; i < 36; i++) {
                player.getInventory().items.set(i, mainInventory.get(i).copy());
            }
            for (int i = 0; i < 4; i++) {
                player.getInventory().armor.set(i, armorInventory.get(i).copy());
            }
            player.getInventory().offhand.set(0, offhandInventory.get(0).copy());
            player.getInventory().selected = selectedSlot;
        }
        
        public CompoundTag save(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            
            ListTag mainList = new ListTag();
            for (ItemStack stack : mainInventory) {
                mainList.add(stack.save(provider));
            }
            tag.put("main", mainList);
            
            ListTag armorList = new ListTag();
            for (ItemStack stack : armorInventory) {
                armorList.add(stack.save(provider));
            }
            tag.put("armor", armorList);
            
            ListTag offhandList = new ListTag();
            offhandList.add(offhandInventory.get(0).save(provider));
            tag.put("offhand", offhandList);
            
            tag.putInt("selected", selectedSlot);
            
            return tag;
        }
        
        public static StoredPlayerInventory load(CompoundTag tag, HolderLookup.Provider provider) {
            StoredPlayerInventory storage = new StoredPlayerInventory();
            
            ListTag mainList = tag.getList("main", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(36, mainList.size()); i++) {
                storage.mainInventory.set(i, ItemStack.parse(provider, mainList.getCompound(i)).orElse(ItemStack.EMPTY));
            }
            
            ListTag armorList = tag.getList("armor", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(4, armorList.size()); i++) {
                storage.armorInventory.set(i, ItemStack.parse(provider, armorList.getCompound(i)).orElse(ItemStack.EMPTY));
            }
            
            ListTag offhandList = tag.getList("offhand", Tag.TAG_COMPOUND);
            if (!offhandList.isEmpty()) {
                storage.offhandInventory.set(0, ItemStack.parse(provider, offhandList.getCompound(0)).orElse(ItemStack.EMPTY));
            }
            
            storage.selectedSlot = tag.getInt("selected");
            
            return storage;
        }
        
        private StoredPlayerInventory() {}
    }
    
    public static void storeInventory(ServerPlayer player) {
        storedInventories.put(player.getUUID(), new StoredPlayerInventory(player));
        RussianMoneyMod.LOGGER.info("Инвентарь игрока {} сохранён", player.getName().getString());
    }
    
    public static boolean restoreInventory(ServerPlayer player) {
        StoredPlayerInventory stored = storedInventories.remove(player.getUUID());
        if (stored != null) {
            stored.restore(player);
            RussianMoneyMod.LOGGER.info("Инвентарь игрока {} восстановлен", player.getName().getString());
            return true;
        }
        return false;
    }
    
    public static void equipPoliceGear(ServerPlayer player) {
        player.getInventory().clearContent();
        
        setEquipment(player, EquipmentSlot.HEAD, ServerConfig.COMMON.police.helmetItem.get());
        setEquipment(player, EquipmentSlot.CHEST, ServerConfig.COMMON.police.chestplateItem.get());
        setEquipment(player, EquipmentSlot.LEGS, ServerConfig.COMMON.police.leggingsItem.get());
        setEquipment(player, EquipmentSlot.FEET, ServerConfig.COMMON.police.bootsItem.get());
        
        List<? extends String> hotbarItems = ServerConfig.COMMON.police.hotbarItems.get();
        for (int i = 0; i < Math.min(9, hotbarItems.size()); i++) {
            String[] parts = hotbarItems.get(i).split(":");
            if (parts.length >= 3) {
                String itemId = parts[0] + ":" + parts[1];
                int count = Integer.parseInt(parts[2]);
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemId));
                if (item != null) {
                    ItemStack stack = new ItemStack(item, count);
                    if (!stack.isEmpty()) {
                        player.getInventory().setItem(i, stack);
                    }
                }
            }
        }
        
        boolean hasHandcuffs = false;
        boolean hasKey = false;
        
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof HandcuffsItem) hasHandcuffs = true;
            if (stack.getItem() instanceof HandcuffKeyItem) hasKey = true;
        }
        
        if (!hasHandcuffs) {
            player.getInventory().add(new ItemStack(ModItems.HANDCUFFS.get()));
        }
        if (!hasKey) {
            player.getInventory().add(new ItemStack(ModItems.HANDCUFF_KEY.get(), 3));
        }
        
        player.sendSystemMessage(Component.literal("§7Снаряжение выдано!"));
    }
    
    private static void setEquipment(ServerPlayer player, EquipmentSlot slot, String itemId) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemId));
        if (item != null) {
            player.setItemSlot(slot, new ItemStack(item));
        }
    }
}