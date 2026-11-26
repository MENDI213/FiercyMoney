package com.mendi.russianmoneymod.jobs.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.jobs.block.MiningSpotBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class MinerBreakHandler {

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getState().getBlock() instanceof MiningSpotBlock)) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;

        // Блокируем ломание без активной смены
        if (!MinerJob.isOnShift(player)) {
            event.setCanceled(true);
            player.displayClientMessage(
                Component.literal("§c✖ Начните смену шахтёра у §fБригадира шахтёров§c!"), true
            );
        }
        // Если смена активна — НЕ отменяем событие.
        // Всё остальное (дроп, начисление денег, respawn блока) обрабатывает
        // MiningSpotBlock.playerDestroy
    }
}