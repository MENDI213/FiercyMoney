package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PhoneCreateOffshorePacket() implements CustomPacketPayload {
    public static final Type<PhoneCreateOffshorePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_create_offshore"));
    public static final StreamCodec<FriendlyByteBuf, PhoneCreateOffshorePacket> STREAM_CODEC = StreamCodec.unit(new PhoneCreateOffshorePacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhoneCreateOffshorePacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;

            var bank = BankSystem.get(player.level());
            var account = bank.getAccount(player.getUUID());

            if (account == null) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cУ вас нет банковского счета!"));
                return;
            }

            if (bank.getOffshoreAccount(player.getUUID()) != null) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cУ вас уже есть офшорный счет!"));
                return;
            }

            int cost = 20000;
            if (account.getBalance() < cost) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cНедостаточно средств! Нужно: " + cost + "₽"));
                return;
            }

            // Используем withdrawPayment (БЕЗ лимита!)
            if (!account.withdrawPayment(player, cost)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cОшибка списания средств!"));
                return;
            }

            bank.getOrCreateOffshoreAccount(player.getUUID());
            bank.setDirty();

            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a✓ Офшорный счет создан! Стоимость: " + cost + "₽"));
            PhoneDataSyncPacket.send(player);
        });
    }
}