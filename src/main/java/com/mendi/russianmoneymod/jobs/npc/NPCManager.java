package com.mendi.russianmoneymod.jobs.npc;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class NPCManager {

    // ===== ЗАЩИТА ОТ УРОНА =====
    @SubscribeEvent
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof Villager npc) {
            if (npc.getTags().contains("russianmoney_npc")) {
                event.setNewDamage(0);
            }
        }
    }

    // ===== ЗАЩИТА ОТ ОТБРАСЫВАНИЯ (толкания) =====
    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof Villager npc) {
            if (npc.getTags().contains("russianmoney_npc")) {
                event.setCanceled(true);
            }
        }
    }

    // ===== ДОПОЛНИТЕЛЬНАЯ ЗАЩИТА: восстановление здоровья =====
    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Villager npc) {
            if (npc.getTags().contains("russianmoney_npc")) {
                npc.setHealth(npc.getMaxHealth());
            }
        }
    }

    // ===== ЗАЩИТА ОТ ДВИЖЕНИЯ (фиксация позиции) =====
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Villager npc) {
            if (npc.getTags().contains("russianmoney_npc")) {
                // Фиксируем позицию, чтобы NPC не двигался
                npc.setDeltaMovement(0, 0, 0);
                npc.setNoGravity(true);
                // Если NPC не стоит на месте - телепортируем обратно
                if (npc.xOld != npc.getX() || npc.zOld != npc.getZ()) {
                    npc.teleportTo(npc.xOld, npc.getY(), npc.zOld);
                }
            }
        }
    }

    public static boolean isLoaderNPC(LivingEntity entity) {
        return entity instanceof Villager && entity.getTags().contains("russianmoney_loader");
    }

    public static boolean isBusNPC(LivingEntity entity) {
        return entity instanceof Villager && entity.getTags().contains("russianmoney_bus");
    }

    public static boolean isFarmNPC(LivingEntity entity) {
        return entity instanceof Villager && entity.getTags().contains("russianmoney_farm");
    }

    public static boolean isPoliceNPC(LivingEntity entity) {
        return entity instanceof Villager && entity.getTags().contains("russianmoney_police_chief");
    }
    public static boolean isTaxiNPC(LivingEntity entity) {
        return entity instanceof Villager && entity.getTags().contains("russianmoney_taxi");
    }
}