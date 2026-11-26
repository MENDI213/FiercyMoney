package com.mendi.russianmoneymod.police.search;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.UUID;

public record SearchSeizePacket(UUID targetId, int slot) implements CustomPacketPayload {
    public static final Type<SearchSeizePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "search_seize"));

    public static final StreamCodec<FriendlyByteBuf, SearchSeizePacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUUID(packet.targetId());
                buf.writeVarInt(packet.slot());
            },
            buf -> new SearchSeizePacket(buf.readUUID(), buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final SearchSeizePacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer officer)) {
                return;
            }

            ServerPlayer target = officer.getServer().getPlayerList().getPlayer(packet.targetId());
            if (target == null) {
                officer.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c✖ Игрок не найден!"));
                return;
            }

            String error = SearchSecurity.validate(officer, target);
            if (error != null) {
                officer.sendSystemMessage(net.minecraft.network.chat.Component.literal(error));
                return;
            }

            int slot = packet.slot();
            if (slot < 0 || slot > 36) {
                officer.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c✖ Некорректный слот!"));
                return;
            }

            // ===== ПОЛУЧАЕМ ПРЕДМЕТ ИЗ СОХРАНЁННОГО ИНВЕНТАРЯ =====
            HandcuffManager.StoredInventory stored = HandcuffManager.getStoredInventory(target.getUUID());
            
            ItemStack stack = ItemStack.EMPTY;
            if (stored != null && slot < stored.mainInventory.size()) {
                stack = stored.mainInventory.get(slot).copy();
            }
            
            // Если в сохранённом нет - пробуем из текущего
            if (stack.isEmpty()) {
                stack = target.getInventory().getItem(slot).copy();
            }
            
            if (stack.isEmpty()) {
                officer.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c✖ В этом слоте уже пусто!"));
                SearchOpenPacket.send(officer, target);
                return;
            }

            // Удаляем именно тот слот, который был показан полицейскому.
            if (slot == 36) {
                if (stored != null && !stored.offhandInventory.isEmpty()) {
                    stored.offhandInventory.set(0, ItemStack.EMPTY);
                }
                target.getInventory().offhand.set(0, ItemStack.EMPTY);
            } else {
                if (stored != null && slot < stored.mainInventory.size()) {
                    stored.mainInventory.set(slot, ItemStack.EMPTY);
                }
                target.getInventory().setItem(slot, ItemStack.EMPTY);
            }
            target.getInventory().setChanged();

            // Сохраняем изъятый предмет
            ItemStack seized = stack.copy();
            SearchManager.get(officer.level()).seizeItems(officer, target, List.of(seized));
            
            // Обновляем GUI
            SearchOpenPacket.send(officer, target);
        });
    }
}