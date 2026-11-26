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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record SearchSeizeAllPacket(UUID targetId, List<Integer> slots) implements CustomPacketPayload {
    public static final Type<SearchSeizeAllPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "search_seize_all"));

    public static final StreamCodec<FriendlyByteBuf, SearchSeizeAllPacket> STREAM_CODEC = StreamCodec.of(
            (buf, packet) -> {
                buf.writeUUID(packet.targetId());
                buf.writeVarInt(Math.min(packet.slots().size(), 37));
                packet.slots().stream().limit(36).forEach(buf::writeVarInt);
            },
            buf -> {
                UUID targetId = buf.readUUID();
                int size = Math.min(buf.readVarInt(), 37);
                List<Integer> slots = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    slots.add(buf.readVarInt());
                }
                return new SearchSeizeAllPacket(targetId, slots);
            }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final SearchSeizeAllPacket packet, final IPayloadContext ctx) {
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

            // ===== ПОЛУЧАЕМ СОХРАНЁННЫЙ ИНВЕНТАРЬ =====
            HandcuffManager.StoredInventory stored = HandcuffManager.getStoredInventory(target.getUUID());
            
            List<ItemStack> items = new ArrayList<>();
            boolean[] seen = new boolean[37];

            for (int slot : packet.slots()) {
                if (slot < 0 || slot > 36 || seen[slot]) {
                    continue;
                }
                seen[slot] = true;

                ItemStack stack = ItemStack.EMPTY;
                
                // Сначала пробуем из сохранённого
                if (stored != null && slot < stored.mainInventory.size()) {
                    stack = stored.mainInventory.get(slot).copy();
                }
                
                // Если в сохранённом нет - из текущего
                if (stack.isEmpty()) {
                    stack = target.getInventory().getItem(slot).copy();
                }
                
                if (!stack.isEmpty()) {
                    items.add(stack.copy());
                    // Удаляем из сохранённого и текущего инвентаря.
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
                }
            }

            if (!items.isEmpty()) {
                target.getInventory().setChanged();
                SearchManager.get(officer.level()).seizeItems(officer, target, items);
            } else {
                officer.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eℹ В инвентаре нет предметов для изъятия."));
            }

            SearchOpenPacket.send(officer, target);
        });
    }
}