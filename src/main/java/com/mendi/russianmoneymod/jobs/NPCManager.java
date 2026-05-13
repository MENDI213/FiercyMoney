package com.mendi.russianmoneymod.jobs;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class NPCManager {

    @SubscribeEvent
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof Villager npc) {
            if (npc.getTags().contains("russianmoney_loader") || 
                npc.getTags().contains("russianmoney_police_chief")) {
                event.setNewDamage(0);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Villager npc) {
            if (npc.getTags().contains("russianmoney_police_chief") && !npc.level().isClientSide) {
                if (!npc.isInvulnerable()) npc.setInvulnerable(true);
                if (npc.getCustomName() == null || !npc.getCustomName().getString().contains("ПОЛИЦИИ")) {
                    npc.setCustomName(net.minecraft.network.chat.Component.literal("§9§lНАЧАЛЬНИК ПОЛИЦИИ"));
                    npc.setCustomNameVisible(true);
                }
            }
        }
    }

    public static boolean isLoaderNPC(LivingEntity entity) {
        return entity instanceof Villager && entity.getTags().contains("russianmoney_loader");
    }

    public static boolean isPoliceNPC(LivingEntity entity) {
        return entity instanceof Villager && entity.getTags().contains("russianmoney_police_chief");
    }
}