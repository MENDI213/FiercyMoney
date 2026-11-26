package com.mendi.russianmoneymod.jobs.event;

import com.mendi.russianmoneymod.blocks.ModBlocks;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.core.util.EconomyUtils;
import com.mendi.russianmoneymod.core.util.ItemNbtHelper;
import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.jobs.data.LoaderProgressManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;

@EventBusSubscriber(modid = "russianmoneymod")
public class LoaderJob {
    private static final String JOB_TAG = "russianmoney_loader";
    private static final String HAS_JOB_TAG = "rm_has_loader_job";
    private static final String CARGO_TAG = "russianmoney_cargo";
    private static final Map<UUID, ItemStack> activeCargos = new HashMap<>();

    @SubscribeEvent
    public static void onNpcInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager)) return;
        if (!villager.getTags().contains(JOB_TAG)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        var data = player.getPersistentData();

        if (data.getBoolean(HAS_JOB_TAG)) {
            // Завершение смены
            int earned = data.getInt("rm_earned_money");
            if (earned > 0) {
                EconomyUtils.giveMoneyItems(player, earned);
                player.sendSystemMessage(Component.literal("§a✓ Смена завершена! +§6" + earned + "₽"));
            } else {
                player.sendSystemMessage(Component.literal("§7Смена завершена"));
            }
            data.putBoolean(HAS_JOB_TAG, false);
            data.putInt("rm_earned_money", 0);
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            activeCargos.remove(player.getUUID());

            // ---- УБРАЛ ЛИШНЮЮ ИНФОРМАЦИЮ, ОСТАВИЛ ТОЛЬКО УРОВЕНЬ ----
            LoaderProgressManager mgr = LoaderProgressManager.get(player.level());
            int level = mgr.getLevel(player.getUUID());
            int boxes = mgr.getBoxesInLevel(player.getUUID());
            int maxLevel = ServerConfig.COMMON.loader.maxLevel.get();
            List<? extends Integer> req = ServerConfig.COMMON.loader.levelUpRequirements.get();
            
            if (level >= maxLevel) {
                player.sendSystemMessage(Component.literal("§7Ваш уровень: §e" + level + " §7(МАКСИМУМ)"));
            } else if (level - 1 < req.size()) {
                int needed = req.get(level - 1);
                player.sendSystemMessage(Component.literal("§7Ваш уровень: §e" + level + " §7| Прогресс: §e" + boxes + "/" + needed));
            }
        } else {
            // Начало смены
            data.putBoolean(HAS_JOB_TAG, true);
            data.putInt("rm_earned_money", 0);
            player.displayClientMessage(Component.literal("§a✓ Работа начата! §7→ §fВозьми ящик на §c[СТАРТ]"), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1.0F, 1.0F);

            // Показываем уровень при начале работы
            LoaderProgressManager mgr = LoaderProgressManager.get(player.level());
            int level = mgr.getLevel(player.getUUID());
            int maxLevel = ServerConfig.COMMON.loader.maxLevel.get();
            List<? extends Integer> req = ServerConfig.COMMON.loader.levelUpRequirements.get();
            
            if (level >= maxLevel) {
                player.sendSystemMessage(Component.literal("§6§lВаш уровень: §e" + level + " §7(МАКСИМУМ)"));
            } else if (level - 1 < req.size()) {
                int needed = req.get(level - 1);
                player.sendSystemMessage(Component.literal("§6§lВаш уровень: §e" + level + " §7| До коробок до следующего уровня: §e" + (needed - mgr.getBoxesInLevel(player.getUUID()))));
            }
            
            if (level >= 3) {
                player.sendSystemMessage(Component.literal("§a✓ Вам доступна работа перевозчика!"));
                player.sendSystemMessage(Component.literal(" §e/loadertake §7- взять случайный заказ"));
            }
        }
    }

    // Остальные методы без изменений...
    @SubscribeEvent
    public static void onStartBlockClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.getPersistentData().getBoolean(HAS_JOB_TAG)) return;
        if (!player.level().getBlockState(event.getPos()).is(ModBlocks.LOADER_START.get())) return;

        if (playerHasAnyCargo(player)) {
            player.displayClientMessage(Component.literal("§c✖ У тебя уже есть ящик!"), true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }

        if (!player.getMainHandItem().isEmpty() && !isCargo(player.getMainHandItem())) {
            player.displayClientMessage(Component.literal("§c✖ Освободи руки для работы!"), true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }

        ItemStack cargo = new ItemStack(ModItems.CARGO_BOX.get());
        CompoundTag tag = ItemNbtHelper.getTag(cargo);
        tag.putBoolean(CARGO_TAG, true);
        tag.putUUID("LoaderUUID", player.getUUID());
        tag.putLong("PickupTime", System.currentTimeMillis());
        ItemNbtHelper.saveTag(cargo, tag);
        cargo.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lГруз"));

        player.setItemInHand(event.getHand(), cargo);
        activeCargos.put(player.getUUID(), cargo.copy());

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                Integer.MAX_VALUE, ServerConfig.COMMON.loader.slownessLevel.get(), false, false, false));

        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(Component.literal("§a✓ Ящик взят! §7→ §cНеси на финиш"), true);

        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    @SubscribeEvent
    public static void onEndBlockClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.getPersistentData().getBoolean(HAS_JOB_TAG)) return;
        if (!player.level().getBlockState(event.getPos()).is(ModBlocks.LOADER_END.get())) return;

        ItemStack held = player.getMainHandItem();
        if (isOurCargo(player, held)) {
            held.shrink(1);
            
            LoaderProgressManager mgr = LoaderProgressManager.get(player.level());
            int reward = mgr.addDeliveredBox(player.getUUID());
            
            // Проверка на достижение 3-го уровня
            if (reward == -3) {
                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("§6§l╔═══════════════════════════════════╗"));
                player.sendSystemMessage(Component.literal("§6§l║     ПОЗДРАВЛЯЕМ! 3-Й УРОВЕНЬ!     ║"));
                player.sendSystemMessage(Component.literal("§6§l╚═══════════════════════════════════╝"));
                player.sendSystemMessage(Component.literal(" §fВы достигли §e3-го уровня §fгрузчика!"));
                player.sendSystemMessage(Component.literal(" §fТеперь вам доступна работа §aПЕРЕВОЗЧИКА"));
                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal(" §e/loadertake §7- взять случайный заказ"));
                player.sendSystemMessage(Component.literal(" §e/loadercancel §7- отменить заказ"));
                player.sendSystemMessage(Component.literal(""));
                player.level().playSound(null, player.blockPosition(), 
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                return;
            }
            
            int total = player.getPersistentData().getInt("rm_earned_money") + reward;
            player.getPersistentData().putInt("rm_earned_money", total);

            if (!playerHasAnyCargo(player)) {
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }

            player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
            player.displayClientMessage(Component.literal("§a✓ +" + reward + "₽ §7| Всего: §e" + total + "₽"), true);

            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            ItemEntity itemEntity = event.getItemEntity();
            ItemStack picked = itemEntity.getItem();
            if (isCargo(picked)) {
                ItemStack original = activeCargos.get(player.getUUID());
                if (original != null && ItemStack.isSameItemSameComponents(original, picked)) {
                    // свой ящик
                } else {
                    player.displayClientMessage(Component.literal("§c✖ Чужой ящик!"), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player &&
                player.getMainHandItem().isEmpty() &&
                carryingCargo(player)) {
            player.displayClientMessage(Component.literal("§c✖ Нельзя выбросить ящик!"), true);
        }
    }

    private static boolean isCargo(ItemStack stack) {
        CompoundTag tag = ItemNbtHelper.getTag(stack);
        return !stack.isEmpty() && stack.is(ModItems.CARGO_BOX.get()) && tag.getBoolean(CARGO_TAG);
    }

    private static boolean isOurCargo(ServerPlayer player, ItemStack stack) {
        if (!isCargo(stack)) return false;
        ItemStack original = activeCargos.get(player.getUUID());
        return original != null && ItemStack.isSameItemSameComponents(original, stack) && stack.getCount() == 1;
    }

    private static boolean playerHasAnyCargo(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (isCargo(stack)) return true;
        }
        return isCargo(player.getMainHandItem()) || isCargo(player.getOffhandItem());
    }

    private static boolean carryingCargo(ServerPlayer player) {
        return isOurCargo(player, player.getMainHandItem()) || playerHasAnyCargo(player);
    }
}