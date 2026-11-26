package com.mendi.russianmoneymod.bank.item;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.core.util.ItemNbtHelper;
import com.mendi.russianmoneymod.items.ModItems;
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

    private static final String CARD_TYPE_TAG = "CardType";
    private static final String OWNER_TAG = "OwnerUUID";
    private static final String CARD_NUMBER_TAG = "CardNumber";
    private static final String VALID_TAG = "IsValid";

    public BankCardItem(Properties properties) {
        super(properties);
    }

    // ===== ПОЛУЧЕНИЕ ДАННЫХ КАРТЫ =====
    public static String getCardType(ItemStack stack) {
        return ItemNbtHelper.getTag(stack).getString(CARD_TYPE_TAG);
    }

    public static UUID getOwner(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
    }

    public static boolean isValidCard(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.getBoolean(VALID_TAG) && tag.hasUUID(OWNER_TAG);
    }

    public static String getCardNumber(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        if (!tag.contains(CARD_NUMBER_TAG)) {
            tag.putString(CARD_NUMBER_TAG, generateCardNumber());
            ItemNbtHelper.saveTag(stack, tag);
        }
        return tag.getString(CARD_NUMBER_TAG);
    }

    // ===== СОЗДАНИЕ КАРТЫ =====
    public static ItemStack createCard(String cardType, UUID ownerId) {
        ItemStack stack;
        switch (cardType) {
            case "Gold":
                stack = new ItemStack(ModItems.BANK_CARD_GOLD.get());
                break;
            case "Platinum":
                stack = new ItemStack(ModItems.BANK_CARD_PLATINUM.get());
                break;
            default:
                stack = new ItemStack(ModItems.BANK_CARD_STANDART.get());
                break;
        }
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        tag.putString(CARD_TYPE_TAG, cardType);
        tag.putUUID(OWNER_TAG, ownerId);
        tag.putBoolean(VALID_TAG, true);
        tag.putString(CARD_NUMBER_TAG, generateCardNumber());
        ItemNbtHelper.saveTag(stack, tag);
        return stack;
    }

    public static void setOwner(ItemStack stack, UUID ownerId) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        tag.putUUID(OWNER_TAG, ownerId);
        tag.putBoolean(VALID_TAG, true);
        ItemNbtHelper.saveTag(stack, tag);
    }

    // ===== ИСПОЛЬЗОВАНИЕ КАРТЫ (ПКМ) =====
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (!isValidCard(stack)) {
                sp.sendSystemMessage(Component.literal("§c✖ Карта недействительна!"));
                return InteractionResultHolder.fail(stack);
            }

            UUID owner = getOwner(stack);
            if (owner == null || !owner.equals(player.getUUID())) {
                sp.sendSystemMessage(Component.literal("§c✖ Эта карта принадлежит другому игроку!"));
                return InteractionResultHolder.fail(stack);
            }

            // Получаем данные банка
            var bank = com.mendi.russianmoneymod.bank.data.BankSystem.get(level);
            var account = bank.getAccount(owner);
            
            // Считаем наличные в инвентаре
            int cash = 0;
            for (ItemStack item : player.getInventory().items) {
                cash += com.mendi.russianmoneymod.core.util.EconomyUtils.getValue(item) * item.getCount();
            }

            String type = getCardType(stack);
            String color = switch (type) {
                case "Gold" -> "§6";
                case "Platinum" -> "§b";
                default -> "§7";
            };

            sp.sendSystemMessage(Component.literal(""));
            sp.sendSystemMessage(Component.literal(color + "✦ " + type + " КАРТА ✦"));
            if (account != null) {
                sp.sendSystemMessage(Component.literal(String.format("§7На счету: §a%,d₽", account.getBalance())));
            } else {
                sp.sendSystemMessage(Component.literal("§7На счету: §cНет счета"));
            }
            sp.sendSystemMessage(Component.literal(String.format("§7Наличные: §a%,d₽", cash)));
            sp.sendSystemMessage(Component.literal(String.format("§7Всего: §e%,d₽", (account != null ? account.getBalance() : 0) + cash)));
            //sp.sendSystemMessage(Component.literal("§f §7Номер карты: §e" + getCardNumber(stack)));
            sp.sendSystemMessage(Component.literal(""));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
}

    // ===== TOOLTIP =====
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!isValidCard(stack)) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§c§l⚠ НЕАКТИВНАЯ КАРТА"));
            tooltip.add(Component.literal("§7Обратитесь к администратору"));
            return;
        }

        String type = getCardType(stack);
        String color = switch (type) {
            case "Gold" -> "§6";
            case "Platinum" -> "§b";
            default -> "§7";
        };
        UUID owner = getOwner(stack);

        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal(color + "✦ " + type + " КАРТА ✦"));
        tooltip.add(Component.literal(""));

        if (owner != null) {
            String ownerName = "Неизвестно";
            if (RussianMoneyMod.getServer() != null) {
                var player = RussianMoneyMod.getServer().getPlayerList().getPlayer(owner);
                if (player != null) ownerName = player.getName().getString();
            }
            tooltip.add(Component.literal("§7Владелец: §e" + ownerName));
        }

        tooltip.add(Component.literal("§7Номер: §e" + getCardNumber(stack)));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§eПКМ §7чтобы проверить карту"));
        tooltip.add(Component.literal("§7Используйте в банкомате для операций"));

        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isValidCard(stack) && !getCardType(stack).equals("Standart");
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