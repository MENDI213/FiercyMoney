package com.mendi.russianmoneymod.core.event;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.police.entity.PoliceNPC;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class NPCSpawnHandler {

    @SubscribeEvent
    public static void onSpawnEggUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof Player player)) return;

        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        // Проверяем, что это наше яйцо
        if (stack.getItem() == ModItems.LOADER_NPC_SPAWN_EGG.get()) {
            spawnLoaderNPC((ServerLevel) event.getLevel(), 
                event.getPos().getX() + 0.5, 
                event.getPos().getY() + 1, 
                event.getPos().getZ() + 0.5,
                player);
            if (!player.isCreative()) stack.shrink(1);
            event.setCanceled(true);
        }
        
        else if (stack.getItem() == ModItems.MINER_NPC_SPAWN_EGG.get()) {
            spawnMinerNPC((ServerLevel) event.getLevel(),
                event.getPos().getX() + 0.5,
                event.getPos().getY() + 1,
                event.getPos().getZ() + 0.5,
                player);
            if (!player.isCreative()) stack.shrink(1);
            event.setCanceled(true);
        }
        
        else if (stack.getItem() == ModItems.FARMER_NPC_SPAWN_EGG.get()) {
            spawnFarmerNPC((ServerLevel) event.getLevel(),
                event.getPos().getX() + 0.5,
                event.getPos().getY() + 1,
                event.getPos().getZ() + 0.5,
                player);
            if (!player.isCreative()) stack.shrink(1);
            event.setCanceled(true);
        }
        
        else if (stack.getItem() == ModItems.TAXI_NPC_SPAWN_EGG.get()) {
            spawnTaxiNPC((ServerLevel) event.getLevel(),
                event.getPos().getX() + 0.5,
                event.getPos().getY() + 1,
                event.getPos().getZ() + 0.5,
                player);
            if (!player.isCreative()) stack.shrink(1);
            event.setCanceled(true);
        }
        
        else if (stack.getItem() == ModItems.POLICE_CHIEF_SPAWN_EGG.get()) {
            spawnPoliceNPC((ServerLevel) event.getLevel(),
                event.getPos().getX() + 0.5,
                event.getPos().getY() + 1,
                event.getPos().getZ() + 0.5,
                player);
            if (!player.isCreative()) stack.shrink(1);
            event.setCanceled(true);
        }
    }

    // ===== СПАВН НАЧАЛЬНИКА ПОЛИЦИИ =====
    private static void spawnPoliceNPC(ServerLevel level, double x, double y, double z, Player player) {
        PoliceNPC npc = new PoliceNPC(level, x, y, z);
        level.addFreshEntity(npc);
        
        level.playSound(null, net.minecraft.core.BlockPos.containing(x, y, z),
            SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
        
        spawnEffects(level, x, y, z, ParticleTypes.FIREWORK);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a✓ Начальник полиции заспавнен!"));
    }

    // ===== СПАВН БРИГАДИРА ГРУЗЧИКОВ =====
    private static void spawnLoaderNPC(ServerLevel level, double x, double y, double z, Player player) {
        Villager npc = EntityType.VILLAGER.create(level);
        if (npc == null) return;

        configureNPC(npc, "§6§lБригадир грузчиков", "russianmoney_loader");
        npc.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        npc.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        npc.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));

        npc.setPos(x, y, z);
        level.addFreshEntity(npc);
        
        spawnEffects(level, x, y, z, ParticleTypes.FIREWORK);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a✓ Бригадир грузчиков заспавнен!"));
    }

    // ===== СПАВН БРИГАДИРА ШАХТЁРОВ =====
    private static void spawnMinerNPC(ServerLevel level, double x, double y, double z, Player player) {
        Villager npc = EntityType.VILLAGER.create(level);
        if (npc == null) return;

        configureNPC(npc, "§e§lБригадир шахтёров", "russianmoney_miner");
        npc.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        npc.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
        npc.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));

        npc.setPos(x, y, z);
        level.addFreshEntity(npc);
        
        spawnEffects(level, x, y, z, ParticleTypes.FIREWORK);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a✓ Бригадир шахтёров заспавнен!"));
    }

    // ===== СПАВН БРИГАДИРА ФЕРМЕРОВ =====
    private static void spawnFarmerNPC(ServerLevel level, double x, double y, double z, Player player) {
        Villager npc = EntityType.VILLAGER.create(level);
        if (npc == null) return;

        configureNPC(npc, "§a§lБригадир фермеров", "russianmoney_farm");
        npc.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.FARMER, 1));
        npc.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        npc.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
        npc.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_HOE));

        npc.setPos(x, y, z);
        level.addFreshEntity(npc);
        
        spawnEffects(level, x, y, z, ParticleTypes.HAPPY_VILLAGER);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a✓ Бригадир фермеров заспавнен!"));
    }

    // ===== СПАВН БРИГАДИРА ТАКСИСТОВ =====
    private static void spawnTaxiNPC(ServerLevel level, double x, double y, double z, Player player) {
        Villager npc = EntityType.VILLAGER.create(level);
        if (npc == null) return;

        configureNPC(npc, "§e§lБригадир таксистов", "russianmoney_taxi");
        npc.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        npc.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        npc.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
        npc.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));

        npc.setPos(x, y, z);
        level.addFreshEntity(npc);
        
        spawnEffects(level, x, y, z, ParticleTypes.FIREWORK);
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a✓ Бригадир таксистов заспавнен!"));
    }

    // ===== КОНФИГУРАЦИЯ NPC =====
    private static void configureNPC(Villager npc, String name, String tag) {
        npc.setCustomName(net.minecraft.network.chat.Component.literal(name));
        npc.setCustomNameVisible(true);
        npc.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));
        npc.addTag(tag);
        npc.addTag("russianmoney_npc");
        npc.setPersistenceRequired();
        npc.setInvulnerable(true);

        npc.goalSelector.getAvailableGoals().clear();
        npc.targetSelector.getAvailableGoals().clear();
        npc.goalSelector.addGoal(0, new FloatGoal(npc));
        npc.goalSelector.addGoal(1, new LookAtPlayerGoal(npc, Player.class, 8.0F));
        npc.goalSelector.addGoal(2, new RandomLookAroundGoal(npc));

        npc.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        npc.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0D);
        npc.setHealth(1000.0F);
        npc.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        npc.setSilent(true);
        npc.getPersistentData().putBoolean("Invulnerable", true);
    }

    // ===== ЭФФЕКТЫ ПРИ СПАВНЕ =====
    private static void spawnEffects(ServerLevel level, double x, double y, double z, 
                                     net.minecraft.core.particles.SimpleParticleType particle) {
        for (int i = 0; i < 30; i++) {
            level.sendParticles(particle,
                x + (level.random.nextDouble() - 0.5) * 3,
                y + level.random.nextDouble() * 3,
                z + (level.random.nextDouble() - 0.5) * 3,
                1, 0, 0.1, 0, 0.1);
        }
        level.playSound(null, net.minecraft.core.BlockPos.containing(x, y, z),
            SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}