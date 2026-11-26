package com.mendi.russianmoneymod.jobs.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.jobs.block.MiningSpotBlock;
import com.mendi.russianmoneymod.blocks.ModBlocks;
import com.mendi.russianmoneymod.core.config.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class MiningTracker extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_mining_tracker";

    private final Map<BlockPos, PendingRespawn> pendingRespawns = new HashMap<>();

    private record PendingRespawn(long breakTime, MiningSpotBlock.OreType oreType) {}

    public static MiningTracker get(Level level) {
        if (level.isClientSide) return new MiningTracker();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new Factory<>(MiningTracker::new, (tag, provider) -> {
                MiningTracker mt = new MiningTracker();
                mt.load(tag);
                return mt;
            }),
            DATA_NAME
        );
    }

    /** Получить время респавна в тиках для конкретного типа руды */
    private int getRespawnDelayTicks(MiningSpotBlock.OreType oreType) {
        int seconds = switch (oreType) {
            case IRON    -> ServerConfig.COMMON.miner.ironRespawnSeconds.get();     // железо
            case GOLD    -> ServerConfig.COMMON.miner.goldRespawnSeconds.get();     // золото
            case DIAMOND -> ServerConfig.COMMON.miner.diamondRespawnSeconds.get();  // алмаз
        };
        return seconds * 20; // конвертируем в тики
    }

    public void scheduleRespawn(BlockPos pos, long currentGameTime, MiningSpotBlock.OreType oreType) {
        pendingRespawns.put(pos, new PendingRespawn(currentGameTime, oreType));
        setDirty();
    }

    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        boolean changed = false;

        var it = pendingRespawns.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            BlockPos pos = entry.getKey();
            PendingRespawn pending = entry.getValue();
            
            int delayTicks = getRespawnDelayTicks(pending.oreType());

            if (now - pending.breakTime() >= delayTicks) {
                if (level.getBlockState(pos).isAir()) {
                    Block toRestore = switch (pending.oreType()) {
                        case IRON    -> ModBlocks.MINING_SPOT_IRON.get();
                        case GOLD    -> ModBlocks.MINING_SPOT_GOLD.get();
                        case DIAMOND -> ModBlocks.MINING_SPOT_DIAMOND.get();
                    };
                    level.setBlock(pos, toRestore.defaultBlockState(), 3);
                }
                it.remove();
                changed = true;
            }
        }
        if (changed) setDirty();
    }

    public void load(CompoundTag tag) {
        ListTag list = tag.getList("respawns", Tag.TAG_COMPOUND);
        for (Tag t : list) {
            CompoundTag ct = (CompoundTag) t;
            BlockPos pos = BlockPos.of(ct.getLong("pos"));
            long time = ct.getLong("time");
            MiningSpotBlock.OreType oreType;
            try {
                oreType = MiningSpotBlock.OreType.valueOf(ct.getString("ore_type"));
            } catch (Exception e) {
                oreType = MiningSpotBlock.OreType.IRON;
            }
            pendingRespawns.put(pos, new PendingRespawn(time, oreType));
        }
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (var entry : pendingRespawns.entrySet()) {
            CompoundTag ct = new CompoundTag();
            ct.putLong("pos", entry.getKey().asLong());
            ct.putLong("time", entry.getValue().breakTime());
            ct.putString("ore_type", entry.getValue().oreType().name());
            list.add(ct);
        }
        tag.put("respawns", list);
        return tag;
    }
}