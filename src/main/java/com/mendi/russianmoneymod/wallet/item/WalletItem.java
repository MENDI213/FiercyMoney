package com.mendi.russianmoneymod.wallet.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import com.mendi.russianmoneymod.wallet.gui.WalletMenu;

public class WalletItem extends Item {
    public static final String ITEMS_TAG = "WalletItems";

    public WalletItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            sp.openMenu(new WalletMenuProvider(stack), buf -> ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static SimpleContainer getContainer(ItemStack walletStack) {
        SimpleContainer container = new SimpleContainer(9) {
            @Override
            public boolean stillValid(Player player) { return true; }
        };
        loadContainer(walletStack, container);
        return container;
    }

    public static void loadContainer(ItemStack walletStack, SimpleContainer container) {
        CustomData customData = walletStack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = customData != null ? customData.copyTag() : new CompoundTag();
        if (tag.contains(ITEMS_TAG, Tag.TAG_LIST)) {
            ListTag list = tag.getList(ITEMS_TAG, Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(container.getContainerSize(), list.size()); i++) {
                ItemStack parsed = ItemStack.parseOptional(
                    net.minecraft.core.RegistryAccess.EMPTY,
                    list.getCompound(i)
                );
                container.setItem(i, parsed);
            }
        }
    }

    public static void saveContainer(ItemStack walletStack, SimpleContainer container) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack item = container.getItem(i);
            if (!item.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                item.save(net.minecraft.core.RegistryAccess.EMPTY, itemTag);
                list.add(itemTag);
            }
        }
        tag.put(ITEMS_TAG, list);
        walletStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private record WalletMenuProvider(ItemStack stack) implements net.minecraft.world.MenuProvider {
        @Override
        public Component getDisplayName() {
            return Component.translatable("item.russianmoneymod.wallet");
        }

        @Override
        public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
            return new WalletMenu(id, inv, stack);
        }
    }
}