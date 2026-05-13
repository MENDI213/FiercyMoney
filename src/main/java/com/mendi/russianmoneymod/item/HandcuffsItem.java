package com.mendi.russianmoneymod.item;

import com.mendi.russianmoneymod.police.HandcuffManager;
import com.mendi.russianmoneymod.util.ItemNbtHelper;

import net.minecraft.core.component.DataComponents;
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
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class HandcuffsItem extends Item {
    
    private static final String BOUND_PLAYER_TAG = "BoundPlayer";
    private static final String BOUND_PLAYER_NAME = "BoundPlayerName";
    
    public HandcuffsItem(Properties properties) {
        super(properties);
    }
    
    private boolean isBoundTo(ItemStack stack, UUID playerId) {
        UUID bound = getBoundPlayer(stack);
        return bound != null && bound.equals(playerId);
    }
    
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, 
                                                  LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        
        if (!(player instanceof ServerPlayer officer)) return InteractionResult.PASS;
        if (!(target instanceof ServerPlayer suspect)) return InteractionResult.PASS;
        
        if (!com.mendi.russianmoneymod.police.PoliceNPC.isOnDuty(officer)) {
            officer.sendSystemMessage(Component.literal("§c✖ Вы должны быть на смене!"));
            return InteractionResult.FAIL;
        }
        
        if (com.mendi.russianmoneymod.jail.JailSystem.get(officer.level()).isInJail(suspect.getUUID())) {
            officer.sendSystemMessage(Component.literal("§c✖ Нельзя надеть наручники на заключенного!"));
            return InteractionResult.FAIL;
        }
        
        if (officer.distanceTo(suspect) > 3.0) {
            officer.sendSystemMessage(Component.literal("§c✖ Слишком далеко!"));
            return InteractionResult.FAIL;
        }
        
        if (hasBoundPlayer(stack)) {
            if (isBoundTo(stack, suspect.getUUID())) {
                HandcuffManager.releaseSuspect(suspect);
                clearBoundPlayer(stack);
                
                officer.level().playSound(null, officer.blockPosition(),
                    net.minecraft.sounds.SoundEvents.CHAIN_BREAK,
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                
                officer.sendSystemMessage(Component.literal("§a✓ Наручники сняты с §e" + suspect.getName().getString()));
                suspect.sendSystemMessage(Component.literal("§a✓ С вас сняли наручники"));
                
                officer.displayClientMessage(Component.literal("§a✓ Наручники сняты"), true);
                suspect.displayClientMessage(Component.literal("§a✓ Вы свободны"), true);
                
                return InteractionResult.SUCCESS;
            } else {
                officer.sendSystemMessage(Component.literal("§c✖ Эти наручники надеты на другого!"));
                officer.displayClientMessage(Component.literal("§c✖ Наручники надеты на другого"), true);
                return InteractionResult.FAIL;
            }
        }
        
        if (HandcuffManager.isCuffed(suspect)) {
            officer.sendSystemMessage(Component.literal("§c✖ Игрок уже в наручниках!"));
            officer.displayClientMessage(Component.literal("§c✖ Игрок уже в наручниках"), true);
            return InteractionResult.FAIL;
        }
        
        setBoundPlayer(stack, suspect);
        HandcuffManager.cuffSuspect(officer, suspect);
        
        officer.level().playSound(null, officer.blockPosition(),
            net.minecraft.sounds.SoundEvents.CHAIN_BREAK,
            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        
        officer.displayClientMessage(
            Component.literal("§a✓ Наручники надеты на §e" + suspect.getName().getString()), true);
        
        return InteractionResult.SUCCESS;
    }
    
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        
        if (!level.isClientSide && player instanceof ServerPlayer officer) {
            if (hasBoundPlayer(stack)) {
                String name = getBoundPlayerName(stack);
                if (name != null) {
                    player.displayClientMessage(
                        Component.literal("§7Наручники надеты на: §e" + name), true);
                }
            }
        }
        
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, 
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§7Полицейское снаряжение"));
        tooltip.add(Component.literal(""));
        
        if (hasBoundPlayer(stack)) {
            String name = getBoundPlayerName(stack);
            tooltip.add(Component.literal("§c§l⚠ НАДЕТЫ ⚠"));
            tooltip.add(Component.literal("§7На: §e" + (name != null ? name : "Неизвестно")));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§eПКМ по игроку§7 - снять"));
        } else {
            tooltip.add(Component.literal("§a✓ Свободны"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§eПКМ по игроку§7 - надеть"));
        }
        tooltip.add(Component.literal("§7(только на смене)"));
        
        super.appendHoverText(stack, context, tooltip, flag);
    }
    
    @Override
    public boolean isFoil(ItemStack stack) {
        return hasBoundPlayer(stack);
    }
    
    // ===== НОВАЯ РАБОТА С NBT =====
    
    private static CompoundTag getTag(ItemStack stack) {
        return ItemNbtHelper.getTag(stack);
    }
    
    private static void saveTag(ItemStack stack, CompoundTag tag) {
        ItemNbtHelper.saveTag(stack, tag);
    }
    
    public static void setBoundPlayer(ItemStack stack, ServerPlayer suspect) {
        CompoundTag tag = getTag(stack);
        tag.putUUID(BOUND_PLAYER_TAG, suspect.getUUID());
        tag.putString(BOUND_PLAYER_NAME, suspect.getName().getString());
        saveTag(stack, tag);
    }
    
    public static boolean hasBoundPlayer(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag.contains(BOUND_PLAYER_TAG);
    }
    
    public static UUID getBoundPlayer(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        if (tag.contains(BOUND_PLAYER_TAG)) {
            return tag.getUUID(BOUND_PLAYER_TAG);
        }
        return null;
    }
    
    public static String getBoundPlayerName(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag.contains(BOUND_PLAYER_NAME) ? tag.getString(BOUND_PLAYER_NAME) : null;
    }
    
    public static void clearBoundPlayer(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        tag.remove(BOUND_PLAYER_TAG);
        tag.remove(BOUND_PLAYER_NAME);
        saveTag(stack, tag);
    }
}