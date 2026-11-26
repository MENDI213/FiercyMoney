package com.mendi.russianmoneymod.jail.item;

import com.mendi.russianmoneymod.core.util.ItemNbtHelper;
import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

public class LockpickItem extends Item {

    public LockpickItem(Properties properties) { super(properties); }

    // ===== ИСПОЛЬЗОВАНИЕ ОТМЫЧКИ В РУКЕ (ПКМ ПО ВОЗДУХУ) =====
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

    // ===== ИСПОЛЬЗОВАНИЕ ОТМЫЧКИ НА ИГРОКЕ (ВЗЛОМ НАРУЧНИКОВ) =====
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, 
                                                  LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer thief)) return InteractionResult.PASS;
        if (!(target instanceof ServerPlayer suspect)) return InteractionResult.PASS;

        // Проверяем, что отмычка валидна
        if (!isValidLockpick(stack, thief)) {
            thief.sendSystemMessage(Component.literal("§c✖ Эта отмычка не работает!"));
            return InteractionResult.FAIL;
        }

        // Нельзя взломать самого себя
        if (thief.equals(suspect)) {
            thief.sendSystemMessage(Component.literal("§c✖ Нельзя взломать самого себя!"));
            return InteractionResult.FAIL;
        }

        // Проверяем, что цель закована
        if (!HandcuffManager.isCuffed(suspect)) {
            thief.sendSystemMessage(Component.literal("§c✖ На игроке нет наручников!"));
            return InteractionResult.FAIL;
        }

        // Запускаем взлом
        if (HandcuffManager.startPickpocket(thief, suspect)) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }

    // ===== ПРОВЕРКА ВАЛИДНОСТИ ОТМЫЧКИ =====
    public static boolean isValidLockpick(ItemStack stack, ServerPlayer player) {
        if (stack.isEmpty() || stack.getItem() != ModItems.LOCKPICK.get()) return false;
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.contains("rm_valid_lockpick") && tag.getBoolean("rm_valid_lockpick")
                && tag.hasUUID("rm_owner") && tag.getUUID("rm_owner").equals(player.getUUID());
    }

    // ===== СОЗДАНИЕ РАБОЧЕЙ ОТМЫЧКИ =====
    public static ItemStack createValidLockpick(UUID ownerId) {
        ItemStack stack = new ItemStack(ModItems.LOCKPICK.get());
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("rm_valid_lockpick", true);
        tag.putUUID("rm_owner", ownerId);
        tag.putLong("rm_created", System.currentTimeMillis());
        ItemNbtHelper.saveTag(stack, tag);
        return stack;
    }

    // ===== TOOLTIP =====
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
        tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
        tooltip.add(Component.literal("§f│ §c§lНОВАЯ ФУНКЦИЯ:                  §f│"));
        tooltip.add(Component.literal("§f│ §e4. §fПКМ по игроку в наручниках   §f│"));
        tooltip.add(Component.literal("§f│    §7- Взлом наручников            §f│"));
        tooltip.add(Component.literal("§f│    §7- Время: " + 
            com.mendi.russianmoneymod.core.config.ServerConfig.COMMON.handcuffs.pickpocketTimeSeconds.get() + " сек    §f│"));
        tooltip.add(Component.literal("§f│    §7- Шанс: " + 
            com.mendi.russianmoneymod.core.config.ServerConfig.COMMON.handcuffs.pickpocketChancePercent.get() + "%       §f│"));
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