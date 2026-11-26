package com.mendi.russianmoneymod.items;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

public class DoshirakItem extends Item {
    
    public DoshirakItem() {
        super(new Item.Properties()
            .stacksTo(64)
            .rarity(Rarity.COMMON)
            .food(new FoodProperties.Builder()
                .nutrition(3)
                .saturationModifier(0.3f)
                .alwaysEdible()
                .build()));
    }
    
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }
    
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }
    
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player player) {
            level.playSound(null, player.blockPosition(),
                SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.0F);
            
            for (int i = 0; i < 8; i++) {
                level.addParticle(
                    ParticleTypes.HEART,
                    player.getX() + (Math.random() - 0.5) * 0.8,
                    player.getY() + 1.2,
                    player.getZ() + (Math.random() - 0.5) * 0.8,
                    0, 0.1, 0
                );
            }
        }
        
        return super.finishUsingItem(stack, level, entity);
    }
    
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, 
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§7🍜 Восстанавливает §a3 §7голода"));
        tooltip.add(Component.literal("§7Быстрый перекус"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§e§lПКМ §7чтобы съесть"));
        
        super.appendHoverText(stack, context, tooltip, flag);
    }
}