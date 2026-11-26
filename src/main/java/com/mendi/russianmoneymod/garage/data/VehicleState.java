package com.mendi.russianmoneymod.garage.data;

public enum VehicleState {
    PARKED("§aПрипаркована"),
    SPAWNED("§eВ мире");

    private final String display;

    VehicleState(String display) {
        this.display = display;
    }

    public String getDisplay() {
        return display;
    }
}