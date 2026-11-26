package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PhoneTransferPacket(String targetName, int amount) implements CustomPacketPayload {
    public static final Type<PhoneTransferPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_transfer"));
    public static final StreamCodec<FriendlyByteBuf, PhoneTransferPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeUtf(pkt.targetName, 16);
            buf.writeInt(pkt.amount);
        },
        buf -> new PhoneTransferPacket(buf.readUtf(16), buf.readInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhoneTransferPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer sender = (ServerPlayer) ctx.player();
            if (sender == null) return;
            
            var server = sender.getServer();
            if (server == null) return;
            
            ServerPlayer target = server.getPlayerList().getPlayerByName(packet.targetName);
            if (target == null) {
                sender.sendSystemMessage(Component.literal("§cИгрок не найден или оффлайн"));
                return;
            }
            
            if (target.equals(sender)) {
                sender.sendSystemMessage(Component.literal("§cНельзя перевести самому себе!"));
                return;
            }
            
            BankSystem bank = BankSystem.get(sender.level());
            if (bank.transferMoney(sender.getUUID(), target.getUUID(), packet.amount, sender)) {
                // Уведомления уже отправляются в BankSystem.transferMoney
                // Дополнительные сообщения не нужны
                
                // Обновляем данные телефона
                PhoneDataSyncPacket.send(sender);
                PhoneDataSyncPacket.send(target);
            }
        });
    }
}