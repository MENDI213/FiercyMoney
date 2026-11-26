package com.mendi.russianmoneymod.jobs.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.jobs.item.MinedResourceItem;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class MinerJob {

    public static final String HAS_JOB_TAG = "rm_has_miner_job";
    public static final String EARNED_TAG = "rm_miner_earned";   // потенциальный заработок (для отображения)
    public static final String BLOCKS_TAG = "rm_miner_blocks";

    @SubscribeEvent
    public static void onNpcInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager npc)) return;
        if (!npc.getTags().contains("russianmoney_miner")) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        var data = player.getPersistentData();

        if (data.getBoolean(HAS_JOB_TAG)) {
            // ЗАВЕРШЕНИЕ СМЕНЫ - продаём всю руду из инвентаря
            int blocks = data.getInt(BLOCKS_TAG);
            int totalEarned = 0;

            // Проходим по всему инвентарю и собираем руду
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.isEmpty()) continue;
                if (stack.getItem() instanceof MinedResourceItem minedItem) {
                    int price = minedItem.getSellPrice();
                    totalEarned += price * stack.getCount();
                    stack.setCount(0); // удаляем руду
                }
            }

            // Сбрасываем смену
            data.putBoolean(HAS_JOB_TAG, false);
            data.putInt(EARNED_TAG, 0);
            data.putInt(BLOCKS_TAG, 0);

            if (totalEarned > 0) {
                EconomyUtils.depositToBank(player, totalEarned);
                player.sendSystemMessage(Component.literal(
                    "§e✦ §lСмена шахтёра завершена!\n" +
                    "§7   Добыто блоков: §f" + blocks + "\n" +
                    "§7   Продажа руды: §a" + totalEarned + "₽\n" +
                    "§7   §lДеньги зачислены на счёт: §6" + totalEarned + "₽"
                ));
            } else {
                player.sendSystemMessage(Component.literal("§7Смена завершена. У вас нет руды для продажи."));
            }

            player.level().playSound(null, player.blockPosition(),
                SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1f, 1f);

        } else {
            // НАЧАЛО СМЕНЫ
            data.putBoolean(HAS_JOB_TAG, true);
            data.putInt(EARNED_TAG, 0);
            data.putInt(BLOCKS_TAG, 0);

            player.sendSystemMessage(Component.literal(
                "§a✦ §lСмена шахтёра начата!\n" +
                "§7   Ломайте блоки в шахте, руда будет складываться в инвентарь.\n" +
                "§7   Вернитесь к бригадиру, чтобы продать руду и завершить смену."
            ));
            player.level().playSound(null, player.blockPosition(),
                SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1f, 1f);
        }
    }

    /** Начисляет виртуальный заработок для отображения (без реальных денег) */
    public static void addEarnings(ServerPlayer player, int amount) {
        var data = player.getPersistentData();
        int current = data.getInt(EARNED_TAG);
        int blocks = data.getInt(BLOCKS_TAG) + 1;
        data.putInt(EARNED_TAG, current + amount);
        data.putInt(BLOCKS_TAG, blocks);
    }

    public static boolean isOnShift(ServerPlayer player) {
        return player.getPersistentData().getBoolean(HAS_JOB_TAG);
    }
}