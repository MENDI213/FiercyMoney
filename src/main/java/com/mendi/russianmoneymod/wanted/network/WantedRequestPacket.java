package com.mendi.russianmoneymod.wanted.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.wanted.data.WantedSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record WantedRequestPacket() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WantedRequestPacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "wanted_request"));

    public static final StreamCodec<FriendlyByteBuf, WantedRequestPacket> STREAM_CODEC =
        StreamCodec.unit(new WantedRequestPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(final WantedRequestPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player != null) {
                int level = 0;
                var wanted = WantedSystem.get(player.level()).getWanted(player.getUUID());
                if (wanted != null) {
                    level = wanted.level.getLevel();
                }
                PacketDistributor.sendToPlayer(player, new WantedSyncPacket(level));
            }
        });
    }
}