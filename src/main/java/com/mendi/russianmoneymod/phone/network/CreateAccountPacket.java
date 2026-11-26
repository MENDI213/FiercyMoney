package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CreateAccountPacket() implements CustomPacketPayload {
    public static final Type<CreateAccountPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "create_account"));
    public static final StreamCodec<FriendlyByteBuf, CreateAccountPacket> STREAM_CODEC = StreamCodec.unit(new CreateAccountPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final CreateAccountPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;

            BankSystem bank = BankSystem.get(player.level());
            if (bank.hasAccount(player.getUUID())) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c✖ У вас уже есть банковский счет!"));
                return;
            }

            bank.getOrCreateAccount(player.getUUID());
            bank.setDirty();

            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a✓ Банковский счет создан!"));
            
            // Обновляем данные телефона
            PhoneDataSyncPacket.send(player);
        });
    }
}