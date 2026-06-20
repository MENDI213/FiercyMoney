package com.mendi.russianmoneymod.advent;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;

public class AdventCalendarReward {
    public final Item item;
    public final int count;
    public final String customName;
    public final List<Component> lore;

    public AdventCalendarReward(Item item, int count, String customName, List<Component> lore) {
        this.item = item;
        this.count = count;
        this.customName = customName;
        this.lore = lore;
    }

    public ItemStack createStack() {
        ItemStack stack = new ItemStack(item, count);
        if (customName != null && !customName.isEmpty()) {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(customName));
        }
        return stack;
    }

    public static AdventCalendarReward fromString(String str) {
        // Формат: "minecraft:stick:1:День 1" или "minecraft:diamond:5:Алмазы"
        // Нужно правильно разделить, учитывая что itemId содержит двоеточие
        
        int lastColon = str.lastIndexOf(':');
        String nameAndMaybeCount = str.substring(0, lastColon);
        String customName = str.substring(lastColon + 1);
        
        // Теперь разбираем itemId и count из nameAndMaybeCount
        int countColon = nameAndMaybeCount.lastIndexOf(':');
        String itemId = nameAndMaybeCount.substring(0, countColon);
        String countStr = nameAndMaybeCount.substring(countColon + 1);
        
        int count = 1;
        try {
            count = Integer.parseInt(countStr);
        } catch (NumberFormatException e) {
            // Если не число, значит это имя, а count не указан
            customName = nameAndMaybeCount.substring(countColon + 1);
            itemId = nameAndMaybeCount.substring(0, countColon);
            count = 1;
        }
        
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(itemId));
        if (item == Items.AIR || item == null) {
            item = Items.STICK;
        }
        
        return new AdventCalendarReward(item, count, customName, new ArrayList<>());
    }
}