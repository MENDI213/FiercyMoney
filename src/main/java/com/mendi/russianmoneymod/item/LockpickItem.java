package com.mendi.russianmoneymod.item;

import com.mendi.russianmoneymod.util.ItemNbtHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.mendi.russianmoneymod.util.ItemNbtHelper;

import java.util.List;
import java.util.UUID;

public class LockpickItem extends Item {

    public LockpickItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (!isValidLockpick(stack, sp)) {
                sp.sendSystemMessage(Component.literal("§c✖ Эта отмычка не работает!"));
                stack.shrink(1);
                return InteractionResultHolder.fail(stack);
            }
            sp.sendSystemMessage(Component.literal("§a✓ Отмычка готова"));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static boolean isValidLockpick(ItemStack stack, ServerPlayer player) {
        if (stack.isEmpty() || stack.getItem() != ModItems.LOCKPICK.get()) return false;
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.contains("rm_valid_lockpick") && tag.getBoolean("rm_valid_lockpick")
                && tag.hasUUID("rm_owner") && tag.getUUID("rm_owner").equals(player.getUUID());
    }

    public static ItemStack createValidLockpick(UUID ownerId) {
        ItemStack stack = new ItemStack(ModItems.LOCKPICK.get());
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("rm_valid_lockpick", true);
        tag.putUUID("rm_owner", ownerId);
        tag.putLong("rm_created", System.currentTimeMillis());
        ItemNbtHelper.saveTag(stack, tag);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, 
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§6§l🔧 ТЮРЕМНАЯ ОТМЫЧКА"));
        tooltip.add(Component.literal(""));
        
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        if (!tag.isEmpty() && tag.contains("rm_valid_lockpick") && tag.getBoolean("rm_valid_lockpick")) {
            if (tag.hasUUID("rm_owner")) {
                UUID owner = tag.getUUID("rm_owner");
                tooltip.add(Component.literal("§a✓ Рабочая"));
                tooltip.add(Component.literal("§7Владелец: §f" + owner.toString().substring(0, 8) + "..."));
            }
        } else {
            tooltip.add(Component.literal("§c✖ НЕРАБОЧАЯ"));
            tooltip.add(Component.literal("§7Эта отмычка не пригодна"));
        }
        
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
        tooltip.add(Component.literal("§f│ §7Как использовать:                 §f│"));
        tooltip.add(Component.literal("§f│ §e1. §fНайдите отмычку в стене      §f│"));
        tooltip.add(Component.literal("§f│    §7(20% шанс при ломании)        §f│"));
        tooltip.add(Component.literal("§f│ §e2. §fПодойдите к тюремной двери   §f│"));
        tooltip.add(Component.literal("§f│ §e3. §fПКМ по двери с отмычкой      §f│"));
        tooltip.add(Component.literal("§f│    §7- 50% успех / 50% поломка     §f│"));
        tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§c§l⚠ ВНИМАНИЕ:"));
        tooltip.add(Component.literal("§c• Нельзя иметь больше одной отмычки"));
        tooltip.add(Component.literal("§c• Чужие отмычки не работают"));
        tooltip.add(Component.literal("§c• При неудаче отмычка ломается"));
        
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.contains("rm_valid_lockpick") && tag.getBoolean("rm_valid_lockpick");
    }
}