package com.mendi.russianmoneymod.wallet.gui;

import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.core.util.ModMenuTypes;
import com.mendi.russianmoneymod.wallet.gui.WalletScreen;
import com.mendi.russianmoneymod.wallet.item.WalletItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class WalletMenu extends AbstractContainerMenu {
    private static final int WALLET_SLOTS = 9;
    private final SimpleContainer walletContainer;
    private final ItemStack walletItem;

    public WalletMenu(int id, Inventory playerInv, ItemStack walletItem) {
        super(ModMenuTypes.WALLET_MENU.get(), id);
        this.walletItem = walletItem;
        this.walletContainer = WalletItem.getContainer(walletItem);


        // Слоты кошелька (1 ряд по 9)
        for (int i = 0; i < WALLET_SLOTS; ++i) {
            this.addSlot(new RestrictedSlot(walletContainer, i, 8 + i * 18, 18));
        }

        // Инвентарь игрока (3 ряда по 9)
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 50 + row * 18));
            }
        }

        // Хотбар (1 ряд по 9)
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 108));
        }
    }

    /**
     * Слот, который принимает только деньги.
     */
    private static class RestrictedSlot extends Slot {
        public RestrictedSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() == ModItems.RUBLE_50.get() ||
                   stack.getItem() == ModItems.RUBLE_100.get() ||
                   stack.getItem() == ModItems.RUBLE_200.get() ||
                   stack.getItem() == ModItems.RUBLE_500.get() ||
                   stack.getItem() == ModItems.RUBLE_1000.get() ||
                   stack.getItem() == ModItems.RUBLE_5000.get();
                 /*  stack.getItem() == ModItems.COIN_50KOP.get() ||
                   stack.getItem() == ModItems.COIN_1RUB.get() ||
                   stack.getItem() == ModItems.COIN_2RUB.get() ||
                   stack.getItem() == ModItems.COIN_5RUB.get() ||
                   stack.getItem() == ModItems.COIN_10RUB.get(); */
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();

            if (index < WALLET_SLOTS) {
                // Из кошелька в инвентарь
                if (!this.moveItemStackTo(itemstack1, WALLET_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Из инвентаря в кошелёк (только если предмет является деньгами)
                if (itemstack1.getItem() == ModItems.RUBLE_50.get() ||
                    itemstack1.getItem() == ModItems.RUBLE_100.get() ||
                    itemstack1.getItem() == ModItems.RUBLE_200.get() ||
                    itemstack1.getItem() == ModItems.RUBLE_500.get() ||
                    itemstack1.getItem() == ModItems.RUBLE_1000.get() ||
                    itemstack1.getItem() == ModItems.RUBLE_5000.get())
                  /*  itemstack1.getItem() == ModItems.COIN_50KOP.get() ||
                    itemstack1.getItem() == ModItems.COIN_1RUB.get() ||
                    itemstack1.getItem() == ModItems.COIN_2RUB.get() ||
                    itemstack1.getItem() == ModItems.COIN_5RUB.get() ||
                    itemstack1.getItem() == ModItems.COIN_10RUB.get())*/ { 

                    if (!this.moveItemStackTo(itemstack1, 0, WALLET_SLOTS, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }

            if (itemstack1.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (itemstack1.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, itemstack1);
        }

        return itemstack;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // Сохраняем содержимое кошелька в NBT предмета
        WalletItem.saveContainer(walletItem, walletContainer);
    }

    /**
     * Возвращает общую сумму денег в кошельке в рублях (целое число).
     */
    public int getTotalRubles() {
        int total = 0;
        for (int i = 0; i < walletContainer.getContainerSize(); i++) {
            ItemStack stack = walletContainer.getItem(i);
            if (stack.isEmpty()) continue;
            
            if (stack.is(ModItems.RUBLE_50.get())) total += 50 * stack.getCount();
            else if (stack.is(ModItems.RUBLE_100.get())) total += 100 * stack.getCount();
            else if (stack.is(ModItems.RUBLE_200.get())) total += 200 * stack.getCount();
            else if (stack.is(ModItems.RUBLE_500.get())) total += 500 * stack.getCount();
            else if (stack.is(ModItems.RUBLE_1000.get())) total += 1000 * stack.getCount();
            else if (stack.is(ModItems.RUBLE_5000.get())) total += 5000 * stack.getCount();
        }
        return total;
    }
    public WalletMenu(int syncId, Inventory inventory) {
        this(syncId, inventory, ItemStack.EMPTY);
    }
}