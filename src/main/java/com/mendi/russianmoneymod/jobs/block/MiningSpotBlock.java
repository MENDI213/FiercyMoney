package com.mendi.russianmoneymod.jobs.block;

import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.jobs.item.MinedResourceItem;
import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.jobs.event.MinerJob;
import com.mendi.russianmoneymod.jobs.data.MiningTracker;
import com.mendi.russianmoneymod.core.event.PayDayScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.entity.BlockEntity;

public class MiningSpotBlock extends Block {

    public enum OreType { IRON, GOLD, DIAMOND }

    private final OreType oreType;

    public MiningSpotBlock(OreType oreType) {
        super(Properties.of()
                .mapColor(switch (oreType) {
                    case IRON    -> MapColor.RAW_IRON;
                    case GOLD    -> MapColor.GOLD;
                    case DIAMOND -> MapColor.DIAMOND;
                })
                .sound(SoundType.STONE)
                .strength(0.5f)
                .noOcclusion());
        this.oreType = oreType;
    }

    public OreType getOreType() {
        return oreType;
    }

    /** Цена одной руды из конфига. */
    public int getOrePrice() {
        return switch (oreType) {
            case IRON    -> ServerConfig.COMMON.miner.ironPrice.get();
            case GOLD    -> ServerConfig.COMMON.miner.goldPrice.get();
            case DIAMOND -> ServerConfig.COMMON.miner.diamondPrice.get();
        };
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                            @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (level.isClientSide) return;

        if (player instanceof ServerPlayer sp) {
            ItemStack drop = switch (oreType) {
                case IRON    -> new ItemStack(ModItems.MINED_IRON.get());
                case GOLD    -> new ItemStack(ModItems.MINED_GOLD.get());
                case DIAMOND -> new ItemStack(ModItems.MINED_DIAMOND.get());
            };

            String resourceName = switch (oreType) {
                case IRON    -> "§7Железо";
                case GOLD    -> "§eЗолото";
                case DIAMOND -> "§bАлмаз";
            };

            // Выдаём руду в инвентарь
            if (!sp.getInventory().add(drop)) {
                sp.drop(drop, false);
            }

            // Начисляем виртуальный заработок (для отображения)
            int price = getOrePrice();
            MinerJob.addEarnings(sp, price);
            int totalEarned = sp.getPersistentData().getInt(MinerJob.EARNED_TAG);

            // Показываем в action bar (сверху инвентаря)
            sp.displayClientMessage(
                Component.literal("§r+" + price + "₽ (" + resourceName + ") §7| Всего: §a" + totalEarned + "₽"),
                true
            );

            level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.5f, 1.2f);
        }

        level.removeBlock(pos, false);
        MiningTracker.get(level).scheduleRespawn(pos, level.getGameTime(), oreType);
    }

    private String getOreTypeName() {
        return switch (oreType) {
            case IRON    -> "§7Железо";
            case GOLD    -> "§eЗолото";
            case DIAMOND -> "§bАлмаз";
        };
    }
}