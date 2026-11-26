package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.phone.gui.PhoneScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record PhonePlayerListRequestPacket(String filter) implements CustomPacketPayload {
    public static final Type<PhonePlayerListRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_player_list_request"));
    public static final StreamCodec<FriendlyByteBuf, PhonePlayerListRequestPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeUtf(pkt.filter, 16),
        buf -> new PhonePlayerListRequestPacket(buf.readUtf(16))
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhonePlayerListRequestPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) ctx.player();
            if (player == null) return;
            
            List<String> playerNames = new ArrayList<>();
            String filter = packet.filter().toLowerCase();
            
            for (ServerPlayer onlinePlayer : player.getServer().getPlayerList().getPlayers()) {
                String name = onlinePlayer.getName().getString();
                if (!name.equalsIgnoreCase(player.getName().getString()) && 
                    name.toLowerCase().contains(filter)) {
                    playerNames.add(name);
                    if (playerNames.size() >= 10) break;
                }
            }
            
            PacketDistributor.sendToPlayer(player, new PhonePlayerListPacket(playerNames));
        });
    }
}