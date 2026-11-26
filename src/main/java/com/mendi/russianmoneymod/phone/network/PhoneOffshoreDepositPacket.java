package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PhoneOffshoreDepositPacket(int amount) implements CustomPacketPayload {
    public static final Type<PhoneOffshoreDepositPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_offshore_deposit"));
    public static final StreamCodec<FriendlyByteBuf, PhoneOffshoreDepositPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeInt(pkt.amount),
        buf -> new PhoneOffshoreDepositPacket(buf.readInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhoneOffshoreDepositPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null || packet.amount <= 0) return;

            var bank = BankSystem.get(player.level());
            if (bank.transferToOffshore(player, packet.amount)) {
                PhoneDataSyncPacket.send(player);
            }
        });
    }
}