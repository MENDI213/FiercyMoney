package com.mendi.russianmoneymod.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = RussianMoneyMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public class PacketHandler {
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(BalanceSyncPacket.TYPE, BalanceSyncPacket.STREAM_CODEC, BalanceSyncPacket::handle);
        registrar.playToServer(ATMOperationPacket.TYPE, ATMOperationPacket.STREAM_CODEC, ATMOperationPacket::handle);
        registrar.playToClient(WantedSyncPacket.TYPE, WantedSyncPacket.STREAM_CODEC, WantedSyncPacket::handle);
        registrar.playToServer(WantedRequestPacket.TYPE, WantedRequestPacket.STREAM_CODEC, WantedRequestPacket::handle);
        registrar.playToServer(AdventCalendarOpenPacket.TYPE, AdventCalendarOpenPacket.STREAM_CODEC, AdventCalendarOpenPacket::handle);
        registrar.playToClient(AdventCalendarSyncPacket.TYPE, AdventCalendarSyncPacket.STREAM_CODEC, AdventCalendarSyncPacket::handle);
        registrar.playToClient(OpenAdventScreenPacket.TYPE, OpenAdventScreenPacket.STREAM_CODEC, OpenAdventScreenPacket::handle);
    }
}