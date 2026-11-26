package com.mendi.russianmoneymod.jobs.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class CargoBoxItem extends Item {
    
    public CargoBoxItem(Properties props) {
        super(props);
    }
    
    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("§6§lГрузовой ящик");
    }
    
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, 
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§7📦 Рабочий инструмент грузчика"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§e┌─────────────────────┐"));
        tooltip.add(Component.literal("§e│ Как использовать:                  │"));
        tooltip.add(Component.literal("§e├─────────────────────┤"));
        tooltip.add(Component.literal("§e│ §f1. Возьмите на §a[СТАРТ]         §e│"));
        tooltip.add(Component.literal("§e│ §f2. Отнесите на §c[ФИНИШ]         §e│"));
        tooltip.add(Component.literal("§e│ §f3. Получите деньги!              §e│"));
        tooltip.add(Component.literal("§e└─────────────────────┘"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§7⚠ Нельзя выбрасывать!"));
        tooltip.add(Component.literal("§7⚠ Приносит замедление"));
        
        super.appendHoverText(stack, context, tooltip, flag);
    }
}