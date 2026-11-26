package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.phone.PhoneMenu;
import com.mendi.russianmoneymod.phone.gui.PhoneScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record PhonePlayerListPacket(List<String> players) implements CustomPacketPayload {
    public static final Type<PhonePlayerListPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_player_list"));
    public static final StreamCodec<FriendlyByteBuf, PhonePlayerListPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.players.size());
            for (String name : pkt.players) {
                buf.writeUtf(name, 16);
            }
        },
        buf -> {
            int size = buf.readInt();
            List<String> players = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                players.add(buf.readUtf(16));
            }
            return new PhonePlayerListPacket(players);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhonePlayerListPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.containerMenu instanceof PhoneMenu) {
                if (mc.screen instanceof PhoneScreen screen) {
                    screen.updatePlayerList(packet.players);
                }
            }
        });
    }
}