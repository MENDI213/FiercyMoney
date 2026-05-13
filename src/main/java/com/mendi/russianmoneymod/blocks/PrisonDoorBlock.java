package com.mendi.russianmoneymod.blocks;

import com.mendi.russianmoneymod.jail.JailSystem;
import com.mendi.russianmoneymod.item.ModItems;
import com.mendi.russianmoneymod.wanted.WantedSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;
import java.util.Random;

public class PrisonDoorBlock extends Block {
    private static final Random RANDOM = new Random();
    private static final int LOCKPICK_SUCCESS_CHANCE = 50;

    public PrisonDoorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return net.minecraft.world.ItemInteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (!JailSystem.get(level).isInJail(sp.getUUID())) {
            sp.sendSystemMessage(Component.literal("§c✖ Вы не в тюрьме!"));
            return net.minecraft.world.ItemInteractionResult.FAIL;
        }

        ItemStack heldItem = sp.getItemInHand(hand);

        if (heldItem.getItem() != ModItems.LOCKPICK.get() || !isValidLockpick(heldItem, sp)) {
            sp.sendSystemMessage(Component.literal("§c✖ У вас нет рабочей отмычки!"));
            return net.minecraft.world.ItemInteractionResult.FAIL;
        }

        sp.sendSystemMessage(Component.literal("§6🔨 Попытка взлома двери..."));

        boolean success = RANDOM.nextInt(100) < LOCKPICK_SUCCESS_CHANCE;

        if (success) {
            sp.sendSystemMessage(Component.literal("§a§l✓ ДВЕРЬ ВЗЛОМАНА!"));
            heldItem.shrink(1);

            var jail = JailSystem.get(level);
            BlockPos escapePoint = jail.getEscapePoint();

            if (escapePoint != null) {
                sp.teleportTo(escapePoint.getX() + 0.5, escapePoint.getY() + 1, escapePoint.getZ() + 0.5);
                WantedSystem.get(level).addWanted(sp, sp, 3, "Побег из тюрьмы");
                jail.releasePrisoner(sp.getUUID(), false);
                PrisonWallBlock.addSuccessfulEscape(sp);

                for (int i = 0; i < 30; i++) {
                    ((ServerLevel) level).sendParticles(
                            net.minecraft.core.particles.ParticleTypes.FIREWORK,
                            sp.getX(), sp.getY() + 1, sp.getZ(),
                            1, 0.5, 0.5, 0.5, 0.1
                    );
                }

                sp.level().playSound(null, sp.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.0F);

                for (ServerPlayer p : sp.getServer().getPlayerList().getPlayers()) {
                    p.sendSystemMessage(Component.literal("§c§l⚠ ПОБЕГ ИЗ ТЮРЬМЫ! Игрок §e" + sp.getName().getString() + " §cсовершил побег! §e★★★"));
                }
            } else {
                sp.sendSystemMessage(Component.literal("§c✖ Точка побега не установлена! Сообщите администратору."));
            }
        } else {
            sp.sendSystemMessage(Component.literal("§c✖ Неудачная попытка! Отмычка сломалась."));
            heldItem.shrink(1);

            sp.level().playSound(null, sp.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);

            for (int i = 0; i < 10; i++) {
                ((ServerLevel) level).sendParticles(
                        net.minecraft.core.particles.ParticleTypes.SMOKE,
                        pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                        1, 0.2, 0.2, 0.2, 0.1
                );
            }
        }

        return net.minecraft.world.ItemInteractionResult.SUCCESS;
    }

    private boolean isValidLockpick(ItemStack stack, ServerPlayer player) {
        return com.mendi.russianmoneymod.item.LockpickItem.isValidLockpick(stack, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§c§l🚪 ТЮРЕМНАЯ ДВЕРЬ 🚪"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
        tooltip.add(Component.literal("§f│ §7Взлом двери отмычкой:             §f│"));
        tooltip.add(Component.literal("§f│   §e▪ §fШанс успеха: §a50%           §f│"));
        tooltip.add(Component.literal("§f│   §e▪ §fПри провале: §cотмычка ломается§f│"));
        tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
        tooltip.add(Component.literal("§f│ §a✓ При успехе:                     §f│"));
        tooltip.add(Component.literal("§f│   §7- Телепорт на точку побега      §f│"));
        tooltip.add(Component.literal("§f│   §7- +3 звезды розыска             §f│"));
        tooltip.add(Component.literal("§f│   §7- Освобождение из тюрьмы        §f│"));
        tooltip.add(Component.literal("§f└────────────────────────────────────┘"));

        super.appendHoverText(stack, context, tooltip, flag);
    }
}