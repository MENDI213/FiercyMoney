package com.mendi.russianmoneymod.market;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.phone.network.PhoneDataSyncPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record MarketBuyPacket(UUID itemId) implements CustomPacketPayload {
    public static final Type<MarketBuyPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "market_buy"));
    public static final StreamCodec<FriendlyByteBuf, MarketBuyPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeUUID(pkt.itemId),
        buf -> new MarketBuyPacket(buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final MarketBuyPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;
            MarketManager mm = MarketManager.get(player.level());
            if (mm.buyItem(player, packet.itemId)) {
                PhoneDataSyncPacket.send(player);
            }
        });
    }
}