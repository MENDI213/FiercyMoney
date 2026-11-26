package com.mendi.russianmoneymod.market;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record MarketRemovePacket(UUID itemId) implements CustomPacketPayload {
    public static final Type<MarketRemovePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "market_remove"));
    public static final StreamCodec<FriendlyByteBuf, MarketRemovePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeUUID(pkt.itemId),
        buf -> new MarketRemovePacket(buf.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final MarketRemovePacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;
            MarketManager mm = MarketManager.get(player.level());
            mm.removeItem(player, packet.itemId);
        });
    }
}