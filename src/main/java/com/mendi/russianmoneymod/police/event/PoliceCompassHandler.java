package com.mendi.russianmoneymod.police.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.police.item.PoliceCompassItem;
import com.mendi.russianmoneymod.wanted.data.WantedSystem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class PoliceCompassHandler {

    private static final Map<UUID, Integer> lastReportedDistance = new HashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity().tickCount % 2 != 0) return;
        if (!(event.getEntity() instanceof ServerPlayer officer)) return;

        ItemStack compass = findTrackingCompass(officer);
        if (compass.isEmpty()) {
            lastReportedDistance.remove(officer.getUUID());
            return;
        }

        UUID targetId = PoliceCompassItem.getTargetUUID(compass);
        if (targetId == null) {
            compass.shrink(1);
            lastReportedDistance.remove(officer.getUUID());
            return;
        }

        ServerPlayer target = officer.getServer().getPlayerList().getPlayer(targetId);
        WantedSystem wanted = WantedSystem.get(officer.level());

        if (target == null || !wanted.isWanted(targetId)) {
            officer.displayClientMessage(
                Component.literal("§c§l⚠ ЦЕЛЬ ПОТЕРЯНА! ⚠"), 
                true
            );
            compass.shrink(1);
            lastReportedDistance.remove(officer.getUUID());
            return;
        }

        double distance = Math.sqrt(officer.distanceToSqr(target));
        int roundedDistance = ((int) Math.round(distance / 10)) * 10;

        Integer lastDistance = lastReportedDistance.get(officer.getUUID());

        if (lastDistance == null || lastDistance != roundedDistance) {
            lastReportedDistance.put(officer.getUUID(), roundedDistance);

            String message;
            if (distance < 50) {
                message = "§a§l⚠ БЛИЗКО! ⚠  §f" + (int)distance + " м";
            } else {
                message = "§fДо цели: §e" + roundedDistance + " м";
            }

            officer.displayClientMessage(
                Component.literal(message), 
                true
            );
        }

        if (distance < 100 && officer.tickCount % 40 == 0) {
            target.displayClientMessage(
                Component.literal("§c§l⚠ ВАС ПРЕСЛЕДУЕТ ПОЛИЦИЯ! ⚠"), 
                true
            );
        }

        if (distance < 30 && officer.tickCount % 10 == 0) {
            target.displayClientMessage(
                Component.literal("§c§l⚠ ПОЛИЦИЯ СОВСЕМ БЛИЗКО! ⚠"), 
                true
            );
        }
    }

    private static ItemStack findTrackingCompass(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof PoliceCompassItem) return stack;
        }
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof PoliceCompassItem) return main;
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof PoliceCompassItem) return off;
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onPlayerLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            lastReportedDistance.remove(player.getUUID());
        }
    }
}