package com.mendi.russianmoneymod.jobs.command;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class JobsCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        // ============================================================
        // ── /spawnloader — бригадир грузчиков ──
        // ============================================================
        dispatcher.register(Commands.literal("spawnloader")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> {
                    var level = ctx.getSource().getLevel();
                    Vec3 pos = ctx.getSource().getPosition();

                    Villager npc = EntityType.VILLAGER.create(level);
                    if (npc == null) {
                        ctx.getSource().sendFailure(Component.literal("Не удалось создать NPC"));
                        return 0;
                    }

                    npc.setPos(pos.x, pos.y, pos.z);
                    npc.setCustomName(Component.literal("§6§lБригадир грузчиков"));
                    npc.setCustomNameVisible(true);
                    npc.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));
                    npc.addTag("russianmoney_loader");
                    npc.addTag("russianmoney_npc");
                    npc.setPersistenceRequired();

                    configureNPC(npc);

                    npc.setItemSlot(EquipmentSlot.HEAD,  new ItemStack(Items.IRON_HELMET));
                    npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    npc.setItemSlot(EquipmentSlot.LEGS,  new ItemStack(Items.IRON_LEGGINGS));
                    npc.setItemSlot(EquipmentSlot.FEET,  new ItemStack(Items.IRON_BOOTS));
                    npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));

                    level.addFreshEntity(npc);

                    ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Бригадир грузчиков заспавнен!"), true);
                    RussianMoneyMod.LOGGER.info("Бригадир грузчиков заспавнен на: " + pos);

                    // Визуальный эффект
                    for (int i = 0; i < 30; i++) {
                        level.addParticle(
                            ParticleTypes.FIREWORK,
                            pos.x + (Math.random() - 0.5) * 3,
                            pos.y + 1 + Math.random() * 3,
                            pos.z + (Math.random() - 0.5) * 3,
                            0, 0.1, 0
                        );
                    }
                    return 1;
                })
        );

        // ============================================================
        // ── /spawnminer — бригадир шахтёров ──
        // ============================================================
        dispatcher.register(Commands.literal("spawnminer")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    var level = ctx.getSource().getLevel();
                    var pos   = ctx.getSource().getPosition();

                    Villager npc = EntityType.VILLAGER.create(level);
                    if (npc == null) {
                        ctx.getSource().sendFailure(Component.literal("Не удалось создать NPC"));
                        return 0;
                    }

                    npc.setPos(pos.x, pos.y, pos.z);
                    npc.setCustomName(Component.literal("§e§lБригадир шахтёров"));
                    npc.setCustomNameVisible(true);
                    npc.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));
                    npc.addTag("russianmoney_miner");
                    npc.addTag("russianmoney_npc");
                    npc.setPersistenceRequired();

                    configureNPC(npc);

                    // Внешний вид — шахтёрская тематика
                    npc.setItemSlot(EquipmentSlot.HEAD,     new ItemStack(Items.LEATHER_HELMET));
                    npc.setItemSlot(EquipmentSlot.CHEST,    new ItemStack(Items.LEATHER_CHESTPLATE));
                    npc.setItemSlot(EquipmentSlot.LEGS,     new ItemStack(Items.LEATHER_LEGGINGS));
                    npc.setItemSlot(EquipmentSlot.FEET,     new ItemStack(Items.LEATHER_BOOTS));
                    npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));

                    level.addFreshEntity(npc);

                    ctx.getSource().sendSuccess(() -> Component.literal("§a✓ Бригадир шахтёров заспавнен!"), true);
                    RussianMoneyMod.LOGGER.info("Бригадир шахтёров заспавнен на: " + pos);

                    // Визуальный эффект
                    for (int i = 0; i < 30; i++) {
                        level.addParticle(
                            ParticleTypes.FIREWORK,
                            pos.x + (Math.random() - 0.5) * 3,
                            pos.y + 1 + Math.random() * 3,
                            pos.z + (Math.random() - 0.5) * 3,
                            0, 0.1, 0
                        );
                    }
                    return 1;
                })
        );

        // ============================================================
        // ── /spawnfarmer — бригадир фермеров ──
        // ============================================================
        dispatcher.register(Commands.literal("spawnfarmer")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> {
                    var level = ctx.getSource().getLevel();
                    Vec3 pos = ctx.getSource().getPosition();

                    Villager npc = EntityType.VILLAGER.create(level);
                    if (npc == null) {
                        ctx.getSource().sendFailure(Component.literal("Не удалось создать NPC"));
                        return 0;
                    }

                    npc.setPos(pos.x, pos.y, pos.z);
                    npc.setCustomName(Component.literal("§a§lБригадир фермеров"));
                    npc.setCustomNameVisible(true);
                    npc.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.FARMER, 1));
                    npc.addTag("russianmoney_farm");
                    npc.addTag("russianmoney_npc");
                    npc.setPersistenceRequired();

                    configureNPC(npc);

                    // Внешний вид фермера
                    npc.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
                    npc.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
                    npc.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
                    npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_HOE));

                    level.addFreshEntity(npc);

                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ Бригадир фермеров заспавнен!"), true);
                    RussianMoneyMod.LOGGER.info("Бригадир фермеров заспавнен на: " + pos);

                    // Визуальный эффект
                    for (int i = 0; i < 30; i++) {
                        level.addParticle(
                            ParticleTypes.HAPPY_VILLAGER,
                            pos.x + (Math.random() - 0.5) * 3,
                            pos.y + 1 + Math.random() * 3,
                            pos.z + (Math.random() - 0.5) * 3,
                            0, 0.1, 0
                        );
                    }

                    return 1;
                })
        );

        // ============================================================
        // ── /spawntaxi — бригадир таксистов ──
        // ============================================================
        dispatcher.register(Commands.literal("spawntaxi")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> {
                    var level = ctx.getSource().getLevel();
                    Vec3 pos = ctx.getSource().getPosition();

                    Villager npc = EntityType.VILLAGER.create(level);
                    if (npc == null) {
                        ctx.getSource().sendFailure(Component.literal("Не удалось создать NPC"));
                        return 0;
                    }

                    npc.setPos(pos.x, pos.y, pos.z);
                    npc.setCustomName(Component.literal("§e§lБригадир таксистов"));
                    npc.setCustomNameVisible(true);
                    npc.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));
                    npc.addTag("russianmoney_taxi");
                    npc.addTag("russianmoney_npc");
                    npc.setPersistenceRequired();

                    configureNPC(npc);

                    // Внешний вид таксиста
                    npc.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
                    npc.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
                    npc.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
                    npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));

                    level.addFreshEntity(npc);

                    ctx.getSource().sendSuccess(() -> 
                        Component.literal("§a✓ Бригадир таксистов заспавнен!"), true);
                    RussianMoneyMod.LOGGER.info("Бригадир таксистов заспавнен на: " + pos);

                    for (int i = 0; i < 30; i++) {
                        level.addParticle(
                            ParticleTypes.FIREWORK,
                            pos.x + (Math.random() - 0.5) * 3,
                            pos.y + 1 + Math.random() * 3,
                            pos.z + (Math.random() - 0.5) * 3,
                            0, 0.1, 0
                        );
                    }

                    return 1;
                })
        );
    }

    private static void configureNPC(Villager npc) {
        npc.setInvulnerable(true);

        npc.goalSelector.getAvailableGoals().clear();
        npc.targetSelector.getAvailableGoals().clear();
        npc.setNoGravity(true);

        npc.goalSelector.addGoal(0, new FloatGoal(npc));
        npc.goalSelector.addGoal(1, new LookAtPlayerGoal(npc, net.minecraft.world.entity.player.Player.class, 8.0F));
        npc.goalSelector.addGoal(2, new RandomLookAroundGoal(npc));

        npc.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        npc.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0D);
        npc.setHealth(1000.0F);
        npc.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);

        npc.setSilent(true);
        npc.targetSelector.getAvailableGoals().clear();
        npc.getPersistentData().putBoolean("Invulnerable", true);
    }
}