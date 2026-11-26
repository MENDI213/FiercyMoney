package com.mendi.russianmoneymod.lottery.item;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.mendi.russianmoneymod.items.ModItems;

import java.util.List;
import java.util.Random;

public class LotteryTicketItem extends Item {
    private static final Random RANDOM = new Random();

    public enum TicketRarity { COMMON, RARE, EPIC, LEGENDARY }

    private final TicketRarity rarity;

    public LotteryTicketItem(Properties properties, TicketRarity rarity) {
        super(properties);
        this.rarity = rarity;
    }

    private int getPrice() {
        return switch (rarity) {
            case COMMON -> ServerConfig.COMMON.lottery.common.price.get();
            case RARE -> ServerConfig.COMMON.lottery.rare.price.get();
            case EPIC -> ServerConfig.COMMON.lottery.epic.price.get();
            case LEGENDARY -> ServerConfig.COMMON.lottery.legendary.price.get();
        };
    }

    private String getRarityName() {
        return switch (rarity) {
            case COMMON -> "§7Обычный билет";
            case RARE -> "§9Редкий билет";
            case EPIC -> "§5Эпический билет";
            case LEGENDARY -> "§6Легендарный билет";
        };
    }

    private int calculateWin() {
        double random = RANDOM.nextDouble();
        return switch (rarity) {
            case COMMON -> calculateCommonWin(random);
            case RARE -> calculateRareWin(random);
            case EPIC -> calculateEpicWin(random);
            case LEGENDARY -> calculateLegendaryWin(random);
        };
    }

    private int calculateCommonWin(double random) {
        double loseChance = ServerConfig.COMMON.lottery.common.loseChance.get();
        double win1Chance = ServerConfig.COMMON.lottery.common.win1Chance.get();
        double win2Chance = ServerConfig.COMMON.lottery.common.win2Chance.get();

        if (random < loseChance) return 0;
        random -= loseChance;

        if (random < win1Chance) return ServerConfig.COMMON.lottery.common.win1Amount.get();
        random -= win1Chance;

        if (random < win2Chance) return ServerConfig.COMMON.lottery.common.win2Amount.get();

        return ServerConfig.COMMON.lottery.common.win3Amount.get();
    }

    private int calculateRareWin(double random) {
        double loseChance = ServerConfig.COMMON.lottery.rare.loseChance.get();
        double win1Chance = ServerConfig.COMMON.lottery.rare.win1Chance.get();
        double win2Chance = ServerConfig.COMMON.lottery.rare.win2Chance.get();
        double win3Chance = ServerConfig.COMMON.lottery.rare.win3Chance.get();

        if (random < loseChance) return 0;
        random -= loseChance;

        if (random < win1Chance) return ServerConfig.COMMON.lottery.rare.win1Amount.get();
        random -= win1Chance;

        if (random < win2Chance) return ServerConfig.COMMON.lottery.rare.win2Amount.get();
        random -= win2Chance;

        if (random < win3Chance) return ServerConfig.COMMON.lottery.rare.win3Amount.get();

        return ServerConfig.COMMON.lottery.rare.win4Amount.get();
    }

    private int calculateEpicWin(double random) {
        double loseChance = ServerConfig.COMMON.lottery.epic.loseChance.get();
        double win1Chance = ServerConfig.COMMON.lottery.epic.win1Chance.get();
        double win2Chance = ServerConfig.COMMON.lottery.epic.win2Chance.get();
        double win3Chance = ServerConfig.COMMON.lottery.epic.win3Chance.get();
        double win4Chance = ServerConfig.COMMON.lottery.epic.win4Chance.get();

        if (random < loseChance) return 0;
        random -= loseChance;

        if (random < win1Chance) return ServerConfig.COMMON.lottery.epic.win1Amount.get();
        random -= win1Chance;

        if (random < win2Chance) return ServerConfig.COMMON.lottery.epic.win2Amount.get();
        random -= win2Chance;

        if (random < win3Chance) return ServerConfig.COMMON.lottery.epic.win3Amount.get();
        random -= win3Chance;

        if (random < win4Chance) return ServerConfig.COMMON.lottery.epic.win4Amount.get();

        return ServerConfig.COMMON.lottery.epic.win5Amount.get();
    }

