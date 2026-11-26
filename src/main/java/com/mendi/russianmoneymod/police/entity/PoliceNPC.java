package com.mendi.russianmoneymod.police.entity;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.entity.ModEntities;
import com.mendi.russianmoneymod.police.data.PoliceRankManager;
import com.mendi.russianmoneymod.police.gear.PoliceGearStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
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
import net.minecraft.world.level.Level;

public class PoliceNPC extends Villager {
    
    private static final String NPC_TAG = "russianmoney_police_chief";
    private static final String ON_DUTY_TAG = "rm_police_on_duty";
    
    public PoliceNPC(EntityType<? extends Villager> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }
    
    public PoliceNPC(Level level, double x, double y, double z) {
        super(ModEntities.POLICE_NPC.get(), level);
        setPos(x, y, z);
        this.setPersistenceRequired();
    }
    
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }
    
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }
    
    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        initializeNPC();
    }
    
    private void initializeNPC() {
        // Имя NPC
        this.setCustomName(Component.literal("§9§lНАЧАЛЬНИК ПОЛИЦИИ"));
        this.setCustomNameVisible(true);
        
        // Настройки жителя
        this.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));

        //не толкается
        this.setNoGravity(true);
        
        // Теги для идентификации
        this.addTag(NPC_TAG);
        this.getPersistentData().putBoolean("isPoliceChief", true);
        this.getPersistentData().putString("npcType", "police_chief");
        
        // Неуязвимость
        this.setInvulnerable(true);
        
        // Выдаём форму
        this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        this.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
    }
    
    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            if (!this.isInvulnerable()) {
                this.setInvulnerable(true);
            }
            if (this.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue() != 0.0D) {
                this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
            }
            if (this.random.nextInt(200) == 0) {
                ((ServerLevel)this.level()).sendParticles(
                    ParticleTypes.END_ROD,
                    this.getX(), this.getY() + 2, this.getZ(),
                    5, 0.5, 0.5, 0.5, 0.1
                );
            }
        }
    }
    
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && source.getEntity() instanceof Player player) {
            player.sendSystemMessage(Component.literal("§c✖ Нельзя атаковать начальника полиции!"));
        }
        return false;
    }
    
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
            PoliceRankManager ranks = PoliceRankManager.get(level());
            PoliceRankManager.PoliceOfficer officer = ranks.getOfficer(sp.getUUID());
            
            if (officer == null) {
                sp.sendSystemMessage(Component.literal(""));
                sp.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
                sp.sendSystemMessage(Component.literal("§9§l║   НАЧАЛЬНИК ПОЛИЦИИ       ║"));
                sp.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
                sp.sendSystemMessage(Component.literal(" §fЗдравствуйте!"));
                sp.sendSystemMessage(Component.literal(" §fВы не служите в полиции."));
                sp.sendSystemMessage(Component.literal(" §cДля вступления нужно приглашение администратора."));
                sp.sendSystemMessage(Component.literal(""));
                
                this.level().playSound(null, this.blockPosition(), 
                    SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 1.0F, 1.0F);
                
                return InteractionResult.SUCCESS;
            }
            
            boolean onDuty = sp.getPersistentData().getBoolean(ON_DUTY_TAG);
            
            if (!onDuty) {
                // Начало смены
                sp.getPersistentData().putBoolean(ON_DUTY_TAG, true);
                sp.getPersistentData().putInt("rm_police_shift_arrests", 0);
                sp.getPersistentData().putInt("rm_police_shift_earned", 0);
                sp.getPersistentData().putLong("rm_police_shift_start", System.currentTimeMillis());
                
                PoliceGearStorage.storeInventory(sp);
                PoliceGearStorage.equipPoliceGear(sp);
                
                sp.sendSystemMessage(Component.literal(""));
                sp.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
                sp.sendSystemMessage(Component.literal("§9§l║     СМЕНА НАЧАЛАСЬ!       ║"));
                sp.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
                sp.sendSystemMessage(Component.literal(" §fРанг: " + officer.rank.getDisplayName()));
                sp.sendSystemMessage(Component.literal(""));
                
                this.level().playSound(null, this.blockPosition(), 
                    SoundEvents.VILLAGER_YES, SoundSource.PLAYERS, 1.0F, 1.0F);
                
                for (int i = 0; i < 10; i++) {
                    ((ServerLevel)this.level()).sendParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        this.getX(), this.getY() + 2, this.getZ(),
                        1, 0.5, 0.5, 0.5, 0.1
                    );
                }
                
            } else {
                // Конец смены
                long shiftStart = sp.getPersistentData().getLong("rm_police_shift_start");
                long shiftTime = System.currentTimeMillis() - shiftStart;
                long minutesWorked = shiftTime / (60 * 1000);
                
                sp.getPersistentData().putBoolean(ON_DUTY_TAG, false);
                
                int arrests = sp.getPersistentData().getInt("rm_police_shift_arrests");
                int earned = sp.getPersistentData().getInt("rm_police_shift_earned");
                
                if (earned > 0) {
                    com.mendi.russianmoneymod.core.util.EconomyUtils.depositToBank(sp, earned);
                }
                
                PoliceGearStorage.restoreInventory(sp);
                
                sp.sendSystemMessage(Component.literal(""));
                sp.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
                sp.sendSystemMessage(Component.literal("§9§l║     СМЕНА ЗАВЕРШЕНА!      ║"));
                sp.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
                sp.sendSystemMessage(Component.literal(" §fОтработано: §e" + minutesWorked + " мин"));
                sp.sendSystemMessage(Component.literal(" §fАрестов: §e" + arrests));
                sp.sendSystemMessage(Component.literal(" §fЗаработано: §a" + earned + "₽"));
                sp.sendSystemMessage(Component.literal(""));
                
                this.level().playSound(null, this.blockPosition(), 
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                
                for (int i = 0; i < 20; i++) {
                    ((ServerLevel)this.level()).sendParticles(
                        ParticleTypes.FIREWORK,
                        this.getX() + (random.nextDouble() - 0.5) * 2,
                        this.getY() + 1,
                        this.getZ() + (random.nextDouble() - 0.5) * 2,
                        1, 0, 0.1, 0, 0.1
                    );
                }
            }
        }
        return InteractionResult.SUCCESS;
    }
    
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("isPoliceChief", true);
        tag.putString("npcType", "police_chief");
        tag.putDouble("spawnX", this.getX());
        tag.putDouble("spawnY", this.getY());
        tag.putDouble("spawnZ", this.getZ());
    }
    
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        initializeNPC();
    }
    
    public static boolean isOnDuty(ServerPlayer player) {
        return player.getPersistentData().getBoolean(ON_DUTY_TAG);
    }
    
    public static void spawn(ServerLevel level, double x, double y, double z) {
        PoliceNPC npc = new PoliceNPC(level, x, y, z);
        level.addFreshEntity(npc);
        
        level.playSound(null, BlockPos.containing(x, y, z),
            SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
        
        for (int i = 0; i < 30; i++) {
            level.sendParticles(
                ParticleTypes.FIREWORK,
                x + (level.random.nextDouble() - 0.5) * 3,
                y + level.random.nextDouble() * 3,
                z + (level.random.nextDouble() - 0.5) * 3,
                1, 0, 0.1, 0, 0.1
            );
        }
        
        RussianMoneyMod.LOGGER.info("Начальник полиции заспавнен на {} {} {}", x, y, z);
    }
    public void forceRemove() {
        this.remove(RemovalReason.DISCARDED);
        if (this.isAlive()) {
            this.discard();
        }
        if (this.isAlive()) {
            this.kill();
        }
        if (this.isAlive()) {
            this.setHealth(0);
            this.discard();
        }
    }
}