package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.bank.item.BankCardItem;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.notification.NotificationSystem;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PhoneBuyCardPacket(String cardType) implements CustomPacketPayload {
    public static final Type<PhoneBuyCardPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_buy_card"));
    public static final StreamCodec<FriendlyByteBuf, PhoneBuyCardPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeUtf(pkt.cardType, 16),
        buf -> new PhoneBuyCardPacket(buf.readUtf(16))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhoneBuyCardPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;
            String type = packet.cardType();
            int price;
            switch (type) {
                case "Gold": price = 5000; break;
                case "Platinum": price = 15000; break;
                default: price = 0;
            }

            var bank = BankSystem.get(player.level());
            var account = bank.getAccount(player.getUUID());

            if (account == null) {
                player.sendSystemMessage(Component.literal("§cУ вас нет банковского счета!"));
                return;
            }

            // Проверяем, есть ли уже такая карта
            for (ItemStack stack : player.getInventory().items) {
                if (stack.getItem() instanceof BankCardItem) {
                    String existingType = BankCardItem.getCardType(stack);
                    if (existingType.equals(type)) {
                        player.sendSystemMessage(Component.literal("§cУ вас уже есть карта " + type + "!"));
                        return;
                    }
                }
            }

            if (price > 0 && account.getBalance() < price) {
                NotificationSystem.notifyInsufficientFunds(player, price);
                player.sendSystemMessage(Component.literal("§cНедостаточно средств! Нужно: " + price + "₽"));
                return;
            }

            if (price > 0) {
                if (!account.withdrawPayment(player, price)) {
                    player.sendSystemMessage(Component.literal("§cОшибка списания средств!"));
                    return;
                }
                bank.setDirty();
            }

            ItemStack card = BankCardItem.createCard(type, player.getUUID());
            if (!player.getInventory().add(card)) {
                player.drop(card, false);
            }

            // УВЕДОМЛЕНИЕ О ПОКУПКЕ КАРТЫ
            NotificationSystem.notifyCardPurchased(player, type, price);

            player.sendSystemMessage(Component.literal("§a✓ Карта " + type + " успешно приобретена!"));
            PhoneDataSyncPacket.send(player);
        });
    }
}