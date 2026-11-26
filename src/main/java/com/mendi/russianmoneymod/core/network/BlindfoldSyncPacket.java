package com.mendi.russianmoneymod.core.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BlindfoldSyncPacket(boolean blinded) implements CustomPacketPayload {
    public static final Type<BlindfoldSyncPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "blindfold_sync"));

    public static final StreamCodec<FriendlyByteBuf, BlindfoldSyncPacket> STREAM_CODEC =
            StreamCodec.of(
                    (buf, packet) -> buf.writeBoolean(packet.blinded()),
                    buf -> new BlindfoldSyncPacket(buf.readBoolean())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BlindfoldSyncPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                com.mendi.russianmoneymod.blindfold.client.BlindfoldClientState.setBlinded(packet.blinded());
            }
        });
    }
}
