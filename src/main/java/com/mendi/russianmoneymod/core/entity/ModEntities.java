package com.mendi.russianmoneymod.core.entity;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.police.entity.PoliceNPC;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = 
        DeferredRegister.create(Registries.ENTITY_TYPE, RussianMoneyMod.MODID);

    public static final Supplier<EntityType<PoliceNPC>> POLICE_NPC = ENTITIES.register("police_npc",
        () -> EntityType.Builder.<PoliceNPC>of(PoliceNPC::new, MobCategory.MISC)
            .sized(0.6f, 1.8f)
            .setTrackingRange(64)
            .setUpdateInterval(1)
            .build("police_npc"));

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(POLICE_NPC.get(), PoliceNPC.createAttributes().build());
        RussianMoneyMod.LOGGER.info("Зарегистрированы атрибуты для PoliceNPC");
    }
}