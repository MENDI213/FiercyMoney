package com.mendi.russianmoneymod.core.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class NPCRemoverItem extends Item {

    public NPCRemoverItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                  LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;

        // Проверка прав (OP 2+)
        if (!serverPlayer.hasPermissions(2)) {
            serverPlayer.sendSystemMessage(Component.literal("§c✖ У вас нет прав на использование этого предмета!"));
            return InteractionResult.FAIL;
        }

        // Сохраняем имя и позицию до удаления
        String entityName = target.getCustomName() != null ?
                target.getCustomName().getString() : target.getType().getDescription().getString();
        double x = target.getX();
        double y = target.getY();
        double z = target.getZ();

        // ===== ФОРСИРОВАННОЕ УДАЛЕНИЕ =====

        // 1. Сначала пробуем remove с причиной DISCARDED
        target.remove(Entity.RemovalReason.DISCARDED);

        // 2. Если всё ещё жив - пробуем discard
        if (target.isAlive()) {
            target.discard();
        }

        // 3. Если всё ещё жив - пробуем kill (принудительное убийство)
        if (target.isAlive()) {
            target.kill();
        }

        // 4. Если всё ещё жив - пробуем setHealth(0)
        if (target.isAlive()) {
            target.setHealth(0);
            target.discard();
        }

        // 5. Если всё ещё жив - удаляем через уровень
        if (target.isAlive()) {
            // В 1.21.1 используем remove с причиной KILLED
            target.remove(Entity.RemovalReason.KILLED);
        }

        // 6. Последний способ - телепортируем в void и удаляем
        if (target.isAlive()) {
            target.teleportTo(0, -1000, 0);
            target.setHealth(0);
            target.remove(Entity.RemovalReason.DISCARDED);
        }

        // Эффекты удаления
        for (int i = 0; i < 30; i++) {
            player.level().addParticle(
                    ParticleTypes.POOF,
                    x + (Math.random() - 0.5) * 2,
                    y + 0.5 + Math.random() * 2,
                    z + (Math.random() - 0.5) * 2,
                    0, 0.1, 0
            );
        }
        player.level().playSound(null,
                net.minecraft.core.BlockPos.containing(x, y, z),
                SoundEvents.FIRE_EXTINGUISH,
                SoundSource.PLAYERS, 1.0F, 1.0F);

        serverPlayer.sendSystemMessage(Component.literal("§a✓ Сущность §e" + entityName + " §aудалена!"));

        // Уменьшаем количество предметов (если не креатив)
        if (!player.isCreative()) {
            stack.shrink(1);
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§6§l🧹 УДАЛИТЕЛЬ СУЩНОСТЕЙ"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§f┌────────────────────────────────────┐"));
        tooltip.add(Component.literal("§f│ §7Использование:                     §f│"));
        tooltip.add(Component.literal("§f│ §e1. §fВозьмите предмет в руку       §f│"));
        tooltip.add(Component.literal("§f│ §e2. §fНажмите ПКМ по любой сущности §f│"));
        tooltip.add(Component.literal("§f│ §e3. §fСущность будет удалена         §f│"));
        tooltip.add(Component.literal("§f├────────────────────────────────────┤"));
        tooltip.add(Component.literal("§f│ §c§l⚠ ВНИМАНИЕ:                       §f│"));
        tooltip.add(Component.literal("§f│ §c• Удаляет ЛЮБЫХ существ            §f│"));
        tooltip.add(Component.literal("§f│ §c• Требуются права OP 2+           §f│"));
        tooltip.add(Component.literal("§f│ §c• Необратимое действие            §f│"));
        tooltip.add(Component.literal("§f└────────────────────────────────────┘"));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}