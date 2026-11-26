package com.mendi.russianmoneymod.wanted.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.wanted.gui.WantedHudOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record WantedSyncPacket(int wantedLevel) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WantedSyncPacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "wanted_sync"));

    public static final StreamCodec<FriendlyByteBuf, WantedSyncPacket> STREAM_CODEC =
        StreamCodec.of(
            (buf, packet) -> buf.writeInt(packet.wantedLevel()),
            buf -> new WantedSyncPacket(buf.readInt())
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final WantedSyncPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                WantedHudOverlay.setWantedLevel(packet.wantedLevel());
            }
        });
    }
}