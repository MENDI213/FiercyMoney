package com.mendi.russianmoneymod.blindfold;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.items.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public final class BlindfoldInteractionHandler {
    private BlindfoldInteractionHandler() {}

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getTarget() instanceof ServerPlayer target)) return;

        ItemStack held = player.getMainHandItem();

        if (held.is(ModItems.BANDIT_BAG.get())) {
            if (BlindfoldManager.equip(player, target)) {
                if (!player.isCreative()) held.shrink(1);
                event.setCanceled(true);
            }
            return;
        }

        // ===== ИЗМЕНЕНО: сначала проверяем, что цель в мешке =====
        if (held.isEmpty() && BlindfoldManager.isBlindfolded(target)) {
            BlindfoldManager.startRemoval(player, target);
            event.setCanceled(true);
        }
        // Если цель не в мешке — просто игнорируем, чтобы не конфликтовать с другими системами
    }
}