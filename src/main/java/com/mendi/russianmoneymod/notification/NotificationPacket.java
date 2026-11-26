package com.mendi.russianmoneymod.notification;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record NotificationPacket(String title, String subtitle, String typeName, int durationTicks) implements CustomPacketPayload {
    public static final Type<NotificationPacket> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "notification")
    );

    public static final StreamCodec<FriendlyByteBuf, NotificationPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeUtf(pkt.title != null ? pkt.title : "", 256);
            buf.writeUtf(pkt.subtitle != null ? pkt.subtitle : "", 256);
            buf.writeUtf(pkt.typeName != null ? pkt.typeName : "INFO", 32);
            buf.writeInt(pkt.durationTicks);
        },
        buf -> new NotificationPacket(
            buf.readUtf(256),
            buf.readUtf(256),
            buf.readUtf(32),
            buf.readInt()
        )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final NotificationPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            try {
                RussianMoneyMod.LOGGER.info("Получено уведомление: {} / {}", packet.title, packet.subtitle);
                NotificationType type;
                try {
                    type = NotificationType.valueOf(packet.typeName);
                } catch (IllegalArgumentException e) {
                    type = NotificationType.INFO;
                }
                NotificationSystem.addNotification(
                    packet.title,
                    packet.subtitle,
                    type,
                    packet.durationTicks
                );
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка обработки уведомления: {}", e.getMessage());
            }
        });
    }
}