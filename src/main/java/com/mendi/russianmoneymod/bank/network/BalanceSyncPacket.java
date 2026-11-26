package com.mendi.russianmoneymod.bank.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.gui.ATMMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BalanceSyncPacket(int balance) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BalanceSyncPacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "balance_sync"));

    public static final StreamCodec<FriendlyByteBuf, BalanceSyncPacket> STREAM_CODEC =
        StreamCodec.of(
            (buf, packet) -> buf.writeInt(packet.balance()),
            buf -> new BalanceSyncPacket(buf.readInt())
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(final BalanceSyncPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var player = Minecraft.getInstance().player;
            if (player != null && player.containerMenu instanceof ATMMenu atm) {
                atm.setClientBalance(packet.balance());
            }
        });
    }
}