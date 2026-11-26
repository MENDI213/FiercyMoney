package com.mendi.russianmoneymod.bank.crypto;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record CryptoDataRequestPacket() implements CustomPacketPayload {
    public static final Type<CryptoDataRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "crypto_data_request"));
    public static final StreamCodec<FriendlyByteBuf, CryptoDataRequestPacket> STREAM_CODEC = StreamCodec.unit(new CryptoDataRequestPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final CryptoDataRequestPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;

            CryptoManager cm = CryptoManager.get(player.level());
            BankSystem bank = BankSystem.get(player.level());
            var account = bank.getAccount(player.getUUID());

            int balance = account != null ? (int) account.getBalance() : 0;
            double portfolio = cm.getTotalPortfolioValue(player.getUUID());

            // Используем правильный класс CryptoDataPacket.CryptoCurrencyData
            List<CryptoDataPacket.CryptoCurrencyData> data = new ArrayList<>();
            for (CryptoManager.CryptoCurrency currency : cm.getCurrencies().values()) {
                if (!currency.isActive) continue;
                double holdings = cm.getHoldings(player.getUUID(), currency.name);
                data.add(new CryptoDataPacket.CryptoCurrencyData(
                    currency.name,
                    currency.price,
                    currency.change24h,
                    currency.icon,
                    currency.color,
                    currency.isFake,
                    holdings
                ));
            }

            PacketDistributor.sendToPlayer(player, new CryptoDataPacket(data, balance, portfolio));
        });
    }
}