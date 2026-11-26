package com.mendi.russianmoneymod.phone;

import com.mendi.russianmoneymod.core.util.ModMenuTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class PhoneMenu extends AbstractContainerMenu {
    private final ItemStack phoneStack;
    private int currentApp = 0; // 0 - главный экран, 1 - банк, 2 - офшор, 3 - маркетплейс, 4 - крипто

    public PhoneMenu(int id, Inventory inv, ItemStack phoneStack) {
        super(ModMenuTypes.PHONE_MENU.get(), id);
        this.phoneStack = phoneStack;
        // Нет слотов, так как телефон не хранит предметы внутри
    }

    // Конструктор для сервера (используется при создании меню на сервере)
    public PhoneMenu(int id, Inventory inv) {
        this(id, inv, ItemStack.EMPTY);
    }

    public ItemStack getPhoneStack() {
        return phoneStack;
    }

    public int getCurrentApp() {
        return currentApp;
    }

    public void setCurrentApp(int app) {
        this.currentApp = app;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}