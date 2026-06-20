package com.mendi.russianmoneymod.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.advent.AdventCalendarManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AdventCalendarOpenPacket(int dayIndex) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AdventCalendarOpenPacket> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "advent_open"));

    public static final StreamCodec<FriendlyByteBuf, AdventCalendarOpenPacket> STREAM_CODEC =
        StreamCodec.of(
            (buf, pkt) -> buf.writeInt(pkt.dayIndex),
            buf -> new AdventCalendarOpenPacket(buf.readInt())
        );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(final AdventCalendarOpenPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;
            AdventCalendarManager manager = AdventCalendarManager.get(player.level());
            if (packet.dayIndex == -1) {
                // запрос синхронизации
                var status = manager.getOpenedStatus(player.getUUID());
                long remaining = manager.getRemainingMillisForNext(player.getUUID());
                PacketDistributor.sendToPlayer(player, new AdventCalendarSyncPacket(status, remaining));
            } else {
                // попытка открыть день
                boolean success = manager.openDay(player, packet.dayIndex);
                if (success) {
                    // после открытия отправляем обновлённые данные
                    var status = manager.getOpenedStatus(player.getUUID());
                    long remaining = manager.getRemainingMillisForNext(player.getUUID());
                    PacketDistributor.sendToPlayer(player, new AdventCalendarSyncPacket(status, remaining));
                } else {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cНельзя открыть этот билет сейчас!"));
                }
            }
        });
    }
}