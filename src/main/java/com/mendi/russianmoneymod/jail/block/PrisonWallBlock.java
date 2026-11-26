package com.mendi.russianmoneymod.jail.block;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.jail.item.LockpickItem;
import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.jail.data.JailSystem;
import com.mendi.russianmoneymod.core.config.PrisonConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;

import java.util.*;

public class PrisonWallBlock extends Block {
    private static final Random RANDOM = new Random();
    
    // Свойство для хранения прогресса разрушения
    public static final IntegerProperty PROGRESS = IntegerProperty.create("progress", 0, 100); // До 100%
    
    // Храним кто сейчас ломает каждый блок
    private static final Map<BlockPos, UUID> breakingPlayers = new HashMap<>();
    
    // АНТИЧИТ: храним время последнего клика каждого игрока
    private static final Map<UUID, Long> lastClickTime = new HashMap<>();
    // АНТИЧИТ: счетчик подозрительных кликов
    private static final Map<UUID, Integer> suspiciousClicks = new HashMap<>();
    // АНТИЧИТ: время бана (временного)
    private static final Map<UUID, Long> banUntil = new HashMap<>();
    
    public PrisonWallBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PROGRESS, 0));
    }
    
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PROGRESS);
    }
    
    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide) return;
        if (!(player instanceof ServerPlayer sp)) return;
        
        // Проверяем, что игрок в тюрьме
        if (!JailSystem.get(level).isInJail(sp.getUUID())) {
            sp.displayClientMessage(
                Component.literal("§c✖ Эта стена работает только в тюрьме!"),
                true
            );
            return;
        }
        
        // ===== АНТИЧИТ ПРОВЕРКИ =====
        if (!antiCheatCheck(sp)) {
            return;
        }
        
        PrisonConfig config = PrisonConfig.get(level);
        UUID playerId = sp.getUUID();
        UUID currentBreaker = breakingPlayers.get(pos);
        
        // Получаем текущий прогресс из состояния блока
        int currentProgress = state.getValue(PROGRESS);
        
        // Если блок ломает другой игрок
        if (currentBreaker != null && !currentBreaker.equals(playerId)) {
            sp.displayClientMessage(
                Component.literal("§c✖ Блок уже ломает игрок: §e" + sp.getServer().getPlayerList().getPlayer(currentBreaker).getName().getString()),
                true
            );
            return;
        }
        
        // Если никто не ломал - записываем этого игрока
        if (currentBreaker == null) {
            breakingPlayers.put(pos, playerId);
        }
        
        // Увеличиваем прогресс (один клик = 100% / config.getClicksNeeded())
        int increment = 100 / config.getClicksNeeded();
        int newProgress = Math.min(currentProgress + increment, 100);
        
        // Обновляем состояние блока
        level.setBlock(pos, state.setValue(PROGRESS, newProgress), 3);
        
        // Показываем прогресс
        String progressBar = getProgressBar(newProgress);
        sp.displayClientMessage(
            Component.literal("§e⛏ Прогресс: " + progressBar + " §7(" + newProgress + "%)"),
            true
        );
        
        // Звук удара
        level.playSound(null, pos,
            net.minecraft.sounds.SoundEvents.STONE_HIT,
            net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1.0F);
        
        // Частицы
        ((ServerLevel)level).sendParticles(
            net.minecraft.core.particles.ParticleTypes.CRIT,
            pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
            3, 0.2, 0.2, 0.2, 0.1
        );
        
        // Если достигли 100% - блок ломается
        if (newProgress >= 100) {
            playerDestroy(level, player, pos, state, null, player.getMainHandItem());
        }
        
        super.attack(state, level, pos, player);
    }
    
    // ===== АНТИЧИТ СИСТЕМА =====
    private boolean antiCheatCheck(ServerPlayer player) {
        UUID playerId = player.getUUID();
        long currentTime = System.currentTimeMillis();
        
        // Проверка на бан
        if (banUntil.containsKey(playerId)) {
            long banTime = banUntil.get(playerId);
            if (currentTime < banTime) {
                long remaining = (banTime - currentTime) / 1000;
                player.displayClientMessage(
                    Component.literal("§c§l⚠ ВЫ ЗАБЛОКИРОВАНЫ НА " + remaining + " СЕК ЗА ИСПОЛЬЗОВАНИЕ АВТОКЛИКЕРА!"),
                    true
                );
                return false;
            } else {
                banUntil.remove(playerId);
                suspiciousClicks.remove(playerId);
            }
        }
        
        PrisonConfig config = PrisonConfig.get(player.level());
        int cooldownMs = config.getCooldownMs();
        
        // Проверка на слишком быстрые клики
        if (lastClickTime.containsKey(playerId)) {
            long lastClick = lastClickTime.get(playerId);
            long timeSinceLastClick = currentTime - lastClick;
            
            // Если клик быстрее чем положено
            if (timeSinceLastClick < cooldownMs) {
                int sus = suspiciousClicks.getOrDefault(playerId, 0) + 1;
                suspiciousClicks.put(playerId, sus);
                
                // Если слишком много подозрительных кликов - бан на время
                if (sus >= 5) {
                    banUntil.put(playerId, currentTime + 30000); // Бан на 30 секунд
                    suspiciousClicks.remove(playerId);
                    
                    player.sendSystemMessage(Component.literal(""));
                    player.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
                    player.sendSystemMessage(Component.literal("§c§l║    АВТОКЛИКЕР ОБНАРУЖЕН!   ║"));
                    player.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
                    player.sendSystemMessage(Component.literal(" §fВы заблокированы на §c30 сек"));
                    player.sendSystemMessage(Component.literal(""));
                    
                    RussianMoneyMod.LOGGER.warn("Игрок {} забанен за автокликер!", player.getName().getString());
                } else {
                    player.displayClientMessage(
                        Component.literal("§c⚠ Слишком быстро! Подожди немного. (" + sus + "/5)"),
                        true
                    );
                }
                
                return false;
            } else {
                // Если все хорошо - уменьшаем счетчик подозрений
                int sus = suspiciousClicks.getOrDefault(playerId, 0);
                if (sus > 0) {
                    suspiciousClicks.put(playerId, sus - 1);
                }
            }
        }
        
        lastClickTime.put(playerId, currentTime);
        return true;
    }
    
    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable net.minecraft.world.level.block.entity.BlockEntity blockEntity, ItemStack tool) {
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            
            // Очищаем данные о ломании
            breakingPlayers.remove(pos);
            
            // Проверяем, что игрок в тюрьме
            if (!JailSystem.get(level).isInJail(sp.getUUID())) {
                sp.sendSystemMessage(Component.literal("§c✖ Вы не в тюрьме!"));
                level.setBlock(pos, state.setValue(PROGRESS, 0), 3);
                return;
            }
            
            PrisonConfig config = PrisonConfig.get(level);
            
            // Получаем индивидуальный шанс игрока
            int playerChance = config.getPlayerChance(sp.getUUID());
            
            // Шанс на выпадение отмычки
            if (RANDOM.nextInt(100) < playerChance) {
                // Проверяем, есть ли уже отмычка в инвентаре
                if (!hasLockpick(sp)) {
                    ItemStack lockpick = com.mendi.russianmoneymod.jail.item.LockpickItem.createValidLockpick(sp.getUUID());
                    
                    if (!sp.getInventory().add(lockpick)) {
                        sp.drop(lockpick, false);
                    }
                    
                    // КРУТОЕ СООБЩЕНИЕ
                    sp.sendSystemMessage(Component.literal(""));
                    sp.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
                    sp.sendSystemMessage(Component.literal("§a§l║     НАЙДЕНА ОТМЫЧКА!     ║"));
                    sp.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
                    sp.sendSystemMessage(Component.literal(" §fШанс: §a" + playerChance + "%"));
                    sp.sendSystemMessage(Component.literal(" §fКликов нужно: §e" + config.getClicksNeeded()));
                    sp.sendSystemMessage(Component.literal(" §fИспользуй на тюремной двери!"));
                    sp.sendSystemMessage(Component.literal(""));
                    
                    // Эффекты
                    sp.level().playSound(null, sp.blockPosition(),
                        net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                    
                    for (int i = 0; i < 20; i++) {
                        ((ServerLevel)level).sendParticles(
                            net.minecraft.core.particles.ParticleTypes.FIREWORK,
                            pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                            1, 0.5, 0.5, 0.5, 0.1
                        );
                    }
                } else {
                    sp.sendSystemMessage(Component.literal("§e⚠ У вас уже есть отмычка!"));
                    
                    // Эффект предупреждения
                    sp.level().playSound(null, sp.blockPosition(),
                        net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.0F);
                }
            } else {
                // СООБЩЕНИЕ О ПРОВАЛЕ
                sp.sendSystemMessage(Component.literal("§c✖ Отмычка не выпала §7(шанс " + playerChance + "%)"));
                
                // Эффект провала
                sp.level().playSound(null, sp.blockPosition(),
                    net.minecraft.sounds.SoundEvents.VILLAGER_NO,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.0F);
                
                for (int i = 0; i < 5; i++) {
                    ((ServerLevel)level).sendParticles(
                        net.minecraft.core.particles.ParticleTypes.SMOKE,
                        pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
                        1, 0.2, 0.2, 0.2, 0.1
                    );
                }
            }
            
            // Восстанавливаем блок с нулевым прогрессом
            level.setBlock(pos, state.setValue(PROGRESS, 0), 3);
        }
    }
    
    // При выгрузке чанка или удалении блока - очищаем данные
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide) {
            breakingPlayers.remove(pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
    
    private String getProgressBar(int progress) {
        int segments = 20; // 20 сегментов в прогресс-баре
        int filledSegments = (progress * segments) / 100;
        
        StringBuilder bar = new StringBuilder();
        for (int i = 0; i < segments; i++) {
            if (i < filledSegments) {
                bar.append("§a█");
            } else {
                bar.append("§7█");
            }
        }
        return bar.toString();
    }
    
    private boolean hasLockpick(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() == ModItems.LOCKPICK.get() && LockpickItem.isValidLockpick(stack, player)) {
                return true;
            }
        }
        // Проверяем руку
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.getItem() == ModItems.LOCKPICK.get() && LockpickItem.isValidLockpick(mainHand, player)) {
            return true;
        }
        return false;
    }
    
    public static void addSuccessfulEscape(ServerPlayer player) {
        PrisonConfig config = PrisonConfig.get(player.level());
        config.addPlayerEscape(player.getUUID());
        
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§a§l║    ШАНС УВЕЛИЧЕН!         ║"));
        player.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
        player.sendSystemMessage(Component.literal(" §fТеперь: §a" + config.getPlayerChance(player.getUUID()) + "%"));
        player.sendSystemMessage(Component.literal(""));
    }
    
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int clicksNeeded = 20;
        int baseChance = 20;
        int maxChance = 60;
        int cooldownMs = 300;

        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§c§l⛓️ ТЮРЕМНАЯ СТЕНА ⛓️"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
        tooltip.add(Component.literal("§f│ §7Кликай ЛКМ по блоку:              §f│"));
        tooltip.add(Component.literal("§f│   §e▪ §fНужно кликов: §c" + clicksNeeded + "     §f│"));
        tooltip.add(Component.literal("§f│   §e▪ §fЗадержка: §c" + (cooldownMs/1000.0) + " сек    §f│"));
        tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
        tooltip.add(Component.literal("§f│ §e▪ §fБазовый шанс: §a" + baseChance + "%      §f│"));
        tooltip.add(Component.literal("§f│ §e▪ §fМакс. шанс: §a" + maxChance + "%        §f│"));
        tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
        tooltip.add(Component.literal("§f│ §c§lЗАЩИТА ОТ АВТОКЛИКЕРА:           §f│"));
        tooltip.add(Component.literal("§f│   §7- Слишком быстрые клики         §f│"));
        tooltip.add(Component.literal("§f│   §7- Бан на 30 сек при 5 нарушениях§f│"));
        tooltip.add(Component.literal("§f└────────────────────────────────────┘"));

        super.appendHoverText(stack, context, tooltip, flag);
    }
}