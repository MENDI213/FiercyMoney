package com.mendi.russianmoneymod.core.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class BlockRemoverItem extends Item {

    public BlockRemoverItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        
        Player player = context.getPlayer();
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;

        // Проверка прав (OP 2+)
        if (!serverPlayer.hasPermissions(2)) {
            serverPlayer.sendSystemMessage(Component.literal("§c✖ У вас нет прав на использование этого предмета!"));
            return InteractionResult.FAIL;
        }

        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        
        // Не даём удалять базовые блоки (защита от случайного удаления важных блоков)
        Block block = state.getBlock();
        if (block == Blocks.BEDROCK || block == Blocks.END_PORTAL_FRAME || 
            block == Blocks.END_PORTAL || block == Blocks.NETHER_PORTAL) {
            serverPlayer.sendSystemMessage(Component.literal("§c✖ Нельзя удалить этот блок!"));
            return InteractionResult.FAIL;
        }

        // Сохраняем имя блока
        String blockName = state.getBlock().getName().getString();
        
        // Удаляем блок
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        
        // Эффекты
        if (level instanceof ServerLevel serverLevel) {
            for (int i = 0; i < 30; i++) {
                serverLevel.sendParticles(
                        ParticleTypes.POOF,
                        pos.getX() + 0.5 + (Math.random() - 0.5) * 1.5,
                        pos.getY() + 0.5 + Math.random() * 1.5,
                        pos.getZ() + 0.5 + (Math.random() - 0.5) * 1.5,
                        1, 0, 0.1, 0, 0.1
                );
            }
        }
        
        level.playSound(null, pos,
                SoundEvents.FIRE_EXTINGUISH,
                SoundSource.PLAYERS, 1.0F, 1.0F);

        serverPlayer.sendSystemMessage(Component.literal("§a✓ Блок §e" + blockName + " §aудалён!"));

        // Уменьшаем количество предметов (если не креатив)
        if (!player.isCreative()) {
            context.getItemInHand().shrink(1);
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§6§l🧱 УДАЛИТЕЛЬ БЛОКОВ"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
        tooltip.add(Component.literal("§f│ §7Использование:                     §f│"));
        tooltip.add(Component.literal("§f│ §e1. §fВозьмите предмет в руку       §f│"));
        tooltip.add(Component.literal("§f│ §e2. §fНажмите ПКМ по блоку           §f│"));
        tooltip.add(Component.literal("§f│ §e3. §fБлок будет удалён              §f│"));
        tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
        tooltip.add(Component.literal("§f│ §c§l⚠ ВНИМАНИЕ:                       §f│"));
        tooltip.add(Component.literal("§f│ §c• Удаляет ЛЮБЫЕ блоки              §f│"));
        tooltip.add(Component.literal("§f│ §c• Требуются права OP 2+           §f│"));
        tooltip.add(Component.literal("§f│ §c• Необратимое действие            §f│"));
        tooltip.add(Component.literal("§f│ §c• Бедрок и порталы защищены       §f│"));
        tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}