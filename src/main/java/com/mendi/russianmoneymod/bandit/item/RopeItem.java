package com.mendi.russianmoneymod.bandit.item;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bandit.BanditManager;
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

public class RopeItem extends Item {

    public RopeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                  LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer bandit)) return InteractionResult.PASS;
        if (!(target instanceof ServerPlayer victim)) return InteractionResult.PASS;

        if (bandit.distanceTo(victim) > 3.0) {
            bandit.sendSystemMessage(Component.literal("§c✖ Слишком далеко!"));
            return InteractionResult.FAIL;
        }

        if (bandit.equals(victim)) {
            bandit.sendSystemMessage(Component.literal("§c✖ Нельзя связать самого себя!"));
            return InteractionResult.FAIL;
        }

        // Верёвка не используется для мгновенного развязывания.
        // Развязать можно только ножницами за 5 секунд или админской командой.
        if (BanditManager.isTied(victim)) {
            bandit.sendSystemMessage(Component.literal("§c✖ Игрок уже связан! Для освобождения используйте ножницы (5 сек.) или админскую команду."));
            return InteractionResult.FAIL;
        }

        // Связываем
        BanditManager.tiePlayer(bandit, victim);
        if (!player.isCreative()) stack.shrink(1);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§c§l🪢 ВЕРЁВКА БАНДИТА"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
        tooltip.add(Component.literal("§f│ §7Как использовать:                 §f│"));
        tooltip.add(Component.literal("§f│ §e1. §fНайдите игрока                §f│"));
        tooltip.add(Component.literal("§f│ §e2. §fНажмите ПКМ по игроку         §f│"));
        tooltip.add(Component.literal("§f│    §7- Связать игрока               §f│"));
        tooltip.add(Component.literal("§f│ §e3. §fПКМ по связанному игроку      §f│"));
        tooltip.add(Component.literal("§f│    §7- Развязать (если вы связали)  §f│"));
        tooltip.add(Component.literal("§f│ §e4. §fОсвобождение жертвой:         §f│"));
        tooltip.add(Component.literal("§f│    §7ПКМ по воздуху (15 сек, 7%)    §f│"));
        tooltip.add(Component.literal("§f│ §e5. §fОсвобождение ножницами:       §f│"));
        tooltip.add(Component.literal("§f│    §7ПКМ ножницами по связанному     §f│"));
        tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§c⚠ Связанный игрок не может:"));
        tooltip.add(Component.literal("§c• Быстро двигаться"));
        tooltip.add(Component.literal("§c• Прыгать"));
        tooltip.add(Component.literal("§c• Использовать предметы"));
        tooltip.add(Component.literal("§c• Атаковать"));

        super.appendHoverText(stack, context, tooltip, flag);
    }
}