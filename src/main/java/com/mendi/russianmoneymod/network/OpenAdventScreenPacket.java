package com.mendi.russianmoneymod.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.client.advent.AdventCalendarScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenAdventScreenPacket() implements CustomPacketPayload {
    public static final Type<OpenAdventScreenPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "open_advent_screen"));
    public static final StreamCodec<FriendlyByteBuf, OpenAdventScreenPacket> STREAM_CODEC = StreamCodec.unit(new OpenAdventScreenPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(OpenAdventScreenPacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new AdventCalendarScreen()));
    }
}