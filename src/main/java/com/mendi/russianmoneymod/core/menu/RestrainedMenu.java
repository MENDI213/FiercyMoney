package com.mendi.russianmoneymod.core.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class RestrainedMenu extends AbstractContainerMenu {
    
    private final Player player;

    public RestrainedMenu(int id, Inventory inv) {
        this(id, inv, null);
    }

    public RestrainedMenu(int id, Inventory inv, Player player) {
        super(MenuType.GENERIC_9x4, id);
        this.player = player;
        
        // Создаём слоты для инвентаря, но все они заблокированы
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new LockedSlot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        
        // Хотбар - тоже заблокирован
        for (int col = 0; col < 9; col++) {
            this.addSlot(new LockedSlot(inv, col, 8 + col * 18, 142));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY; // Запрещаем Shift+клик
    }

    @Override
    public boolean stillValid(Player player) {
        return true; // Меню всегда валидно, но слоты заблокированы
    }

    @Override
    public void clicked(int slot, int button, ClickType clickType, Player player) {
        // Полная блокировка любых кликов в инвентаре
        // Ничего не делаем, даже звук не проигрываем
    }

    // Слот, который ничего не делает
    private static class LockedSlot extends Slot {
        public LockedSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return false; // Нельзя взять предмет
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false; // Нельзя положить предмет
        }

        @Override
        public void set(ItemStack stack) {
            // Ничего не делаем - предметы не двигаются
        }

        @Override
        public boolean isActive() {
            return false; // Слот неактивен - визуально затемняется
        }
    }
}