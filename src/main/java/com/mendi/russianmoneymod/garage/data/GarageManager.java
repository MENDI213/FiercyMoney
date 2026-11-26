package com.mendi.russianmoneymod.garage.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import com.mendi.russianmoneymod.garage.util.VehicleSafetyUtil;
import com.mendi.russianmoneymod.garage.util.VehicleStorageUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Collectors;

public class GarageManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_garage";

    private final Map<UUID, OwnedVehicle> vehicles = new HashMap<>();
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    public static GarageManager get(Level level) {
        if (level.isClientSide) return new GarageManager();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                GarageManager::new,
                (tag, provider) -> { GarageManager m = new GarageManager(); m.load(tag); return m; }
            ),
            DATA_NAME
        );
    }

    public OwnedVehicle getVehicle(UUID id) { return vehicles.get(id); }
    public Collection<OwnedVehicle> getAllVehicles() { return Collections.unmodifiableCollection(vehicles.values()); }

    @Nullable
    public OwnedVehicle findByName(ServerPlayer player, String name) {
        if (name == null || name.isBlank()) return null;
        String low = name.toLowerCase();
        for (OwnedVehicle v : getPlayerVehicles(player.getUUID())) {
            if (v.getParkedName().toLowerCase().equals(low)) return v;
        }
        List<OwnedVehicle> matches = new ArrayList<>();
        for (OwnedVehicle v : getPlayerVehicles(player.getUUID())) {
            if (v.getParkedName().toLowerCase().startsWith(low)) matches.add(v);
        }
        return matches.size() == 1 ? matches.get(0) : null;
    }

    @Nullable
    public OwnedVehicle findForSaleByName(String name) {
        if (name == null || name.isBlank()) return null;
        String low = name.toLowerCase();
        for (OwnedVehicle v : getVehiclesForSale()) {
            if (v.getParkedName().toLowerCase().equals(low)) return v;
        }
        List<OwnedVehicle> matches = new ArrayList<>();
        for (OwnedVehicle v : getVehiclesForSale()) {
            if (v.getParkedName().toLowerCase().startsWith(low)) matches.add(v);
        }
        return matches.size() == 1 ? matches.get(0) : null;
    }

    public boolean isNameTaken(UUID owner, String name) {
        String low = name.toLowerCase();
        for (OwnedVehicle v : vehicles.values()) {
            if (v.getOwnerUUID().equals(owner) && v.getParkedName().toLowerCase().equals(low)) return true;
        }
        return false;
    }

    public boolean isValidName(String name) {
        if (name == null || name.isBlank() || name.length() > 32) return false;
        return name.matches("[a-zA-Zа-яА-Я0-9_\\- ]+");
    }

    public List<OwnedVehicle> getPlayerVehicles(UUID playerId) {
        return vehicles.values().stream()
            .filter(v -> v.getOwnerUUID().equals(playerId))
            .sorted(Comparator.comparingLong(OwnedVehicle::getCreatedAt))
            .collect(Collectors.toList());
    }

    public int getVehicleCount(UUID playerId) {
        return (int) vehicles.values().stream().filter(v -> v.getOwnerUUID().equals(playerId)).count();
    }

    public boolean canOwnMoreVehicles(UUID playerId) {
        return getVehicleCount(playerId) < ServerConfig.COMMON.garage.maxVehiclesPerPlayer.get();
    }

    public List<OwnedVehicle> getVehiclesForSale() {
        return vehicles.values().stream()
            .filter(v -> v.isForSale() && v.getState() == VehicleState.PARKED)
            .sorted(Comparator.comparingLong(OwnedVehicle::getSalePrice))
            .collect(Collectors.toList());
    }

    public void addVehicleFromAdmin(OwnedVehicle vehicle) {
        vehicles.put(vehicle.getVehicleId(), vehicle);
        setDirty();
    }

    // ===== PARK =====
    public boolean parkVehicle(ServerPlayer player, Entity entity, String requestedName) {
        if (isOnCooldown(player.getUUID(), "park")) return failCooldown(player);
        if (!isValidName(requestedName)) {
            player.sendSystemMessage(Component.literal("§c✖ Имя: 1-32 символа, буквы/цифры/_/-/пробел"));
            return false;
        }
        if (isNameTaken(player.getUUID(), requestedName)) {
            player.sendSystemMessage(Component.literal("§c✖ Имя §e" + requestedName + " §cзанято."));
            return false;
        }

        boolean isIV = VehicleStorageUtil.isIVVehicle(entity);
        OwnedVehicle existing = findByActiveEntity(entity.getUUID());

        // ===== IV-машина: ищем предмет в инвентаре =====
        if (isIV) {
            ItemStack item = VehicleStorageUtil.findIVVehicleItem(player);
            if (item == null || item.isEmpty()) {
                player.sendSystemMessage(Component.literal(
                    "§c✖ Для парковки IV-машины сначала сломайте её гаечным ключом " +
                    "(Shift + ЛКМ), чтобы получить предмет в инвентарь. Потом введите /garage park <имя>."));
                return false;
            }

            CompoundTag itemNbt = VehicleStorageUtil.saveItemToNbt(item);
            if (itemNbt == null) {
                player.sendSystemMessage(Component.literal("§c✖ Не удалось сохранить предмет."));
                return false;
            }

            if (existing != null) {
                if (!existing.getOwnerUUID().equals(player.getUUID()) && !player.hasPermissions(2)) {
                    player.sendSystemMessage(Component.literal("§c✖ Не ваша машина."));
                    return false;
                }
                existing.setVehicleNbt(itemNbt);
                existing.setParkedName(requestedName);
                existing.setDisplayName(requestedName);
                existing.setItemBased(true);
                existing.setState(VehicleState.PARKED);
                existing.setActiveEntityUuid(null);
                existing.setParkedLocation(entity.getX(), entity.getY(), entity.getZ(),
                    entity.getYRot(), entity.getXRot(),
                    entity.level().dimension().location().toString());
            } else {
                if (!canOwnMoreVehicles(player.getUUID()) && !player.hasPermissions(2)) {
                    player.sendSystemMessage(Component.literal("§c✖ Лимит: "
                        + ServerConfig.COMMON.garage.maxVehiclesPerPlayer.get()));
                    return false;
                }
                OwnedVehicle nv = new OwnedVehicle(
                    UUID.randomUUID(), player.getUUID(), player.getName().getString(),
                    entity.getType().toString(), requestedName, itemNbt
                );
                nv.setParkedName(requestedName);
                nv.setItemBased(true);
                nv.setParkedLocation(entity.getX(), entity.getY(), entity.getZ(),
                    entity.getYRot(), entity.getXRot(),
                    entity.level().dimension().location().toString());
                vehicles.put(nv.getVehicleId(), nv);
            }

            item.shrink(1);
            VehicleStorageUtil.forceRemoveEntity(entity);
            setDirty();
            setCooldown(player.getUUID(), "park");
            player.sendSystemMessage(Component.literal("§a✓ IV-машина §e" + requestedName + " §aсохранена!"));
            return true;
        }

        // ===== Не-IV: старый путь =====
        if (existing != null) {
            if (!existing.getOwnerUUID().equals(player.getUUID()) && !player.hasPermissions(2)) {
                player.sendSystemMessage(Component.literal("§c✖ Не ваша машина."));
                return false;
            }
            CompoundTag nbt = VehicleStorageUtil.saveEntityToNbt(entity);
            if (nbt == null) { player.sendSystemMessage(Component.literal("§c✖ Ошибка сохранения.")); return false; }
            existing.setVehicleNbt(nbt);
            existing.setParkedName(requestedName);
            existing.setDisplayName(requestedName);
            existing.setItemBased(false);
            existing.setState(VehicleState.PARKED);
            existing.setActiveEntityUuid(null);
            existing.setParkedLocation(entity.getX(), entity.getY(), entity.getZ(),
                entity.getYRot(), entity.getXRot(), entity.level().dimension().location().toString());
            VehicleStorageUtil.forceRemoveEntity(entity);
            setDirty();
            setCooldown(player.getUUID(), "park");
            player.sendSystemMessage(Component.literal("§a✓ Машина §e" + requestedName + " §aприпаркована!"));
            return true;
        }

        boolean canCapture = ServerConfig.COMMON.garage.allowCapturingUnownedVehicles.get() || player.hasPermissions(2);
        if (!canCapture) {
            player.sendSystemMessage(Component.literal("§c✖ Машина не в вашем гараже."));
            return false;
        }
        if (!canOwnMoreVehicles(player.getUUID()) && !player.hasPermissions(2)) {
            player.sendSystemMessage(Component.literal("§c✖ Лимит: " + ServerConfig.COMMON.garage.maxVehiclesPerPlayer.get()));
            return false;
        }
        CompoundTag nbt = VehicleStorageUtil.saveEntityToNbt(entity);
        if (nbt == null) { player.sendSystemMessage(Component.literal("§c✖ Ошибка сохранения.")); return false; }
        OwnedVehicle nv = new OwnedVehicle(UUID.randomUUID(), player.getUUID(),
            player.getName().getString(), entity.getType().toString(), requestedName, nbt);
        nv.setParkedName(requestedName);
        nv.setItemBased(false);
        nv.setParkedLocation(entity.getX(), entity.getY(), entity.getZ(),
            entity.getYRot(), entity.getXRot(), entity.level().dimension().location().toString());
        vehicles.put(nv.getVehicleId(), nv);
        VehicleStorageUtil.forceRemoveEntity(entity);
        setDirty();
        setCooldown(player.getUUID(), "park");
        player.sendSystemMessage(Component.literal("§a✓ Машина §e" + requestedName + " §aприпаркована!"));
        return true;
    }

    private OwnedVehicle findByActiveEntity(UUID uuid) {
        for (OwnedVehicle v : vehicles.values()) if (uuid.equals(v.getActiveEntityUuid())) return v;
        return null;
    }

    // ===== UNPARK =====
    public boolean unparkVehicle(ServerPlayer player, OwnedVehicle vehicle) {
        if (!vehicle.getOwnerUUID().equals(player.getUUID()) && !player.hasPermissions(2)) {
            player.sendSystemMessage(Component.literal("§c✖ Не ваша машина."));
            return false;
        }

        // IV-машина: выдаём предмет
        if (vehicle.isItemBased()) {
            CompoundTag nbt = vehicle.getVehicleNbt();
            ItemStack item = ItemStack.parseOptional(player.level().registryAccess(), nbt);
            if (item.isEmpty()) {
                player.sendSystemMessage(Component.literal("§c✖ Не удалось восстановить предмет."));
                return false;
            }
            if (!player.getInventory().add(item)) player.drop(item, false);
            vehicle.setState(VehicleState.PARKED);
            vehicle.setActiveEntityUuid(null);
            setDirty();
            player.sendSystemMessage(Component.literal("§a✓ Предмет §e" + vehicle.getParkedName()
                + " §aвыдан. Поставьте машину ПКМ по земле."));
            return true;
        }

        // Не-IV: старый путь
        if (vehicle.getState() == VehicleState.SPAWNED) {
            Entity existing = findActiveEntity(vehicle, player.getServer());
            if (existing != null && existing.isAlive() && !existing.isRemoved()) {
                player.sendSystemMessage(Component.literal("§c✖ Машина уже в мире."));
                return false;
            }
            vehicle.setState(VehicleState.PARKED);
            vehicle.setActiveEntityUuid(null);
            setDirty();
        }
        if (isOnCooldown(player.getUUID(), "unpark")) return failCooldown(player);
        if (vehicle.getParkedDimension() == null) {
            player.sendSystemMessage(Component.literal("§c✖ Позиция не найдена."));
            return false;
        }
        ResourceLocation dimLoc = ResourceLocation.tryParse(vehicle.getParkedDimension());
        if (dimLoc == null) { player.sendSystemMessage(Component.literal("§c✖ Измерение.")); return false; }
        ServerLevel level = findLevel(player.getServer(), dimLoc);
        if (level == null) { player.sendSystemMessage(Component.literal("§c✖ Мир не найден.")); return false; }
        Vec3 pos = new Vec3(vehicle.getParkedX(), vehicle.getParkedY(), vehicle.getParkedZ());
        if (!VehicleSafetyUtil.isSafeSpawn(level, pos, 2)) {
            player.sendSystemMessage(Component.literal("§c✖ Место заблокировано. Используйте /garage tp " + vehicle.getParkedName()));
            return false;
        }
        Entity spawned = VehicleStorageUtil.createEntityFromNbt(vehicle.getVehicleNbt(), level, pos,
            vehicle.getParkedYaw(), vehicle.getParkedPitch());
        if (spawned == null || !level.addFreshEntity(spawned) || !spawned.isAlive()) {
            player.sendSystemMessage(Component.literal("§c✖ Не удалось создать машину."));
            return false;
        }
        vehicle.setState(VehicleState.SPAWNED);
        vehicle.setActiveEntityUuid(spawned.getUUID());
        setDirty();
        setCooldown(player.getUUID(), "unpark");
        player.sendSystemMessage(Component.literal("§a✓ Машина §e" + vehicle.getParkedName() + " §aвыехала!"));
        return true;
    }

    // ===== TELEPORT =====
    public boolean teleportVehicleToPlayer(ServerPlayer player, OwnedVehicle vehicle) {
        if (!vehicle.getOwnerUUID().equals(player.getUUID()) && !player.hasPermissions(2)) {
            player.sendSystemMessage(Component.literal("§c✖ Не ваша машина."));
            return false;
        }
        if (isOnCooldown(player.getUUID(), "tp")) return failCooldown(player);

        // IV: просто выдаём предмет (телепорт = получение предмета в инвентарь)
        if (vehicle.isItemBased()) {
            CompoundTag nbt = vehicle.getVehicleNbt();
            ItemStack item = ItemStack.parseOptional(player.level().registryAccess(), nbt);
            if (item.isEmpty()) { player.sendSystemMessage(Component.literal("§c✖ Ошибка.")); return false; }
            if (!player.getInventory().add(item)) player.drop(item, false);
            vehicle.setState(VehicleState.PARKED);
            vehicle.setActiveEntityUuid(null);
            setDirty();
            player.sendSystemMessage(Component.literal("§a✓ Предмет §e" + vehicle.getParkedName()
                + " §aтелепортирован в инвентарь. Поставьте ПКМ."));
            return true;
        }

        int cost = ServerConfig.COMMON.garage.teleportCost.get();
        if (cost > 0 && !player.hasPermissions(2)) {
            BankSystem bank = BankSystem.get(player.level());
            var acc = bank.getAccount(player.getUUID());
            if (acc == null || acc.getBalance() < cost) {
                player.sendSystemMessage(Component.literal("§c✖ Нужно " + cost + "₽.")); return false;
            }
            if (!acc.withdrawPayment(player, cost)) { player.sendSystemMessage(Component.literal("§c✖ Ошибка.")); return false; }
            bank.setDirty();
        }
        ServerLevel level = (ServerLevel) player.level();
        Vec3 spawnPos = player.position().add(player.getLookAngle().scale(3));
        spawnPos = new Vec3(spawnPos.x, player.getY(), spawnPos.z);
        if (!level.isLoaded(net.minecraft.core.BlockPos.containing(spawnPos))) {
            player.sendSystemMessage(Component.literal("§c✖ Чанк не загружен.")); return false;
        }
        if (vehicle.getState() == VehicleState.SPAWNED) {
            Entity existing = findActiveEntity(vehicle, player.getServer());
            if (existing != null && existing.isAlive() && !existing.isRemoved()) {
                existing.teleportTo(spawnPos.x, spawnPos.y, spawnPos.z);
                setCooldown(player.getUUID(), "tp");
                player.sendSystemMessage(Component.literal("§a✓ Телепортировано."));
                return true;
            }
            vehicle.setState(VehicleState.PARKED);
            vehicle.setActiveEntityUuid(null);
            setDirty();
        }
        if (!VehicleSafetyUtil.isSafeSpawn(level, spawnPos, 2)) {
            player.sendSystemMessage(Component.literal("§c✖ Нет места.")); return false;
        }
        Entity spawned = VehicleStorageUtil.createEntityFromNbt(vehicle.getVehicleNbt(), level, spawnPos,
            player.getYRot(), 0);
        if (spawned == null || !level.addFreshEntity(spawned) || !spawned.isAlive()) {
            player.sendSystemMessage(Component.literal("§c✖ Ошибка создания.")); return false;
        }
        vehicle.setState(VehicleState.SPAWNED);
        vehicle.setActiveEntityUuid(spawned.getUUID());
        setDirty();
        setCooldown(player.getUUID(), "tp");
        player.sendSystemMessage(Component.literal("§a✓ §e" + vehicle.getParkedName() + " §aтелепортирована!"));
        return true;
    }

    public boolean renameVehicle(ServerPlayer player, OwnedVehicle v, String newName) {
        if (!v.getOwnerUUID().equals(player.getUUID()) && !player.hasPermissions(2)) return false;
        if (!isValidName(newName)) { player.sendSystemMessage(Component.literal("§c✖ Имя.")); return false; }
        if (!v.getParkedName().equalsIgnoreCase(newName) && isNameTaken(player.getUUID(), newName)) {
            player.sendSystemMessage(Component.literal("§c✖ Имя занято.")); return false;
        }
        v.setParkedName(newName);
        v.setDisplayName(newName);
        setDirty();
        player.sendSystemMessage(Component.literal("§a✓ Переименовано в §e" + newName));
        return true;
    }

    public boolean destroyVehicle(ServerPlayer player, OwnedVehicle v) {
        if (!v.getOwnerUUID().equals(player.getUUID()) && !player.hasPermissions(2)) return false;
        vehicles.remove(v.getVehicleId());
        setDirty();
        if (v.getState() == VehicleState.SPAWNED) {
            Entity e = findActiveEntity(v, player.getServer());
            if (e != null) VehicleStorageUtil.forceRemoveEntity(e);
        }
        player.sendSystemMessage(Component.literal("§c✓ §e" + v.getParkedName() + " §cуничтожена."));
        return true;
    }

    public boolean listForSale(ServerPlayer player, OwnedVehicle v, long price) {
        if (!ServerConfig.COMMON.garage.allowTrading.get()) return false;
        if (!v.getOwnerUUID().equals(player.getUUID())) return false;
        if (v.getState() != VehicleState.PARKED) {
            player.sendSystemMessage(Component.literal("§c✖ Машина должна быть PARKED.")); return false;
        }
        long max = ServerConfig.COMMON.garage.maxSalePrice.get();
        if (price < 1 || price > max) { player.sendSystemMessage(Component.literal("§c✖ Цена.")); return false; }
        v.setForSale(true);
        v.setSalePrice(price);
        setDirty();
        player.sendSystemMessage(Component.literal("§a✓ §e" + v.getParkedName() + " §aвыставлена за §e" + price + "₽"));
        return true;
    }

    public boolean cancelSale(ServerPlayer player, OwnedVehicle v) {
        if (!v.getOwnerUUID().equals(player.getUUID())) return false;
        v.clearSale();
        setDirty();
        player.sendSystemMessage(Component.literal("§a✓ Снято."));
        return true;
    }

    public boolean buyVehicle(ServerPlayer buyer, OwnedVehicle v) {
        if (!v.isForSale() || v.getState() != VehicleState.PARKED) return false;
        if (v.getOwnerUUID().equals(buyer.getUUID())) return false;
        if (!canOwnMoreVehicles(buyer.getUUID())) {
            buyer.sendSystemMessage(Component.literal("§c✖ Лимит.")); return false;
        }
        if (isNameTaken(buyer.getUUID(), v.getParkedName())) {
            buyer.sendSystemMessage(Component.literal("§c✖ Имя занято.")); return false;
        }
        long price = v.getSalePrice();
        BankSystem bank = BankSystem.get(buyer.level());
        var buyerAcc = bank.getAccount(buyer.getUUID());
        if (buyerAcc == null || buyerAcc.getBalance() < price) {
            buyer.sendSystemMessage(Component.literal("§c✖ Нужно " + price + "₽.")); return false;
        }
        if (!buyerAcc.withdrawPayment(buyer, (int) Math.min(price, Integer.MAX_VALUE))) return false;
        UUID sellerId = v.getOwnerUUID();
        var sellerAcc = bank.getAccount(sellerId);
        if (sellerAcc != null) sellerAcc.deposit(price);
        bank.setDirty();
        v.setOwnerUUID(buyer.getUUID());
        v.setOwnerName(buyer.getName().getString());
        v.clearSale();
        setDirty();
        buyer.sendSystemMessage(Component.literal("§a✓ Куплено §e" + v.getParkedName() + " §aза §e" + price + "₽"));
        return true;
    }

    public String adminDeleteVehicle(OwnedVehicle v) {
        vehicles.remove(v.getVehicleId());
        setDirty();
        if (v.getState() == VehicleState.SPAWNED && v.getActiveEntityUuid() != null) {
            var server = RussianMoneyMod.getServer();
            if (server != null) {
                for (ServerLevel l : server.getAllLevels()) {
                    Entity e = l.getEntity(v.getActiveEntityUuid());
                    if (e != null) { VehicleStorageUtil.forceRemoveEntity(e); break; }
                }
            }
        }
        return v.getParkedName();
    }

    public void handleVehicleEntityDestroyed(UUID entityUuid) {
        OwnedVehicle v = findByActiveEntity(entityUuid);
        if (v == null) return;
        if (ServerConfig.COMMON.garage.autoRecoverOnDestroy.get()) {
            v.setState(VehicleState.PARKED);
            v.setActiveEntityUuid(null);
        } else {
            vehicles.remove(v.getVehicleId());
        }
        setDirty();
    }

    @Nullable
    public Entity findActiveEntity(OwnedVehicle v, MinecraftServer server) {
        if (v.getActiveEntityUuid() == null || server == null) return null;
        for (ServerLevel l : server.getAllLevels()) {
            Entity e = l.getEntity(v.getActiveEntityUuid());
            if (e != null) return e;
        }
        return null;
    }

    @Nullable
    private ServerLevel findLevel(MinecraftServer server, ResourceLocation dim) {
        if (server == null) return null;
        for (ServerLevel l : server.getAllLevels()) if (l.dimension().location().equals(dim)) return l;
        return null;
    }

    private boolean isOnCooldown(UUID playerId, String action) {
        Map<String, Long> map = cooldowns.get(playerId);
        if (map == null) return false;
        Long until = map.get(action);
        return until != null && System.currentTimeMillis() < until;
    }

    private void setCooldown(UUID playerId, String action) {
        int secs = switch (action) {
            case "park" -> ServerConfig.COMMON.garage.parkCooldownSeconds.get();
            case "unpark" -> ServerConfig.COMMON.garage.unparkCooldownSeconds.get();
            case "tp" -> ServerConfig.COMMON.garage.teleportCooldownSeconds.get();
            default -> 0;
        };
        if (secs > 0) cooldowns.computeIfAbsent(playerId, k -> new HashMap<>()).put(action, System.currentTimeMillis() + secs * 1000L);
    }

    private boolean failCooldown(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("§c✖ Кулдаун!"));
        return false;
    }

    @Override
    public @NotNull CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (OwnedVehicle v : vehicles.values()) list.add(v.save());
        tag.put("vehicles", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        vehicles.clear();
        if (tag.contains("vehicles")) {
            ListTag list = tag.getList("vehicles", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                try {
                    OwnedVehicle v = OwnedVehicle.load((CompoundTag) t);
                    vehicles.put(v.getVehicleId(), v);
                } catch (Exception e) { RussianMoneyMod.LOGGER.error("[Garage] Load: {}", e.getMessage()); }
            }
        }
    }
}