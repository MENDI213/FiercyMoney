package com.mendi.russianmoneymod.bank.gui;

import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.bank.item.BankCardItem;
import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.bank.network.BalanceSyncPacket;
import com.mendi.russianmoneymod.core.network.PacketHandler;
import com.mendi.russianmoneymod.core.util.ModMenuTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public class ATMMenu extends AbstractContainerMenu {
    private final Container cardContainer = new SimpleContainer(1);
    private final Player player;
    private int selectedAmount = 50;
    private final ContainerData data; // баланс в рублях

    public ATMMenu(int id, Inventory inv) {
        super(ModMenuTypes.ATM_MENU.get(), id);
        this.player = inv.player;
        this.data = new SimpleContainerData(1);
        addDataSlots(data);

        addSlot(new Slot(cardContainer, 0, 137 + 2, 43 - 2) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof BankCardItem;
            }
            @Override
            public int getMaxStackSize() { return 1; }
            @Override
            public void setChanged() {
                super.setChanged();
                if (player instanceof ServerPlayer sp) {
                    updateBalance(sp);
                }
            }
        });

        // Инвентарь игрока
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18 + 2, 104 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col, 8 + col * 18 + 2, 158));

        if (player instanceof ServerPlayer sp) updateBalance(sp);
    }

    private void updateBalance(ServerPlayer sp) {
        ItemStack card = cardContainer.getItem(0);
        if (card.isEmpty() || !(card.getItem() instanceof BankCardItem)) {
            data.set(0, 0);
            PacketDistributor.sendToPlayer(sp, new BalanceSyncPacket(0));
            return;
        }

        UUID owner = BankCardItem.getOwner(card);
        if (owner == null) {
            data.set(0, 0);
            sp.sendSystemMessage(Component.literal("§cКарта повреждена!"));
            PacketDistributor.sendToPlayer(sp, new BalanceSyncPacket(0));
            return;
        }

        var account = BankSystem.get(sp.level()).getAccount(owner);
        if (account != null) {
            int balanceRub = (int) account.getBalance(); // Уже в рублях!
            data.set(0, balanceRub);
            PacketDistributor.sendToPlayer(sp, new BalanceSyncPacket(balanceRub));
        } else {
            data.set(0, 0);
            sp.sendSystemMessage(Component.literal("§cСчёт владельца карты не найден!"));
            PacketDistributor.sendToPlayer(sp, new BalanceSyncPacket(0));
        }
    }

    private UUID getCardOwner() {
        ItemStack card = cardContainer.getItem(0);
        if (card.isEmpty() || !(card.getItem() instanceof BankCardItem)) return null;
        return BankCardItem.getOwner(card);
    }

    public int getBalance() { return data.get(0); }
    public int getSelectedAmount() { return selectedAmount; }
    public void setSelectedAmount(int amt) { selectedAmount = amt; }
    public ItemStack getCard() { return cardContainer.getItem(0); }

    public void setClientBalance(int balance) {
        data.set(0, balance);
    }

    public boolean deposit(int rubles) {
        if (!(player instanceof ServerPlayer sp)) return false;

        UUID owner = getCardOwner();
        if (owner == null) {
            sp.sendSystemMessage(Component.literal("§cКарта недействительна!"));
            return false;
        }
        if (!owner.equals(sp.getUUID())) {
            sp.sendSystemMessage(Component.literal("§cВы не можете вносить деньги на чужую карту!"));
            return false;
        }

        var bank = BankSystem.get(sp.level());
        var account = bank.getAccount(owner);
        if (account == null) {
            sp.sendSystemMessage(Component.literal("§cСчёт не найден"));
            return false;
        }

        // ПРОВЕРКА НА БЛОКИРОВКУ СЧЁТА
        if (account.isFrozen()) {
            sp.sendSystemMessage(Component.literal("§c✖ Ваш счёт заблокирован!"));
            String info = account.getFrozenInfo();
            if (info != null) {
                String[] lines = info.split("\n");
                for (String line : lines) {
                    sp.sendSystemMessage(Component.literal(line));
                }
            }
            return false;
        }

        // Вносим наличные на счёт
        if (EconomyUtils.withdrawCash(sp, rubles)) {
            updateBalance(sp);
            return true;
        }
        
        return false;
    }

    public boolean withdraw(int rubles) {
        if (!(player instanceof ServerPlayer sp)) return false;

        UUID owner = getCardOwner();
        if (owner == null) {
            sp.sendSystemMessage(Component.literal("§cКарта недействительна!"));
            return false;
        }
        if (!owner.equals(sp.getUUID())) {
            sp.sendSystemMessage(Component.literal("§cВы не можете снимать деньги с чужой карты!"));
            return false;
        }

        var bank = BankSystem.get(sp.level());
        var account = bank.getAccount(owner);
        if (account == null) {
            sp.sendSystemMessage(Component.literal("§cСчёт не найден"));
            return false;
        }

        // ПРОВЕРКА НА БЛОКИРОВКУ СЧЁТА
        if (account.isFrozen()) {
            sp.sendSystemMessage(Component.literal("§c✖ Ваш счёт заблокирован!"));
            String info = account.getFrozenInfo();
            if (info != null) {
                String[] lines = info.split("\n");
                for (String line : lines) {
                    sp.sendSystemMessage(Component.literal(line));
                }
            }
            return false;
        }

        // Снимаем со счёта в наличные
        if (EconomyUtils.withdrawFromBank(sp, rubles)) {
            updateBalance(sp);
            return true;
        }
        
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player p, int idx) {
        Slot slot = slots.get(idx);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (idx == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BankCardItem) {
        if (!moveItemStackTo(stack, 0, 1, false))
            return ItemStack.EMPTY;
        } else {    
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player p) { return true; }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide) {
            ItemStack card = cardContainer.removeItemNoUpdate(0);
            if (!card.isEmpty()) {
                p.getInventory().placeItemBackInInventory(card);
            }
        }
    }
}