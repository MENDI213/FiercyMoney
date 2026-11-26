package com.mendi.russianmoneymod.jobs.data;

import java.util.UUID;

public class TransportOrder {
    public enum Stage {
        WAITING_FOR_LOAD,
        LOADING,
        DRIVING,
        WAITING_FOR_UNLOAD,
        UNLOADING,
        VEHICLE_ESCAPE // ← НОВЫЙ СТЕЙДЖ: игрок вылез из транспорта
    }

    public final UUID playerId;
    public final String deliveryPointName;
    public long stageStartTime;
    public Stage stage;
    public boolean wasMoving = false;
    public boolean loadStarted = false;
    public boolean wasOnVehicle = false; // ← был ли игрок на транспорте

    public TransportOrder(UUID playerId, String deliveryPointName) {
        this.playerId = playerId;
        this.deliveryPointName = deliveryPointName;
        this.stage = Stage.WAITING_FOR_LOAD;
        this.stageStartTime = System.currentTimeMillis();
        this.loadStarted = false;
        this.wasOnVehicle = false;
    }
}