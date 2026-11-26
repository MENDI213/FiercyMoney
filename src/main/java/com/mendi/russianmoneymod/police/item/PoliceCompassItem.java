package com.mendi.russianmoneymod.police.item;

import com.mendi.russianmoneymod.core.util.ItemNbtHelper;
import com.mendi.russianmoneymod.items.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.UUID;

public class PoliceCompassItem extends Item {
    private static final String TARGET_UUID_TAG = "TargetUUID";
    private static final String TARGET_NAME_TAG = "TargetName";

    public PoliceCompassItem(Properties properties) { super(properties); }

    public static ItemStack createForTarget(UUID targetId, String targetName) {
        ItemStack stack = new ItemStack(ModItems.POLICE_COMPASS.get());
        CompoundTag tag = new CompoundTag();
        tag.putUUID(TARGET_UUID_TAG, targetId);
        tag.putString(TARGET_NAME_TAG, targetName);
        ItemNbtHelper.saveTag(stack, tag);
        return stack;
    }

    public static UUID getTargetUUID(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.hasUUID(TARGET_UUID_TAG) ? tag.getUUID(TARGET_UUID_TAG) : null;
    }

    public static String getTargetName(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return tag.contains(TARGET_NAME_TAG) ? tag.getString(TARGET_NAME_TAG) : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String name = getTargetName(stack);
        if (name != null) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("§7Отслеживает: §e" + name));
        } else {
            tooltip.add(Component.literal("§7Не настроен"));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}