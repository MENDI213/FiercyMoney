package com.mendi.russianmoneymod.police.handcuff;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bandit.BanditManager;
import com.mendi.russianmoneymod.blindfold.BlindfoldManager;
import com.mendi.russianmoneymod.police.search.SearchSecurity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.UUID;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public final class HandcuffInteractionHandler {
    private HandcuffInteractionHandler() {}

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer officer)) return;
        if (!(event.getTarget() instanceof ServerPlayer suspect)) return;

        // ===== ЕСЛИ ЦЕЛЬ В МЕШКЕ ИЛИ СВЯЗАНА - НЕ МЕШАЕМ ДРУГИМ СИСТЕМАМ =====
        if (BlindfoldManager.isBlindfolded(suspect) || BanditManager.isTied(suspect)) {
            return;
        }

        // ===== ЕСЛИ В РУКЕ НЕ ПУСТО - НЕ ОБРАБАТЫВАЕМ =====
        if (!officer.getMainHandItem().isEmpty()) {
            return;
        }

        // ===== ПРОВЕРКА ЧТО ИГРОК В НАРУЧНИКАХ =====
        if (!HandcuffManager.isCuffed(suspect)) {
            // Молча игнорируем, чтобы обычный игрок не видел сообщение
            return;
        }

        // ===== ПРОВЕРКА ПРАВ ДЛЯ ВЕДЕНИЯ =====
        String error = SearchSecurity.validateLead(officer, suspect);
        if (error != null) {
            officer.displayClientMessage(Component.literal(error), true);
            event.setCanceled(true);
            return;
        }

        // ===== ПЕРЕКЛЮЧАЕМ ВЕДЕНИЕ =====
        if (HandcuffManager.isFollowing(suspect)) {
            HandcuffManager.stopFollowing(officer, suspect);
            officer.displayClientMessage(
                Component.literal("§7Вы перестали вести §e" + suspect.getName().getString()),
                true
            );
        } else {
            HandcuffManager.startFollowing(officer, suspect);
        }
        event.setCanceled(true);
    }
}