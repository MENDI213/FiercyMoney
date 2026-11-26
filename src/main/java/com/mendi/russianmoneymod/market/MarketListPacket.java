package com.mendi.russianmoneymod.market;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record MarketListPacket(List<MarketItemData> items) implements CustomPacketPayload {
    public static class MarketItemData {
        public UUID itemId;
        public UUID sellerUUID;
        public String sellerName;
        public ItemStack itemStack;
        public int price;
        public int amount;

        public MarketItemData(UUID itemId, UUID sellerUUID, String sellerName, ItemStack itemStack, int price, int amount) {
            this.itemId = itemId;
            this.sellerUUID = sellerUUID;
            this.sellerName = sellerName;
            this.itemStack = itemStack;
            this.price = price;
            this.amount = amount;
        }
    }

    public static final Type<MarketListPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "market_list"));
    public static final StreamCodec<FriendlyByteBuf, MarketListPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.items.size());
            for (MarketItemData item : pkt.items) {
                buf.writeUUID(item.itemId);
                buf.writeUUID(item.sellerUUID);
                buf.writeUtf(item.sellerName, 32);
                buf.writeNbt(item.itemStack.save(RegistryAccess.EMPTY));
                buf.writeInt(item.price);
                buf.writeInt(item.amount);
            }
        },
        buf -> {
            int size = buf.readInt();
            List<MarketItemData> items = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                UUID itemId = buf.readUUID();
                UUID sellerUUID = buf.readUUID();
                String sellerName = buf.readUtf(32);
                ItemStack stack = ItemStack.parse(RegistryAccess.EMPTY, buf.readNbt()).orElse(ItemStack.EMPTY);
                int price = buf.readInt();
                int amount = buf.readInt();
                items.add(new MarketItemData(itemId, sellerUUID, sellerName, stack, price, amount));
            }
            return new MarketListPacket(items);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final MarketListPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (Minecraft.getInstance().screen instanceof MarketScreen screen) {
                List<MarketItem> items = new ArrayList<>();
                for (MarketItemData data : packet.items) {
                    MarketItem item = new MarketItem(data.sellerUUID, data.sellerName, data.itemStack, data.price, data.amount);
                    item.itemId = data.itemId;
                    items.add(item);
                }
                screen.updateItems(items);
            }
        });
    }
}