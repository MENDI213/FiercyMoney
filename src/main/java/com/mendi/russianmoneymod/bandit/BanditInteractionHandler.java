package com.mendi.russianmoneymod.bandit;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.UUID;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public final class BanditInteractionHandler {
    private BanditInteractionHandler() {}

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getTarget() instanceof ServerPlayer target)) return;

        ItemStack held = player.getMainHandItem();

        if (held.is(Items.SHEARS)) {
            if (BanditManager.isTied(target)) {
                BanditManager.startScissorsUntie(player, target);
                event.setCanceled(true);
            }
            return;
        }

        if (!held.isEmpty()) return;
        if (!BanditManager.isTied(target)) return;

        UUID owner = BanditManager.getTyingBandit(target);
        if (owner == null || !owner.equals(player.getUUID())) {
            player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("message.bandit.following_denied"),
                    true
            );
            event.setCanceled(true);
            return;
        }

        if (BanditManager.isFollowing(target)) {
            BanditManager.stopLeading(player, target);
        } else {
            BanditManager.startLeading(player, target);
        }
        event.setCanceled(true);
    }
}