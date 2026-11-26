package com.mendi.russianmoneymod.passport;

import com.mendi.russianmoneymod.RussianMoneyMod;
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

public class PassportItem extends Item {
    private static final String OWNER_TAG = "PassportOwner";
    private static final String ISSUED_TAG = "PassportIssued";

    public PassportItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            CompoundTag tag = ItemNbtHelper.getTag(stack);
            if (!tag.hasUUID(OWNER_TAG)) {
                sp.sendSystemMessage(Component.literal("§c✖ Паспорт не привязан к владельцу!"));
                return InteractionResultHolder.fail(stack);
            }
            
            UUID ownerId = tag.getUUID(OWNER_TAG);
            
            if (!ownerId.equals(player.getUUID())) {
                sp.sendSystemMessage(Component.literal("§c✖ Этот паспорт принадлежит другому игроку!"));
                return InteractionResultHolder.fail(stack);
            }
            
            PassportManager pm = PassportManager.get(level);
            PassportData data = pm.getOrCreate(ownerId, player.getName().getString());
            pm.syncFromSystems(sp);
            
            // Показываем паспорт в чате
            String info = data.getFormattedInfo();
            sp.sendSystemMessage(Component.literal(info));
        }
        
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        
        if (tag.hasUUID(OWNER_TAG)) {
            UUID ownerId = tag.getUUID(OWNER_TAG);
            String ownerName = "Неизвестно";
            
            if (RussianMoneyMod.getServer() != null) {
                var player = RussianMoneyMod.getServer().getPlayerList().getPlayer(ownerId);
                if (player != null) {
                    ownerName = player.getName().getString();
                }
            }
            
            long issued = tag.getLong(ISSUED_TAG);
            String date = new java.text.SimpleDateFormat("dd.MM.yyyy").format(new java.util.Date(issued));
            
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§6§l📋 ПАСПОРТ"));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§7Владелец: §e" + ownerName));
            tooltip.add(Component.literal("§7Дата выдачи: §e" + date));
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§eПКМ §7чтобы открыть паспорт"));
        } else {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§c§l⚠ ПАСПОРТ НЕ АКТИВИРОВАН"));
            tooltip.add(Component.literal("§7Обратитесь к администратору для получения"));
        }
        
        super.appendHoverText(stack, context, tooltip, flag);
    }

    public static ItemStack createForPlayer(ServerPlayer player) {
        ItemStack stack = new ItemStack(ModItems.PASPORT.get());
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        tag.putUUID(OWNER_TAG, player.getUUID());
        tag.putLong(ISSUED_TAG, System.currentTimeMillis());
        ItemNbtHelper.saveTag(stack, tag);
        return stack;
    }

    public static UUID getOwner(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        if (tag.hasUUID(OWNER_TAG)) {
            return tag.getUUID(OWNER_TAG);
        }
        return null;
    }

    public static boolean isValid(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.hasUUID(OWNER_TAG);
    }
}