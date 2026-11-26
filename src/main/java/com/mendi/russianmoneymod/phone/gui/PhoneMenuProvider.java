package com.mendi.russianmoneymod.phone.gui;

import com.mendi.russianmoneymod.phone.PhoneMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class PhoneMenuProvider implements net.minecraft.world.MenuProvider {
    private final ItemStack phoneStack;

    public PhoneMenuProvider(ItemStack phoneStack) {
        this.phoneStack = phoneStack;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("item.russianmoneymod.phone");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new PhoneMenu(id, inv, phoneStack);
    }
}