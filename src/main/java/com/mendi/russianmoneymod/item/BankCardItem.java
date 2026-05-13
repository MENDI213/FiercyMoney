package com.mendi.russianmoneymod.item;

import com.mendi.russianmoneymod.bank.BankSystem;
import com.mendi.russianmoneymod.util.ItemNbtHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

public class BankCardItem extends Item {
    private static final String OWNER_TAG = "OwnerUUID";
    private static final String ACCOUNT_ID_TAG = "AccountId";
    private static final String CARD_NUMBER_TAG = "CardNumber";
    private static final String VALID_TAG = "IsValid";

    public BankCardItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            UUID owner = getOwner(stack);
            if (owner == null) {
                player.sendSystemMessage(Component.literal("§cКарта повреждена."));
                return InteractionResultHolder.fail(stack);
            }
            if (!owner.equals(player.getUUID())) {
                player.sendSystemMessage(Component.literal("§cЭта карта принадлежит другому!"));
                return InteractionResultHolder.fail(stack);
            }
            var account = BankSystem.get(sp.level()).getAccount(owner);
            if (account != null) {
                player.sendSystemMessage(Component.literal("§6=== Банковская карта ==="));
                player.sendSystemMessage(Component.literal("§fБаланс: §a" + account.getBalance() + "₽"));
            } else {
                player.sendSystemMessage(Component.literal("§cСчет не найден!"));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!isValidCard(stack)) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§c§l⚠ НЕАКТИВНАЯ КАРТА"));
            tooltip.add(Component.literal("§7Эта карта не работает!"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§e┌─────────────────────┐"));
            tooltip.add(Component.literal("§e│ Как получить карту: │"));
            tooltip.add(Component.literal("§e├─────────────────────┤"));
            tooltip.add(Component.literal("§e│ §f1. Создайте счет:  §e│"));
            tooltip.add(Component.literal("§e│ §a/createaccount     §e│"));
            tooltip.add(Component.literal("§e├─────────────────────┤"));
            tooltip.add(Component.literal("§e│ §f2. Получите карту: §e│"));
            tooltip.add(Component.literal("§e│ §a/issuecard         §e│"));
            tooltip.add(Component.literal("§e└─────────────────────┘"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§7Обратитесь к администратору"));
        } else {
            UUID owner = getOwner(stack);
            String cardNumber = getCardNumber(stack);
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§a§l✓ КАРТА АКТИВИРОВАНА"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§f┌────────────────────┐"));
            tooltip.add(Component.literal("§f│ §7Номер карты:      §f│"));
            tooltip.add(Component.literal("§f│ §e" + cardNumber + " §f│"));
            tooltip.add(Component.literal("§f├────────────────────┤"));
            tooltip.add(Component.literal("§f│ §7Владелец: " + (owner != null ? "§aID: " + owner.toString().substring(0, 8) + "..." : "§cНеизвестен") + " §f│"));
            tooltip.add(Component.literal("§f└────────────────────┘"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§e§lПКМ §7чтобы проверить баланс"));
            tooltip.add(Component.literal("§7Используйте в банкомате для операций"));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override public boolean isFoil(ItemStack stack) { return isValidCard(stack); }

    public static void setOwner(ItemStack stack, UUID ownerId) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        tag.putUUID(OWNER_TAG, ownerId);
        tag.putBoolean(VALID_TAG, true);
        ItemNbtHelper.saveTag(stack, tag);
    }

    public static UUID getOwner(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
    }

    public static boolean isValidCard(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.getBoolean(VALID_TAG) && tag.hasUUID(OWNER_TAG);
    }

    public static String getAccountId(ItemStack stack) {
        return ItemNbtHelper.getTag(stack).getString(ACCOUNT_ID_TAG);
    }

    public static void setAccountId(ItemStack stack, String accountId) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        tag.putString(ACCOUNT_ID_TAG, accountId);
        tag.putBoolean(VALID_TAG, true);
        ItemNbtHelper.saveTag(stack, tag);
    }

    public static String getCardNumber(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        if (!tag.contains(CARD_NUMBER_TAG)) {
            tag.putString(CARD_NUMBER_TAG, generateCardNumber());
            ItemNbtHelper.saveTag(stack, tag);
        }
        return tag.getString(CARD_NUMBER_TAG);
    }

    private static String generateCardNumber() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append((int)(Math.random() * 10));
            if ((i+1) % 4 == 0 && i != 15) sb.append(" ");
        }
        return sb.toString();
    }
}