    private int calculateLegendaryWin(double random) {
        double loseChance = ServerConfig.COMMON.lottery.legendary.loseChance.get();
        double win1Chance = ServerConfig.COMMON.lottery.legendary.win1Chance.get();
        double win2Chance = ServerConfig.COMMON.lottery.legendary.win2Chance.get();
        double win3Chance = ServerConfig.COMMON.lottery.legendary.win3Chance.get();
        double win4Chance = ServerConfig.COMMON.lottery.legendary.win4Chance.get();
        double win5Chance = ServerConfig.COMMON.lottery.legendary.win5Chance.get();

        if (random < loseChance) return 0;
        random -= loseChance;

        if (random < win1Chance) return ServerConfig.COMMON.lottery.legendary.win1Amount.get();
        random -= win1Chance;

        if (random < win2Chance) return ServerConfig.COMMON.lottery.legendary.win2Amount.get();
        random -= win2Chance;

        if (random < win3Chance) return ServerConfig.COMMON.lottery.legendary.win3Amount.get();
        random -= win3Chance;

        if (random < win4Chance) return ServerConfig.COMMON.lottery.legendary.win4Amount.get();
        random -= win4Chance;

        if (random < win5Chance) return ServerConfig.COMMON.lottery.legendary.win5Amount.get();

        return ServerConfig.COMMON.lottery.legendary.win6Amount.get();
    }

    private int getMaxWin() {
        return switch (rarity) {
            case COMMON -> ServerConfig.COMMON.lottery.common.win3Amount.get();
            case RARE -> ServerConfig.COMMON.lottery.rare.win4Amount.get();
            case EPIC -> ServerConfig.COMMON.lottery.epic.win5Amount.get();
            case LEGENDARY -> ServerConfig.COMMON.lottery.legendary.win6Amount.get();
        };
    }

    private double getWinChance() {
        return switch (rarity) {
            case COMMON -> 1.0 - ServerConfig.COMMON.lottery.common.loseChance.get();
            case RARE -> 1.0 - ServerConfig.COMMON.lottery.rare.loseChance.get();
            case EPIC -> 1.0 - ServerConfig.COMMON.lottery.epic.loseChance.get();
            case LEGENDARY -> 1.0 - ServerConfig.COMMON.lottery.legendary.loseChance.get();
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            player.sendSystemMessage(Component.literal(" §8🎫 " + getRarityName()));

            level.playSound(null, player.blockPosition(),
                SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                SoundSource.PLAYERS, 1.0F, 1.0F);

            int winAmount = calculateWin();

            if (winAmount > 0) {
                level.playSound(null, player.blockPosition(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);

                player.displayClientMessage(
                    Component.literal(" §a§l✔ §f+" + winAmount + "₽"), true);

                if (winAmount >= getMaxWin() * 0.9) {
                    player.displayClientMessage(
                        Component.literal(" §6§l⚡ ДЖЕКПОТ! +" + winAmount + "₽ ⚡"), true);

                    if (level instanceof ServerLevel sl) {
                        for (int i = 0; i < 20; i++) {
                            sl.sendParticles(ParticleTypes.FIREWORK,
                                player.getX() + (RANDOM.nextDouble() - 0.5) * 2,
                                player.getY() + RANDOM.nextDouble() * 2,
                                player.getZ() + (RANDOM.nextDouble() - 0.5) * 2,
                                1, 0, 0.1, 0, 0.1);
                        }
                    }
                }

                giveMoneyToPlayer(player, winAmount);
            } else {
                level.playSound(null, player.blockPosition(),
                    SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0F, 1.0F);

                player.displayClientMessage(
                    Component.literal(" §c§l✖ §fПроигрыш..."), true);
            }

            stack.shrink(1);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void giveMoneyToPlayer(Player player, int amount) {
        int remaining = amount;

        while (remaining >= 5000) {
            player.addItem(new ItemStack(ModItems.RUBLE_5000.get()));
            remaining -= 5000;
        }
        while (remaining >= 1000) {
            player.addItem(new ItemStack(ModItems.RUBLE_1000.get()));
            remaining -= 1000;
        }
        while (remaining >= 500) {
            player.addItem(new ItemStack(ModItems.RUBLE_500.get()));
            remaining -= 500;
        }
        while (remaining >= 200) {
            player.addItem(new ItemStack(ModItems.RUBLE_200.get()));
            remaining -= 200;
        }
        while (remaining >= 100) {
            player.addItem(new ItemStack(ModItems.RUBLE_100.get()));
            remaining -= 100;
        }
        while (remaining >= 50) {
            player.addItem(new ItemStack(ModItems.RUBLE_50.get()));
            remaining -= 50;
        }

        RussianMoneyMod.LOGGER.info("Игрок {} выиграл {}₽ в лотерее",
            player.getName().getString(), amount);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(getRarityName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§8⚡ Шанс выигрыша: §a" + Math.round(getWinChance() * 100) + "%"));
        tooltip.add(Component.literal("§8⚡ Макс. выигрыш: §6" + getMaxWin() + "₽"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§e§lПКМ §7чтобы испытать удачу!"));
        tooltip.add(Component.literal("§8«Удача любит смелых»"));

        super.appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return rarity == TicketRarity.LEGENDARY || rarity == TicketRarity.EPIC;
    }
}