package com.mendi.russianmoneymod.jobs.item;

import com.mendi.russianmoneymod.core.config.ServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import java.util.List;

public class MinedResourceItem extends Item {
    public enum ResourceType { IRON, GOLD, DIAMOND }

    private final ResourceType type;

    public MinedResourceItem(Properties properties, ResourceType type) {
        super(properties);
        this.type = type;
    }

    public int getSellPrice() {
        return switch (type) {
            case IRON -> ServerConfig.COMMON.miner.ironPrice.get();
            case GOLD -> ServerConfig.COMMON.miner.goldPrice.get();
            case DIAMOND -> ServerConfig.COMMON.miner.diamondPrice.get();
        };
    }

    @Override
    public Component getName(ItemStack stack) {
        return switch (type) {
            case IRON -> Component.literal("§7Добытое железо");
            case GOLD -> Component.literal("§eДобытое золото");
            case DIAMOND -> Component.literal("§bДобытый алмаз");
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§fЦена продажи: §a" + getSellPrice() + "₽"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}