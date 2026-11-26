package com.mendi.russianmoneymod.bank.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.gui.ATMMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ATMOperationPacket(int operation, int amount) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ATMOperationPacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "atm_operation"));

    public static final StreamCodec<FriendlyByteBuf, ATMOperationPacket> STREAM_CODEC =
        StreamCodec.of(
            (buf, packet) -> {
                buf.writeInt(packet.operation());
                buf.writeInt(packet.amount());
            },
            buf -> new ATMOperationPacket(buf.readInt(), buf.readInt())
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(final ATMOperationPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player != null && player.containerMenu instanceof ATMMenu menu) {
                if (packet.operation() == 0) {
                    menu.deposit(packet.amount());
                } else if (packet.operation() == 1) {
                    menu.withdraw(packet.amount());
                }
            }
        });
    }
}