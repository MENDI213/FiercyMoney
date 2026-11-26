package com.mendi.russianmoneymod.garage.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class OwnedVehicle {
    private final UUID vehicleId;
    private UUID ownerUUID;
    private String ownerName;
    private final String vehicleTypeId;
    private String displayName;
    private String parkedName;
    private CompoundTag vehicleNbt;
    private VehicleState state;
    private UUID activeEntityUuid;
    private boolean itemBased; // true = NBT предмета (IV), false = NBT сущности

    private double parkedX, parkedY, parkedZ;
    private float parkedYaw, parkedPitch;
    private String parkedDimension;

    private boolean forSale;
    private long salePrice;

    private final long createdAt;
    private long lastModified;
    private String category;

    public OwnedVehicle(UUID vehicleId, UUID ownerUUID, String ownerName,
                        String vehicleTypeId, String displayName, CompoundTag vehicleNbt) {
        this.vehicleId = vehicleId;
        this.ownerUUID = ownerUUID;
        this.ownerName = ownerName;
        this.vehicleTypeId = vehicleTypeId;
        this.displayName = displayName;
        this.parkedName = displayName;
        this.vehicleNbt = vehicleNbt.copy();
        this.state = VehicleState.PARKED;
        this.createdAt = System.currentTimeMillis();
        this.lastModified = this.createdAt;
        this.category = "civilian";
        this.itemBased = false;
    }

    public UUID getVehicleId() { return vehicleId; }
    public UUID getOwnerUUID() { return ownerUUID; }
    public String getOwnerName() { return ownerName; }
    public String getVehicleTypeId() { return vehicleTypeId; }
    public String getDisplayName() { return displayName; }
    public String getParkedName() { return parkedName != null ? parkedName : displayName; }
    public CompoundTag getVehicleNbt() { return vehicleNbt; }
    public VehicleState getState() { return state; }
    public UUID getActiveEntityUuid() { return activeEntityUuid; }
    public boolean isItemBased() { return itemBased; }
    public double getParkedX() { return parkedX; }
    public double getParkedY() { return parkedY; }
    public double getParkedZ() { return parkedZ; }
    public float getParkedYaw() { return parkedYaw; }
    public float getParkedPitch() { return parkedPitch; }
    public String getParkedDimension() { return parkedDimension; }
    public boolean isForSale() { return forSale; }
    public long getSalePrice() { return salePrice; }
    public long getCreatedAt() { return createdAt; }
    public long getLastModified() { return lastModified; }
    public String getCategory() { return category; }
    public String getIdShort() { return vehicleId.toString().substring(0, 8); }

    public void setOwnerUUID(UUID owner) { this.ownerUUID = owner; touch(); }
    public void setOwnerName(String name) { this.ownerName = name; touch(); }
    public void setDisplayName(String name) { this.displayName = name; touch(); }
    public void setParkedName(String name) { this.parkedName = name; touch(); }
    public void setVehicleNbt(CompoundTag nbt) { this.vehicleNbt = nbt.copy(); touch(); }
    public void setState(VehicleState state) { this.state = state; touch(); }
    public void setActiveEntityUuid(UUID uuid) { this.activeEntityUuid = uuid; touch(); }
    public void setItemBased(boolean v) { this.itemBased = v; touch(); }
    public void setForSale(boolean v) { this.forSale = v; touch(); }
    public void setSalePrice(long price) { this.salePrice = price; touch(); }
    public void setCategory(String c) { this.category = c; touch(); }

    public void setParkedLocation(double x, double y, double z, float yaw, float pitch, String dim) {
        this.parkedX = x; this.parkedY = y; this.parkedZ = z;
        this.parkedYaw = yaw; this.parkedPitch = pitch;
        this.parkedDimension = dim;
        touch();
    }

    public Vec3 getParkedVec() { return new Vec3(parkedX, parkedY, parkedZ); }
    public void clearSale() { this.forSale = false; this.salePrice = 0; touch(); }
    private void touch() { this.lastModified = System.currentTimeMillis(); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("vehicleId", vehicleId);
        tag.putUUID("ownerUUID", ownerUUID);
        tag.putString("ownerName", ownerName);
        tag.putString("vehicleTypeId", vehicleTypeId);
        tag.putString("displayName", displayName);
        if (parkedName != null) tag.putString("parkedName", parkedName);
        tag.put("vehicleNbt", vehicleNbt);
        tag.putString("state", state.name());
        if (activeEntityUuid != null) tag.putUUID("activeEntityUuid", activeEntityUuid);
        tag.putBoolean("itemBased", itemBased);
        tag.putDouble("parkedX", parkedX);
        tag.putDouble("parkedY", parkedY);
        tag.putDouble("parkedZ", parkedZ);
        tag.putFloat("parkedYaw", parkedYaw);
        tag.putFloat("parkedPitch", parkedPitch);
        if (parkedDimension != null) tag.putString("parkedDimension", parkedDimension);
        tag.putBoolean("forSale", forSale);
        tag.putLong("salePrice", salePrice);
        tag.putLong("createdAt", createdAt);
        tag.putLong("lastModified", lastModified);
        tag.putString("category", category);
        return tag;
    }

    public static OwnedVehicle load(CompoundTag tag) {
        OwnedVehicle v = new OwnedVehicle(
            tag.getUUID("vehicleId"),
            tag.getUUID("ownerUUID"),
            tag.getString("ownerName"),
            tag.getString("vehicleTypeId"),
            tag.getString("displayName"),
            tag.getCompound("vehicleNbt")
        );
        v.state = VehicleState.valueOf(tag.getString("state"));
        if (tag.hasUUID("activeEntityUuid")) v.activeEntityUuid = tag.getUUID("activeEntityUuid");
        v.itemBased = tag.getBoolean("itemBased");
        v.parkedX = tag.getDouble("parkedX");
        v.parkedY = tag.getDouble("parkedY");
        v.parkedZ = tag.getDouble("parkedZ");
        v.parkedYaw = tag.getFloat("parkedYaw");
        v.parkedPitch = tag.getFloat("parkedPitch");
        v.parkedDimension = tag.getString("parkedDimension");
        v.forSale = tag.getBoolean("forSale");
        v.salePrice = tag.getLong("salePrice");
        v.lastModified = tag.getLong("lastModified");
        v.category = tag.contains("category") ? tag.getString("category") : "civilian";
        if (tag.contains("parkedName")) v.parkedName = tag.getString("parkedName");
        return v;
    }
}