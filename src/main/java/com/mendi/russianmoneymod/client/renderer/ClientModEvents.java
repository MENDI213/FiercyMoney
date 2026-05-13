package com.mendi.russianmoneymod.client.renderer;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.entity.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.POLICE_NPC.get(), PoliceNPCRenderer::new);
        RussianMoneyMod.LOGGER.info("Зарегистрирован рендер для PoliceNPC");
    }
}