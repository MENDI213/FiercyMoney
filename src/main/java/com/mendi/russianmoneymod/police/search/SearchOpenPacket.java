package com.mendi.russianmoneymod.police.search;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.UUID;

public record SearchOpenPacket(UUID targetId, String targetName, List<ItemStack> inventory)
        implements CustomPacketPayload {

    public static final Type<SearchOpenPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "search_open"));

    public static final StreamCodec<RegistryFriendlyByteBuf, UUID> UUID_CODEC = new StreamCodec<>() {
        @Override
        public UUID decode(RegistryFriendlyByteBuf buf) {
            return buf.readUUID();
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, UUID value) {
            buf.writeUUID(value);
        }
    };

    public static final StreamCodec<RegistryFriendlyByteBuf, SearchOpenPacket> STREAM_CODEC =
            StreamCodec.composite(
                    UUID_CODEC, SearchOpenPacket::targetId,
                    ByteBufCodecs.STRING_UTF8, SearchOpenPacket::targetName,
                    ItemStack.OPTIONAL_LIST_STREAM_CODEC, SearchOpenPacket::inventory,
                    SearchOpenPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final SearchOpenPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> com.mendi.russianmoneymod.police.search.client.SearchClientHandler.open(packet));
    }

    public static void send(ServerPlayer officer, ServerPlayer target) {
        // ===== ПОЛУЧАЕМ ОРИГИНАЛЬНЫЙ ИНВЕНТАРЬ ИЗ ХРАНИЛИЩА =====
        List<ItemStack> inventory = new java.util.ArrayList<>(37);
        
        // Пытаемся получить сохранённый инвентарь из HandcuffManager
        var stored = com.mendi.russianmoneymod.police.handcuff.HandcuffManager.getStoredInventory(target.getUUID());
        
        if (stored != null) {
            // Если есть сохранённый инвентарь - используем его (оригинальный).
            for (int slot = 0; slot < 36; slot++) {
                inventory.add(slot < stored.mainInventory.size()
                        ? stored.mainInventory.get(slot).copy()
                        : ItemStack.EMPTY);
            }
        } else {
            // Если нет сохранённого - используем текущий инвентарь.
            for (int slot = 0; slot < 36; slot++) {
                inventory.add(target.getInventory().getItem(slot).copy());
            }
        }

        // 36-й слот — левая рука / offhand.
        if (stored != null && !stored.offhandInventory.isEmpty()) {
            inventory.add(stored.offhandInventory.get(0).copy());
        } else {
            inventory.add(target.getOffhandItem().copy());
        }

        PacketDistributor.sendToPlayer(officer,
                new SearchOpenPacket(target.getUUID(), target.getName().getString(), inventory));
    }
}