package com.mendi.russianmoneymod.jail.block;

import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.jail.data.JailSystem;
import com.mendi.russianmoneymod.wanted.data.WantedSystem;
import com.mendi.russianmoneymod.notification.NotificationSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Random;

public class PrisonDoorBlock extends DoorBlock {
    private static final Random RANDOM = new Random();
    private static final int LOCKPICK_SUCCESS_CHANCE = 50;

    // Формы для рендеринга (стандартные для дверей)
    protected static final VoxelShape SOUTH_AABB = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 3.0D);
    protected static final VoxelShape NORTH_AABB = Block.box(0.0D, 0.0D, 13.0D, 16.0D, 16.0D, 16.0D);
    protected static final VoxelShape WEST_AABB = Block.box(13.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    protected static final VoxelShape EAST_AABB = Block.box(0.0D, 0.0D, 0.0D, 3.0D, 16.0D, 16.0D);

    public PrisonDoorBlock(Properties properties) {
        super(BlockSetType.IRON, properties);
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(OPEN, false)
            .setValue(HINGE, DoorHingeSide.LEFT)
            .setValue(POWERED, false)
            .setValue(HALF, DoubleBlockHalf.LOWER)
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, HINGE, POWERED, HALF);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        
        if (pos.getY() >= level.getMaxBuildHeight() - 1) {
            return null;
        }
        
        Direction direction = context.getHorizontalDirection().getOpposite();
        DoorHingeSide hinge = this.getHinge(context);
        
        return this.defaultBlockState()
            .setValue(FACING, direction)
            .setValue(HINGE, hinge)
            .setValue(HALF, DoubleBlockHalf.LOWER);
    }

    private DoorHingeSide getHinge(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        Direction direction = context.getHorizontalDirection().getOpposite();
        
        BlockPos leftPos = pos.relative(direction.getCounterClockWise());
        BlockState leftState = level.getBlockState(leftPos);
        BlockPos rightPos = pos.relative(direction.getClockWise());
        BlockState rightState = level.getBlockState(rightPos);
        
        boolean leftIsDoor = leftState.getBlock() instanceof DoorBlock;
        boolean rightIsDoor = rightState.getBlock() instanceof DoorBlock;
        
        if (leftIsDoor && !rightIsDoor) {
            return DoorHingeSide.RIGHT;
        } else if (!leftIsDoor && rightIsDoor) {
            return DoorHingeSide.LEFT;
        } else {
            boolean leftSolid = leftState.isSolid();
            boolean rightSolid = rightState.isSolid();
            
            if (leftSolid && !rightSolid) {
                return DoorHingeSide.RIGHT;
            } else if (!leftSolid && rightSolid) {
                return DoorHingeSide.LEFT;
            }
            
            return DoorHingeSide.LEFT;
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction direction = state.getValue(FACING);
        boolean open = state.getValue(OPEN);
        
        if (open) {
            return switch (direction) {
                case NORTH -> EAST_AABB;
                case SOUTH -> WEST_AABB;
                case WEST -> NORTH_AABB;
                case EAST -> SOUTH_AABB;
                default -> SOUTH_AABB;
            };
        }
        
        return switch (direction) {
            case NORTH -> NORTH_AABB;
            case SOUTH -> SOUTH_AABB;
            case WEST -> WEST_AABB;
            case EAST -> EAST_AABB;
            default -> SOUTH_AABB;
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        
        if (!(player instanceof ServerPlayer sp)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // Проверяем, что игрок в тюрьме
        if (!JailSystem.get(level).isInJail(sp.getUUID())) {
            sp.sendSystemMessage(Component.literal("§c✖ Вы не в тюрьме!"));
            return ItemInteractionResult.FAIL;
        }

        ItemStack heldItem = sp.getItemInHand(hand);
        BlockPos doorPos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();

        // Проверка на отмычку
        if (heldItem.getItem() == ModItems.LOCKPICK.get() && isValidLockpick(heldItem, sp)) {
            return tryLockpick(sp, level, state, doorPos, heldItem);
        }

        // Обычное открытие/закрытие двери запрещено
        sp.sendSystemMessage(Component.literal("§c✖ Дверь заперта! Используйте отмычку."));
        return ItemInteractionResult.FAIL;
    }

    private ItemInteractionResult tryLockpick(ServerPlayer player, Level level, BlockState state, BlockPos pos, ItemStack lockpick) {
        player.sendSystemMessage(Component.literal("§6🔨 Попытка взлома двери..."));

        boolean success = RANDOM.nextInt(100) < LOCKPICK_SUCCESS_CHANCE;

        if (success) {
            // Открываем дверь
            BlockState newState = state.cycle(OPEN);
            level.setBlock(pos, newState, 3);
            
            // Если это верхняя половина - открываем и нижнюю тоже
            if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
                BlockPos lowerPos = pos.below();
                BlockState lowerState = level.getBlockState(lowerPos);
                if (lowerState.getBlock() instanceof DoorBlock) {
                    level.setBlock(lowerPos, lowerState.cycle(OPEN), 3);
                }
            } else {
                BlockPos upperPos = pos.above();
                BlockState upperState = level.getBlockState(upperPos);
                if (upperState.getBlock() instanceof DoorBlock) {
                    level.setBlock(upperPos, upperState.cycle(OPEN), 3);
                }
            }

            // Звук открытия
            level.playSound(null, pos, 
                SoundEvents.IRON_DOOR_OPEN, 
                SoundSource.BLOCKS, 1.0F, 1.0F);

            player.sendSystemMessage(Component.literal("§a§l✓ ДВЕРЬ ВЗЛОМАНА!"));
            lockpick.shrink(1);

            // Побег из тюрьмы
            var jail = JailSystem.get(level);
            BlockPos escapePoint = jail.getEscapePoint();

            if (escapePoint != null) {
                player.teleportTo(escapePoint.getX() + 0.5, escapePoint.getY() + 1, escapePoint.getZ() + 0.5);
                WantedSystem.get(level).addWanted(player, player, 3, "Побег из тюрьмы");
                jail.releasePrisoner(player.getUUID(), false);
                PrisonWallBlock.addSuccessfulEscape(player);

                // УВЕДОМЛЕНИЕ О ПОБЕГЕ
                NotificationSystem.notifyEscape(player);

                // Эффекты побега
                for (int i = 0; i < 30; i++) {
                    ((ServerLevel) level).sendParticles(
                        net.minecraft.core.particles.ParticleTypes.FIREWORK,
                        player.getX(), player.getY() + 1, player.getZ(),
                        1, 0.5, 0.5, 0.5, 0.1
                    );
                }

                level.playSound(null, player.blockPosition(), 
                    SoundEvents.FIREWORK_ROCKET_LAUNCH, 
                    SoundSource.PLAYERS, 1.0F, 1.0F);

                for (ServerPlayer p : player.getServer().getPlayerList().getPlayers()) {
                    if (!p.equals(player)) {
                        p.sendSystemMessage(Component.literal("§c§l⚠ ПОБЕГ ИЗ ТЮРЬМЫ! Игрок §e" + 
                            player.getName().getString() + " §cсовершил побег! §e★★★"));
                    }
                }
            } else {
                player.sendSystemMessage(Component.literal("§c✖ Точка побега не установлена! Сообщите администратору."));
            }

            return ItemInteractionResult.SUCCESS;
        } else {
            // Неудачная попытка
            player.sendSystemMessage(Component.literal("§c✖ Неудачная попытка! Отмычка сломалась."));
            lockpick.shrink(1);

            level.playSound(null, player.blockPosition(), 
                SoundEvents.ITEM_BREAK, 
                SoundSource.PLAYERS, 1.0F, 1.0F);

            for (int i = 0; i < 10; i++) {
                ((ServerLevel) level).sendParticles(
                    net.minecraft.core.particles.ParticleTypes.SMOKE,
                    pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                    1, 0.2, 0.2, 0.2, 0.1
                );
            }

            return ItemInteractionResult.FAIL;
        }
    }

    // Метод для проверки валидности отмычки
    private boolean isValidLockpick(ItemStack stack, ServerPlayer player) {
        return com.mendi.russianmoneymod.jail.item.LockpickItem.isValidLockpick(stack, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, 
                                List<Component> tooltip, TooltipFlag flag) {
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