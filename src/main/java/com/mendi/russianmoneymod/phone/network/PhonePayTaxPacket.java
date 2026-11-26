package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.tax.data.TaxManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PhonePayTaxPacket(String taxId) implements CustomPacketPayload {
    public static final Type<PhonePayTaxPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_pay_tax"));
    public static final StreamCodec<FriendlyByteBuf, PhonePayTaxPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeUtf(pkt.taxId, 64),
        buf -> new PhonePayTaxPacket(buf.readUtf(64))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhonePayTaxPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            try {
                ServerPlayer player = (ServerPlayer) ctx.player();
                if (player == null) return;
                TaxManager tm = TaxManager.get(player.level());
                if (tm.payTax(player, packet.taxId)) {
                    PhoneDataSyncPacket.send(player);
                }
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка в PhonePayTaxPacket: {}", e.getMessage());
                e.printStackTrace();
            }
        });
    }
}