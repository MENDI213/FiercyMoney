package com.mendi.russianmoneymod.police.item;

import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import com.mendi.russianmoneymod.police.search.SearchSecurity;
import com.mendi.russianmoneymod.core.util.ItemNbtHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

public class HandcuffsItem extends Item {
    private static final String BOUND_PLAYER_TAG = "BoundPlayer";
    private static final String BOUND_PLAYER_NAME = "BoundPlayerName";

    public HandcuffsItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                  LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;

        if (!(player instanceof ServerPlayer officer)) return InteractionResult.PASS;
        if (!(target instanceof ServerPlayer suspect)) return InteractionResult.PASS;

        // ===== ПРОВЕРКА ПРАВ ДЛЯ НАДЕВАНИЯ НАРУЧНИКОВ =====
        String error = SearchSecurity.validateCuff(officer, suspect);
        if (error != null) {
            officer.sendSystemMessage(Component.literal(error));
            return InteractionResult.FAIL;
        }

        // Если уже в наручниках - говорим об этом
        if (HandcuffManager.isCuffed(suspect)) {
            officer.sendSystemMessage(Component.literal("§c✖ Игрок уже в наручниках!"));
            return InteractionResult.FAIL;
        }

        // Надеваем наручники
        HandcuffManager.cuffSuspect(officer, suspect);

        officer.level().playSound(null, officer.blockPosition(),
            net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_CHAIN.value(),
            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);

        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && player instanceof ServerPlayer officer) {
            player.displayClientMessage(
                Component.literal("§7Наручники: ПКМ по игроку — надеть. Снятие — ключом."), true);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§7Полицейское снаряжение"));
        tooltip.add(Component.literal(""));

        tooltip.add(Component.literal("§a✓ Готовы к использованию"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§eПКМ по игроку§7 — надеть"));
        tooltip.add(Component.literal("§eКлюч§7 — снять"));
        tooltip.add(Component.literal("§7(только на смене)"));

        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    private static CompoundTag getTag(ItemStack stack) {
        return ItemNbtHelper.getTag(stack);
    }

    private static void saveTag(ItemStack stack, CompoundTag tag) {
        ItemNbtHelper.saveTag(stack, tag);
    }

    public static void setBoundPlayer(ItemStack stack, ServerPlayer suspect) {
        CompoundTag tag = getTag(stack);
        tag.putUUID(BOUND_PLAYER_TAG, suspect.getUUID());
        tag.putString(BOUND_PLAYER_NAME, suspect.getName().getString());
        saveTag(stack, tag);
    }

    public static boolean hasBoundPlayer(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag.contains(BOUND_PLAYER_TAG);
    }

    public static UUID getBoundPlayer(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        if (tag.contains(BOUND_PLAYER_TAG)) {
            return tag.getUUID(BOUND_PLAYER_TAG);
        }
        return null;
    }

    public static String getBoundPlayerName(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        return tag.contains(BOUND_PLAYER_NAME) ? tag.getString(BOUND_PLAYER_NAME) : null;
    }

    public static void clearBoundPlayer(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        tag.remove(BOUND_PLAYER_TAG);
        tag.remove(BOUND_PLAYER_NAME);
        saveTag(stack, tag);
    }
}