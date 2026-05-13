package com.mendi.russianmoneymod.blocks;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ModBlockDescriptions {
    
    public static class LoaderStartBlock extends Block {
        public LoaderStartBlock(Properties props) {
            super(props);
        }
        
        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, 
                                    List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§6§l🚚 НАЧАЛО МАРШРУТА ГРУЗЧИКА"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
            tooltip.add(Component.literal("§f│ §7Здесь начинается работа грузчика    §f│"));
            tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
            tooltip.add(Component.literal("§f│ §e▪ §fНажмите ПКМ по блоку:           §f│"));
            tooltip.add(Component.literal("§f│   §7- Возьмите грузовой ящик         §f│"));
            tooltip.add(Component.literal("§f│   §7- Получите эффект замедления     §f│"));
            tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
            tooltip.add(Component.literal("§f│ §c⚠ ВНИМАНИЕ:                        §f│"));
            tooltip.add(Component.literal("§f│   §7- Нельзя выбросить ящик          §f│"));
            tooltip.add(Component.literal("§f│   §7- Нельзя взять второй ящик       §f│"));
            tooltip.add(Component.literal("§f│   §7- Несите груз на §c[ФИНИШ] §7     §f│"));
            tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§7Награда за доставку: §a+250₽"));
            
            super.appendHoverText(stack, context, tooltip, flag);
        }
    }
    
    public static class LoaderEndBlock extends Block {
        public LoaderEndBlock(Properties props) {
            super(props);
        }
        
        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, 
                                    List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§a§l🎯 ФИНИШ МАРШРУТА ГРУЗЧИКА"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
            tooltip.add(Component.literal("§f│ §7Конечная точка доставки груза     §f│"));
            tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
            tooltip.add(Component.literal("§f│ §e▪ §fНажмите ПКМ с ящиком в руке:   §f│"));
            tooltip.add(Component.literal("§f│   §7- Сдайте груз                   §f│"));
            tooltip.add(Component.literal("§f│   §7- Получите награду              §f│"));
            tooltip.add(Component.literal("§f│   §7- Замедление исчезнет           §f│"));
            tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
            tooltip.add(Component.literal("§f│ §a✓ БОНУСЫ:                         §f│"));
            tooltip.add(Component.literal("§f│   §7- Быстрая доставка = больше денег§f│"));
            tooltip.add(Component.literal("§f│   §7- Можно работать сколько угодно §f│"));
            tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§7Заработок отображается в HUD"));
            
            super.appendHoverText(stack, context, tooltip, flag);
        }
    }

    public static class PrisonWallBlock extends Block {
        public PrisonWallBlock(Properties props) {
            super(props);
        }
        
        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, 
                                    List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§c§l⛓️ ТЮРЕМНАЯ СТЕНА ⛓️"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
            tooltip.add(Component.literal("§f│ §7Бесконечный источник отмычек      §f│"));
            tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
            tooltip.add(Component.literal("§f│ §e▪ §fШанс выпадения отмычки: §a20%  §f│"));
            tooltip.add(Component.literal("§f│ §e▪ §fБлок восстанавливается         §f│"));
            tooltip.add(Component.literal("§f│ §e▪ §fРаботает только в тюрьме       §f│"));
            tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
            super.appendHoverText(stack, context, tooltip, flag);
        }
    }

    public static class PrisonDoorBlock extends Block {
        public PrisonDoorBlock(Properties props) {
            super(props);
        }
        
        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, 
                                    List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§c§l🚪 ТЮРЕМНАЯ ДВЕРЬ 🚪"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
            tooltip.add(Component.literal("§f│ §7Взлом отмычкой:                   §f│"));
            tooltip.add(Component.literal("§f│   §e▪ §fШанс успеха: §a50%           §f│"));
            tooltip.add(Component.literal("§f│   §e▪ §fПри провале: §cотмычка ломается§f│"));
            tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
            tooltip.add(Component.literal("§f│ §a✓ При успехе:                     §f│"));
            tooltip.add(Component.literal("§f│   §7- Побег из тюрьмы               §f│"));
            tooltip.add(Component.literal("§f│   §7- +3 звезды розыска             §f│"));
            tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
            super.appendHoverText(stack, context, tooltip, flag);
        }
    }
}