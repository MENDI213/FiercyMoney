package com.mendi.russianmoneymod.police;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.item.HandcuffKeyItem;
import com.mendi.russianmoneymod.item.HandcuffsItem;
import com.mendi.russianmoneymod.jail.JailSystem;
import com.mendi.russianmoneymod.wanted.WantedSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class HandcuffManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_handcuffs";
    
    private final Map<UUID, CuffedPlayer> cuffedPlayers = new HashMap<>();
    private final Map<UUID, UUID> followingRelations = new HashMap<>();
    private static final double FOLLOW_DISTANCE = 2.0;
    private static final double TELEPORT_DISTANCE = 10.0;
    
    public static HandcuffManager get(Level level) {
        if (level.isClientSide) return new HandcuffManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                HandcuffManager::new,
                (tag, provider) -> {
                    HandcuffManager hm = new HandcuffManager();
                    hm.load(tag);
                    return hm;
                }
            ),
            DATA_NAME
        );
    }
    
    public HandcuffManager() {}
    
    public HandcuffManager(CompoundTag tag) {
        load(tag);
    }
    
    public static class CuffedPlayer {
        public final UUID suspectId;
        public final UUID officerId;
        public final long cuffedAt;
        public boolean isFollowing = false;
        
        public CuffedPlayer(UUID suspectId, UUID officerId) {
            this.suspectId = suspectId;
            this.officerId = officerId;
            this.cuffedAt = System.currentTimeMillis();
        }
    }
    
    public static void cuffSuspect(ServerPlayer officer, ServerPlayer suspect) {
        HandcuffManager manager = get(officer.level());
        
        manager.cuffedPlayers.put(suspect.getUUID(), new CuffedPlayer(suspect.getUUID(), officer.getUUID()));
        manager.setDirty();
        
        suspect.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 2, false, false, false));
        suspect.addEffect(new MobEffectInstance(MobEffects.JUMP, Integer.MAX_VALUE, 250, false, false, false));
        suspect.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Integer.MAX_VALUE, 10, false, false, false));
        suspect.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, Integer.MAX_VALUE, 10, false, false, false));
        
        suspect.getPersistentData().putBoolean("rm_cuffed", true);
        suspect.getPersistentData().putBoolean("rm_can_interact", false);
        
        officer.sendSystemMessage(Component.literal(""));
        officer.sendSystemMessage(Component.literal("§a§l╔══════════════════════════╗"));
        officer.sendSystemMessage(Component.literal("§a§l║     НАРУЧНИКИ НАДЕТЫ      ║"));
        officer.sendSystemMessage(Component.literal("§a§l╚══════════════════════════╝"));
        officer.sendSystemMessage(Component.literal(" §fНа: §e" + suspect.getName().getString()));
        officer.sendSystemMessage(Component.literal(" §fПКМ пустой рукой - вести"));
        officer.sendSystemMessage(Component.literal(""));
        
        suspect.sendSystemMessage(Component.literal(""));
        suspect.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
        suspect.sendSystemMessage(Component.literal("§c§l║     НА ВАС НАДЕТЫ         ║"));
        suspect.sendSystemMessage(Component.literal("§c§l║        НАРУЧНИКИ!         ║"));
        suspect.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
        suspect.sendSystemMessage(Component.literal(" §fВы не можете:"));
        suspect.sendSystemMessage(Component.literal(" §7- ставить блоки"));
        suspect.sendSystemMessage(Component.literal(" §7- ломать блоки"));
        suspect.sendSystemMessage(Component.literal(" §7- взаимодействовать с предметами"));
        suspect.sendSystemMessage(Component.literal(" §7- менять предметы в руках"));
        suspect.sendSystemMessage(Component.literal(" §7- прыгать"));
        suspect.sendSystemMessage(Component.literal(""));
        
        officer.level().playSound(null, officer.blockPosition(),
            net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_CHAIN.value(),
            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        
        RussianMoneyMod.LOGGER.info("{} надел наручники на {}", 
            officer.getName().getString(), suspect.getName().getString());
    }
    
    public static void releaseSuspect(ServerPlayer suspect) {
        HandcuffManager manager = get(suspect.level());
        
        CuffedPlayer cuffed = manager.cuffedPlayers.remove(suspect.getUUID());
        if (cuffed == null) {
            suspect.getPersistentData().remove("rm_cuffed");
            suspect.getPersistentData().remove("rm_can_interact");
            suspect.getPersistentData().remove("rm_following_officer");
            suspect.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            suspect.removeEffect(MobEffects.JUMP);
            suspect.removeEffect(MobEffects.WEAKNESS);
            suspect.removeEffect(MobEffects.DIG_SLOWDOWN);
            return;
        }
        
        UUID followingOfficer = manager.followingRelations.remove(suspect.getUUID());
        
        suspect.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        suspect.removeEffect(MobEffects.JUMP);
        suspect.removeEffect(MobEffects.WEAKNESS);
        suspect.removeEffect(MobEffects.DIG_SLOWDOWN);
        
        suspect.getPersistentData().remove("rm_cuffed");
        suspect.getPersistentData().remove("rm_can_interact");
        suspect.getPersistentData().remove("rm_following_officer");
        
        suspect.setDeltaMovement(0, 0, 0);
        suspect.hurtMarked = true;
        
        manager.setDirty();
        
        suspect.level().playSound(null, suspect.blockPosition(),
            net.minecraft.sounds.SoundEvents.CHAIN_BREAK, 
            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        
        if (followingOfficer != null) {
            ServerPlayer officer = suspect.getServer().getPlayerList().getPlayer(followingOfficer);
            if (officer != null) {
                officer.sendSystemMessage(Component.literal(""));
                officer.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
                officer.sendSystemMessage(Component.literal("§c§l║     НАРУЧНИКИ СНЯТЫ!      ║"));
                officer.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
                officer.sendSystemMessage(Component.literal(" §fЗадержанный §e" + suspect.getName().getString() + " §fосвобожден"));
                officer.sendSystemMessage(Component.literal(""));
                
                officer.displayClientMessage(
                    Component.literal("§c§l⚠ НАРУЧНИКИ СНЯТЫ! ⚠"), 
                    true
                );
            }
        }
        
        RussianMoneyMod.LOGGER.info("Наручники сняты с {}", suspect.getName().getString());
    }
    
    public static void startFollowing(ServerPlayer officer, ServerPlayer suspect) {
        HandcuffManager manager = get(officer.level());
        
        CuffedPlayer cuffed = manager.cuffedPlayers.get(suspect.getUUID());
        if (cuffed == null || !cuffed.officerId.equals(officer.getUUID())) {
            officer.sendSystemMessage(Component.literal("§c✖ Вы не можете вести этого игрока!"));
            return;
        }
        
        cuffed.isFollowing = true;
        manager.followingRelations.put(suspect.getUUID(), officer.getUUID());
        suspect.getPersistentData().putBoolean("rm_following_officer", true);
        manager.setDirty();
        
        officer.sendSystemMessage(Component.literal("§a✓ Вы ведете §e" + suspect.getName().getString()));
        suspect.sendSystemMessage(Component.literal("§7Вас ведет §e" + officer.getName().getString()));
        
        officer.level().playSound(null, officer.blockPosition(),
            net.minecraft.sounds.SoundEvents.LEASH_KNOT_PLACE, 
            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
    }
    
    public static void stopFollowing(ServerPlayer officer, ServerPlayer suspect) {
        HandcuffManager manager = get(officer.level());
        
        CuffedPlayer cuffed = manager.cuffedPlayers.get(suspect.getUUID());
        if (cuffed != null) {
            cuffed.isFollowing = false;
        }
        
        manager.followingRelations.remove(suspect.getUUID());
        suspect.getPersistentData().remove("rm_following_officer");
        manager.setDirty();
        
        officer.sendSystemMessage(Component.literal("§7Вы перестали вести §e" + suspect.getName().getString()));
    }
    
    public static boolean isCuffed(ServerPlayer player) {
        return player.getPersistentData().getBoolean("rm_cuffed");
    }
    
    public static UUID getCuffingOfficer(ServerPlayer suspect) {
        HandcuffManager manager = get(suspect.level());
        CuffedPlayer cuffed = manager.cuffedPlayers.get(suspect.getUUID());
        return cuffed != null ? cuffed.officerId : null;
    }
    
    // ========== ОБРАБОТЧИКИ СОБЫТИЙ ==========
    
    @SubscribeEvent
    public static void onBlockPlace(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        
        if (isCuffed(player)) {
            event.setCanceled(true);
            player.displayClientMessage(
                Component.literal("§c✖ Вы не можете ставить блоки в наручниках!"),
                true
            );
        }
    }
    
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            if (isCuffed(player)) {
                event.setCanceled(true);
                player.displayClientMessage(
                    Component.literal("§c✖ Вы не можете ломать блоки в наручниках!"),
                    true
                );
            }
        }
    }
    
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (isCuffed(player)) {
            if (event.getItemStack().getItem() instanceof HandcuffKeyItem) return;
            player.displayClientMessage(
                Component.literal("§c✖ Вы не можете использовать блоки в наручниках!"), true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (isCuffed(player)) {
            if (event.getItemStack().getItem() instanceof HandcuffKeyItem) return;
            player.displayClientMessage(
                Component.literal("§c✖ Вы не можете использовать предметы в наручниках!"), true);
            event.setCanceled(true);
        }
    }
    
    /*@SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        ServerPlayer player = (ServerPlayer) event.getEntity(); {
            if (isCuffed(player)) {
                player.displayClientMessage(
                    Component.literal("§c✖ Вы не можете использовать предметы в наручниках!"),
                    true
                );
            }
        }
    }
    
    @SubscribeEvent
    public static void onRightClickEntity(PlayerInteractEvent.EntityInteract event) {
        ServerPlayer player = (ServerPlayer) event.getEntity(); {
            if (isCuffed(player)) {
                event.setCanceled(true);
                player.displayClientMessage(
                    Component.literal("§c✖ Вы не можете взаимодействовать в наручниках!"),
                    true
                );
            }
        }
    }*/
    
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!event.getEntity().isAlive()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        
        HandcuffManager manager = get(player.level());
        
        if (isCuffed(player)) {
            if (player.getInventory().selected != 0) {
                player.getInventory().selected = 0;
                player.displayClientMessage(
                    Component.literal("§c✖ Нельзя менять предмет в наручниках!"),
                    true
                );
            }
            
            ItemStack mainHand = player.getMainHandItem();
            if (!(mainHand.getItem() instanceof HandcuffsItem) && 
                !(mainHand.getItem() instanceof HandcuffKeyItem)) {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (stack.getItem() instanceof HandcuffsItem) {
                        player.getInventory().selected = i;
                        break;
                    }
                }
            }
            
            if (!player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Integer.MAX_VALUE, 10, false, false, false));
            }
            if (!player.hasEffect(MobEffects.JUMP)) {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, Integer.MAX_VALUE, 250, false, false, false));
            }
            if (!player.hasEffect(MobEffects.WEAKNESS)) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Integer.MAX_VALUE, 10, false, false, false));
            }
            if (!player.hasEffect(MobEffects.DIG_SLOWDOWN)) {
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, Integer.MAX_VALUE, 10, false, false, false));
            }
        }
        
        if (manager.followingRelations.containsKey(player.getUUID())) {
            UUID officerId = manager.followingRelations.get(player.getUUID());
            ServerPlayer officer = player.getServer().getPlayerList().getPlayer(officerId);
            
            if (officer != null && officer.isAlive()) {
                double distance = player.distanceTo(officer);
                
                if (distance > TELEPORT_DISTANCE) {
                    player.teleportTo(officer.getX(), officer.getY(), officer.getZ());
                    player.sendSystemMessage(Component.literal("§c⚠ Не отставайте!"));
                } else if (distance > FOLLOW_DISTANCE) {
                    Vec3 move = officer.position().subtract(player.position()).normalize().scale(0.3);
                    player.setDeltaMovement(move.x, player.getDeltaMovement().y, move.z);
                    player.hurtMarked = true;
                }
                
                if (officer.getDeltaMovement().y > 0 && player.onGround()) {
                    player.jumpFromGround();
                }
                
                Vec3 lookVec = officer.getEyePosition().subtract(player.getEyePosition());
                float yaw = (float) Math.toDegrees(Math.atan2(-lookVec.x, lookVec.z));
                float pitch = (float) Math.toDegrees(Math.atan2(-lookVec.y, Math.sqrt(lookVec.x * lookVec.x + lookVec.z * lookVec.z)));
                player.setYRot(yaw);
                player.setXRot(pitch);
            } else {
                manager.followingRelations.remove(player.getUUID());
                player.getPersistentData().remove("rm_following_officer");
                
                CuffedPlayer cuffed = manager.cuffedPlayers.get(player.getUUID());
                if (cuffed != null) {
                    cuffed.isFollowing = false;
                }
                player.sendSystemMessage(Component.literal("§cВас перестали вести"));
            }
        }
    }
    
    @SubscribeEvent
    public static void onPlayerJump(LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;  // ← ВАЖНО: проверка типа!
        
        if (isCuffed(player)) {
            player.teleportTo(player.getX(), player.getY(), player.getZ());
            player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0, 1));
            
            player.level().playSound(null, player.blockPosition(),
                net.minecraft.sounds.SoundEvents.CHAIN_HIT,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.0F);
            
            player.displayClientMessage(
                Component.literal("§c✖ Вы не можете прыгать в наручниках!"),
                true
            );
        }
    }
    
    @SubscribeEvent
    public static void onPlayerInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof ServerPlayer officer)) return;
        if (!(event.getTarget() instanceof ServerPlayer suspect)) return;
        if (!event.getHand().equals(InteractionHand.MAIN_HAND)) return;
        
        ItemStack stack = officer.getMainHandItem();
        
        if (stack.isEmpty()) {
            HandcuffManager manager = get(officer.level());
            
            CuffedPlayer cuffed = manager.cuffedPlayers.get(suspect.getUUID());
            if (cuffed != null && cuffed.officerId.equals(officer.getUUID())) {
                if (cuffed.isFollowing) {
                    stopFollowing(officer, suspect);
                } else {
                    startFollowing(officer, suspect);
                }
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }
    
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity(); {
            HandcuffManager manager = get(player.level());
            
            if (isCuffed(player)) {
                UUID officerId = manager.followingRelations.get(player.getUUID());
                CuffedPlayer cuffed = manager.cuffedPlayers.get(player.getUUID());
                
                RussianMoneyMod.LOGGER.info("Игрок {} вышел в наручниках. Офицер: {}", 
                    player.getName().getString(), 
                    cuffed != null ? cuffed.officerId : "неизвестно");
                
                WantedSystem wanted = WantedSystem.get(player.level());
                
                int baseMinutes = 20;
                String reason = "Побег из под стражи";
                
                if (wanted.isWanted(player.getUUID())) {
                    baseMinutes = 40;
                    reason = "Побег из под стражи (розыск)";
                }
                
                if (officerId != null) {
                    ServerPlayer officer = player.getServer().getPlayerList().getPlayer(officerId);
                    if (officer != null) {
                        officer.sendSystemMessage(Component.literal(""));
                        officer.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
                        officer.sendSystemMessage(Component.literal("§c§l║     ПОБЕГ ИЗ ПОД СТРАЖИ   ║"));
                        officer.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
                        officer.sendSystemMessage(Component.literal(" §fЗадержанный §e" + player.getName().getString() + " §fвышел!"));
                        officer.sendSystemMessage(Component.literal(" §fПри заходе получит: §c" + baseMinutes + " мин"));
                        officer.sendSystemMessage(Component.literal(""));
                        
                        officer.displayClientMessage(
                            Component.literal("§c§l⚠ ЗАДЕРЖАННЫЙ ВЫШЕЛ! ⚠"), 
                            true
                        );
                    }
                }
                
                savePendingJail(player, baseMinutes, reason);
                
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(MobEffects.JUMP);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.DIG_SLOWDOWN);
                
                player.getPersistentData().remove("rm_cuffed");
                player.getPersistentData().remove("rm_can_interact");
                player.getPersistentData().remove("rm_following_officer");
                
                manager.cuffedPlayers.remove(player.getUUID());
                manager.followingRelations.remove(player.getUUID());
                manager.setDirty();
                
                RussianMoneyMod.LOGGER.info("Игрок {} вышел в наручниках, сохранены данные для тюрьмы: {} мин", 
                    player.getName().getString(), baseMinutes);
            }
        }
    }
    
    private static void savePendingJail(ServerPlayer player, int minutes, String reason) {
        try {
            Path modDir = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("pending_jail");
            Files.createDirectories(modDir);
            
            Path filePath = modDir.resolve(player.getUUID().toString() + ".dat");
            
            CompoundTag jailData = new CompoundTag();
            jailData.putString("playerName", player.getName().getString());
            
            var jail = JailSystem.get(player.level());
            var cell = jail.getBestCell();
            String cellId = cell != null ? cell.id : "cell_1";
            
            jailData.putString("cellId", cellId);
            jailData.putInt("minutes", minutes);
            jailData.putString("reason", reason);
            jailData.putString("jailedBy", "Система");
            
            NbtIo.writeCompressed(jailData, filePath);
            
            RussianMoneyMod.LOGGER.info("Сохранены данные о тюрьме для {}: {} мин", player.getUUID(), minutes);
        } catch (IOException e) {
            RussianMoneyMod.LOGGER.error("Ошибка сохранения данных о тюрьме: {}", e.getMessage());
        }
    }
    
    public static CompoundTag loadPendingJail(UUID playerId) {
        try {
            Path modDir = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("pending_jail");
            Path filePath = modDir.resolve(playerId.toString() + ".dat");
            if (Files.exists(filePath)) {
                return NbtIo.readCompressed(filePath, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            }
        } catch (IOException e) {
            RussianMoneyMod.LOGGER.error("Ошибка загрузки данных о тюрьме: {}", e.getMessage());
        }
        return null;
    }

    public static void deletePendingJail(UUID playerId) {
        try {
            Path modDir = FMLPaths.GAMEDIR.get().resolve("russianmoneymod").resolve("pending_jail");
            Path filePath = modDir.resolve(playerId.toString() + ".dat");
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            RussianMoneyMod.LOGGER.error("Ошибка удаления pending-файла: {}", e.getMessage());
        }
    }
    
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity(); {
            if (player.getPersistentData().contains("rm_cuffed")) {
                player.getPersistentData().remove("rm_cuffed");
                player.getPersistentData().remove("rm_can_interact");
                player.getPersistentData().remove("rm_following_officer");
                
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(MobEffects.JUMP);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.DIG_SLOWDOWN);
                
                RussianMoneyMod.LOGGER.info("Очищены данные наручников при входе для {}", player.getName().getString());
            }
        }
    }
    
    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        
        if (isCuffed(player)) {
            releaseSuspect(player);
            RussianMoneyMod.LOGGER.info("Наручники сняты с {} (смерть)", player.getName().getString());
        }
    }
    
    @SubscribeEvent
    public static void onPlayerChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity(); {
            if (isCuffed(player)) {
                releaseSuspect(player);
                player.sendSystemMessage(Component.literal("§cНаручники сняты из-за смены измерения"));
                RussianMoneyMod.LOGGER.info("Наручники сняты с {} (смена измерения)", player.getName().getString());
            }
        }
    }
    
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity(); {
            if (isCuffed(player)) {
                releaseSuspect(player);
                RussianMoneyMod.LOGGER.info("Наручники сняты с {} (возрождение)", player.getName().getString());
            }
        }
    }
    
    // ========== СОХРАНЕНИЕ/ЗАГРУЗКА ==========
    
    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag cuffedTag = new CompoundTag();
        for (Map.Entry<UUID, CuffedPlayer> entry : cuffedPlayers.entrySet()) {
            CompoundTag ct = new CompoundTag();
            ct.putUUID("officer", entry.getValue().officerId);
            ct.putBoolean("following", entry.getValue().isFollowing);
            cuffedTag.put(entry.getKey().toString(), ct);
        }
        tag.put("cuffed", cuffedTag);
        
        CompoundTag followTag = new CompoundTag();
        for (Map.Entry<UUID, UUID> entry : followingRelations.entrySet()) {
            followTag.putUUID(entry.getKey().toString(), entry.getValue());
        }
        tag.put("following", followTag);
        
        return tag;
    }
    
    public void load(CompoundTag tag) {
        cuffedPlayers.clear();
        followingRelations.clear();
        
        if (tag.contains("cuffed")) {
            CompoundTag cuffedTag = tag.getCompound("cuffed");
            for (String key : cuffedTag.getAllKeys()) {
                try {
                    CompoundTag ct = cuffedTag.getCompound(key);
                    UUID suspectId = UUID.fromString(key);
                    UUID officerId = ct.getUUID("officer");
                    CuffedPlayer cuffed = new CuffedPlayer(suspectId, officerId);
                    cuffed.isFollowing = ct.getBoolean("following");
                    cuffedPlayers.put(suspectId, cuffed);
                } catch (Exception e) {
                    RussianMoneyMod.LOGGER.error("Ошибка загрузки наручников: {}", e.getMessage());
                }
            }
        }
        
        if (tag.contains("following")) {
            CompoundTag followTag = tag.getCompound("following");
            for (String key : followTag.getAllKeys()) {
                try {
                    followingRelations.put(
                        UUID.fromString(key),
                        followTag.getUUID(key)
                    );
                } catch (Exception e) {}
            }
        }
    }
}