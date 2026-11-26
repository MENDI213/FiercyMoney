package com.mendi.russianmoneymod.jobs.data;

import net.minecraft.core.BlockPos;

public class DeliveryPoint {
    public final String name;
    public final BlockPos pos;
    public final int reward; // награда за доставку

    public DeliveryPoint(String name, BlockPos pos, int reward) {
        this.name = name;
        this.pos = pos;
        this.reward = reward;
    }
}