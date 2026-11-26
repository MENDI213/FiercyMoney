package com.mendi.russianmoneymod.bank.crypto;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record CryptoDataPacket(List<CryptoCurrencyData> currencies, int bankBalance, double portfolioValue) implements CustomPacketPayload {
    public static class CryptoCurrencyData {
        public String name;
        public double price;
        public double change24h;
        public String icon;
        public String color;
        public boolean isFake;
        public double holdings;

        public CryptoCurrencyData(String name, double price, double change24h, String icon, String color, boolean isFake, double holdings) {
            this.name = name;
            this.price = price;
            this.change24h = change24h;
            this.icon = icon;
            this.color = color;
            this.isFake = isFake;
            this.holdings = holdings;
        }
    }

    public static final Type<CryptoDataPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "crypto_data"));
    public static final StreamCodec<FriendlyByteBuf, CryptoDataPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.currencies.size());
            for (CryptoCurrencyData data : pkt.currencies) {
                buf.writeUtf(data.name, 32);
                buf.writeDouble(data.price);
                buf.writeDouble(data.change24h);
                buf.writeUtf(data.icon, 8);
                buf.writeUtf(data.color, 8);
                buf.writeBoolean(data.isFake);
                buf.writeDouble(data.holdings);
            }
            buf.writeInt(pkt.bankBalance);
            buf.writeDouble(pkt.portfolioValue);
        },
        buf -> {
            int size = buf.readInt();
            List<CryptoCurrencyData> currencies = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                currencies.add(new CryptoCurrencyData(
                    buf.readUtf(32),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readUtf(8),
                    buf.readUtf(8),
                    buf.readBoolean(),
                    buf.readDouble()
                ));
            }
            return new CryptoDataPacket(currencies, buf.readInt(), buf.readDouble());
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final CryptoDataPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (Minecraft.getInstance().screen instanceof CryptoScreen screen) {
                List<CryptoScreen.CryptoCurrencyData> data = new ArrayList<>();
                for (CryptoCurrencyData d : packet.currencies) {
                    data.add(new CryptoScreen.CryptoCurrencyData(
                        d.name, d.price, d.change24h, d.icon, d.color, d.isFake, d.holdings
                    ));
                }
                screen.updateData(data, packet.bankBalance, packet.portfolioValue);
            }
        });
    }
}