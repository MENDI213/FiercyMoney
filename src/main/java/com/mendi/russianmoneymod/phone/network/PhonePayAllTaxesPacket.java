package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.tax.data.TaxManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PhonePayAllTaxesPacket() implements CustomPacketPayload {
    public static final Type<PhonePayAllTaxesPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_pay_all_taxes"));
    public static final StreamCodec<FriendlyByteBuf, PhonePayAllTaxesPacket> STREAM_CODEC = StreamCodec.unit(new PhonePayAllTaxesPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhonePayAllTaxesPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;
            TaxManager tm = TaxManager.get(player.level());
            if (tm.payAllTaxes(player)) {
                PhoneDataSyncPacket.send(player);
            }
        });
    }
}