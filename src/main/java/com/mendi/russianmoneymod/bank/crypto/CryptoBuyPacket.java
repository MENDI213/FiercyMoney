package com.mendi.russianmoneymod.bank.crypto;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.phone.network.PhoneDataSyncPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CryptoBuyPacket(String currency, double amount) implements CustomPacketPayload {
    public static final Type<CryptoBuyPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "crypto_buy"));
    public static final StreamCodec<FriendlyByteBuf, CryptoBuyPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeUtf(pkt.currency, 32);
            buf.writeDouble(pkt.amount);
        },
        buf -> new CryptoBuyPacket(buf.readUtf(32), buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final CryptoBuyPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;
            CryptoManager cm = CryptoManager.get(player.level());
            if (cm.buyCrypto(player, packet.currency, packet.amount)) {
                PhoneDataSyncPacket.send(player);
            }
        });
    }
}