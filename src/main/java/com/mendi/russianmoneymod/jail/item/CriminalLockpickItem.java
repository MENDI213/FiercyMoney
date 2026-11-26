package com.mendi.russianmoneymod.jail.item;

import com.mendi.russianmoneymod.RussianMoneyMod;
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

public class CriminalLockpickItem extends Item {

    public CriminalLockpickItem(Properties properties) {
        super(properties);
    }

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
            // Для отладки выведем статус
            RussianMoneyMod.LOGGER.debug("Попытка взлома: цель {} не в наручниках (rm_cuffed={})",
                    suspect.getName().getString(),
                    suspect.getPersistentData().getBoolean("rm_cuffed"));
            return InteractionResult.FAIL;
        }

        // Запускаем взлом
        if (HandcuffManager.startPickpocket(thief, suspect)) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (!isValidLockpick(stack, sp)) {
                CompoundTag tag = ItemNbtHelper.getTag(stack);
                if (!tag.hasUUID("rm_owner")) {
                    makeValidForPlayer(stack, sp);
                    sp.sendSystemMessage(Component.literal("§a✓ Отмычка активирована для вас!"));
                } else {
                    sp.sendSystemMessage(Component.literal("§c✖ Эта отмычка принадлежит другому игроку!"));
                    return InteractionResultHolder.fail(stack);
                }
            } else {
                sp.sendSystemMessage(Component.literal("§a✓ Криминальная отмычка готова"));
                sp.sendSystemMessage(Component.literal("§7Используйте на игроке в наручниках!"));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static boolean isValidLockpick(ItemStack stack, ServerPlayer player) {
        if (stack.isEmpty() || stack.getItem() != ModItems.CRIMINAL_LOCKPICK.get()) return false;
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.contains("rm_valid_lockpick") && tag.getBoolean("rm_valid_lockpick")
                && tag.hasUUID("rm_owner") && tag.getUUID("rm_owner").equals(player.getUUID());
    }

    public static void makeValidForPlayer(ItemStack stack, ServerPlayer player) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        tag.putBoolean("rm_valid_lockpick", true);
        tag.putUUID("rm_owner", player.getUUID());
        tag.putLong("rm_created", System.currentTimeMillis());
        ItemNbtHelper.saveTag(stack, tag);
    }

    public static ItemStack createValidLockpick(UUID ownerId) {
        ItemStack stack = new ItemStack(ModItems.CRIMINAL_LOCKPICK.get());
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
        tooltip.add(Component.literal("§c§l🔓 КРИМИНАЛЬНАЯ ОТМЫЧКА"));
        tooltip.add(Component.literal(""));

        CompoundTag tag = ItemNbtHelper.getTag(stack);
        if (!tag.isEmpty() && tag.contains("rm_valid_lockpick") && tag.getBoolean("rm_valid_lockpick")) {
            if (tag.hasUUID("rm_owner")) {
                UUID owner = tag.getUUID("rm_owner");
                String ownerName = "Неизвестно";
                if (RussianMoneyMod.getServer() != null) {
                    var player = RussianMoneyMod.getServer().getPlayerList().getPlayer(owner);
                    if (player != null) ownerName = player.getName().getString();
                }
                tooltip.add(Component.literal("§a✓ Рабочая"));
                tooltip.add(Component.literal("§7Владелец: §e" + ownerName));
                tooltip.add(Component.literal("§7ID: §8" + owner.toString().substring(0, 8) + "..."));
            }
        } else {
            tooltip.add(Component.literal("§e⚡ НЕАКТИВНАЯ"));
            tooltip.add(Component.literal("§7Нажмите ПКМ чтобы активировать"));
            tooltip.add(Component.literal("§7(привяжется к вам)"));
        }

        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
        tooltip.add(Component.literal("§f│ §7Как использовать:                 §f│"));
        tooltip.add(Component.literal("§f│ §e1. §fНайдите игрока в наручниках  §f│"));
        tooltip.add(Component.literal("§f│ §e2. §fНажмите ПКМ по игроку         §f│"));
        tooltip.add(Component.literal("§f│    §7- Время: " +
                com.mendi.russianmoneymod.core.config.ServerConfig.COMMON.handcuffs.pickpocketTimeSeconds.get() + " сек    §f│"));
        tooltip.add(Component.literal("§f│    §7- Шанс: " +
                com.mendi.russianmoneymod.core.config.ServerConfig.COMMON.handcuffs.pickpocketChancePercent.get() + "%       §f│"));
        tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§c§l⚠ ВНИМАНИЕ:"));
        tooltip.add(Component.literal("§c• Отмычка привязана к игроку"));
        tooltip.add(Component.literal("§c• Чужие отмычки не работают"));
        tooltip.add(Component.literal("§c• При неудаче отмычка может сломаться"));
        tooltip.add(Component.literal("§e• ПКМ по пустому месту - активировать"));

        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.contains("rm_valid_lockpick") && tag.getBoolean("rm_valid_lockpick");
    }
}