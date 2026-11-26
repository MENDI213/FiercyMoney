package com.mendi.russianmoneymod.police.npc;

import com.mendi.russianmoneymod.police.entity.PoliceNPC;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class PoliceNPCRenderer extends MobRenderer<PoliceNPC, VillagerModel<PoliceNPC>> {

    private static final ResourceLocation TEXTURE = 
        ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");

    public PoliceNPCRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(PoliceNPC entity) {
        return TEXTURE;
    }
}