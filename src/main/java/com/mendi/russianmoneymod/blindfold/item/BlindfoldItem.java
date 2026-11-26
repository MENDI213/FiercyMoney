package com.mendi.russianmoneymod.blindfold.item;

import com.mendi.russianmoneymod.blindfold.BlindfoldManager;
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

public class BlindfoldItem extends Item {
    public BlindfoldItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                  LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer owner)) return InteractionResult.PASS;
        if (!(target instanceof ServerPlayer victim)) return InteractionResult.PASS;

        if (BlindfoldManager.equip(owner, victim)) {
            if (!owner.isCreative()) stack.shrink(1);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.blindfold.equip"));
        tooltip.add(Component.translatable("tooltip.blindfold.remove"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
