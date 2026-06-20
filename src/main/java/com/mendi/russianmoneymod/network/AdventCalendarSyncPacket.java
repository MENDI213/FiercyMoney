package com.mendi.russianmoneymod.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.client.advent.AdventCalendarScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

public record AdventCalendarSyncPacket(List<Boolean> openedStatus, long remainingMillis) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AdventCalendarSyncPacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "advent_sync"));

    public static final StreamCodec<FriendlyByteBuf, AdventCalendarSyncPacket> STREAM_CODEC =
        StreamCodec.of(
            (buf, pkt) -> {
                // кодируем BitSet в байты
                BitSet bits = new BitSet(30);
                for (int i = 0; i < pkt.openedStatus.size(); i++) {
                    if (pkt.openedStatus.get(i)) bits.set(i);
                }
                byte[] bytes = bits.toByteArray();
                buf.writeInt(bytes.length);
                buf.writeBytes(bytes);
                buf.writeLong(pkt.remainingMillis);
            },
            buf -> {
                int len = buf.readInt();
                byte[] bytes = new byte[len];
                buf.readBytes(bytes);
                BitSet bits = BitSet.valueOf(bytes);
                List<Boolean> list = new ArrayList<>(30);
                for (int i = 0; i < 30; i++) {
                    list.add(bits.get(i));
                }
                long remaining = buf.readLong();
                return new AdventCalendarSyncPacket(list, remaining);
            }
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(final AdventCalendarSyncPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof AdventCalendarScreen screen) {
                    screen.updateData(packet.openedStatus, packet.remainingMillis);
                }
            }
        });
    }
}