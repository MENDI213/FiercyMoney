package com.mendi.russianmoneymod.jail.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.jail.data.JailSystem;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class JailProtection {

    @SubscribeEvent
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof Player player) {
            var jail = JailSystem.get(player.level());
            if (jail.isInJail(player.getUUID())) {
                event.setNewDamage(0);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Player player) {
            var jail = JailSystem.get(player.level());
            if (jail.isInJail(player.getUUID())) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }
}