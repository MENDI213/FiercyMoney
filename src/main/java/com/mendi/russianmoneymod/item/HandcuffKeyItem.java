package com.mendi.russianmoneymod.item;

import com.mendi.russianmoneymod.police.HandcuffManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class HandcuffKeyItem extends Item {
    
    public HandcuffKeyItem(Properties properties) {
        super(properties);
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
        
        if (officer.distanceTo(suspect) > 3.0) {
            officer.sendSystemMessage(Component.literal("§c✖ Слишком далеко!"));
            return InteractionResult.FAIL;
        }
        
        if (HandcuffManager.isCuffed(suspect)) {
            HandcuffManager.releaseSuspect(suspect);
            officer.sendSystemMessage(Component.literal("§a✓ Наручники сняты ключом"));
            suspect.sendSystemMessage(Component.literal("§a✓ С вас сняли наручники"));
            
            if (Math.random() < 0.2) {
                stack.shrink(1);
                officer.sendSystemMessage(Component.literal("§c⚠ Ключ сломался!"));
            }
            
            return InteractionResult.SUCCESS;
        }
        
        return InteractionResult.PASS;
    }
    
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, 
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§7Ключ от наручников"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§eПКМ по игроку§7 - снять наручники"));
        tooltip.add(Component.literal("§8(20% шанс поломки)"));
        
        super.appendHoverText(stack, context, tooltip, flag);
    }
}