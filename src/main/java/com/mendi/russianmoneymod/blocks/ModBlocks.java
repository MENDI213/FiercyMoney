package com.mendi.russianmoneymod.blocks;

import com.mendi.russianmoneymod.RussianMoneyMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;
import com.mendi.russianmoneymod.bank.block.ATMBlock;
import com.mendi.russianmoneymod.jail.block.PrisonDoorBlock;
import com.mendi.russianmoneymod.jail.block.PrisonWallBlock;
import com.mendi.russianmoneymod.jobs.block.MiningSpotBlock;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, RussianMoneyMod.MODID);
    public static final DeferredRegister<Item> BLOCK_ITEMS =
            DeferredRegister.create(Registries.ITEM, RussianMoneyMod.MODID);

    // ── Loader блоки ──────────────────────────────────────────────
    public static final Supplier<Block> LOADER_START = BLOCKS.register("loader_start",
            () -> new ModBlockDescriptions.LoaderStartBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).sound(SoundType.METAL)
                    .strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().requiresCorrectToolForDrops()));
    public static final Supplier<Item> LOADER_START_ITEM = BLOCK_ITEMS.register("loader_start",
            () -> new BlockItem(LOADER_START.get(), new Item.Properties()));

    public static final Supplier<Block> LOADER_END = BLOCKS.register("loader_end",
            () -> new ModBlockDescriptions.LoaderEndBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).sound(SoundType.METAL)
                    .strength(-1.0F, 3600000.0F).noLootTable().noOcclusion().requiresCorrectToolForDrops()));
    public static final Supplier<Item> LOADER_END_ITEM = BLOCK_ITEMS.register("loader_end",
            () -> new BlockItem(LOADER_END.get(), new Item.Properties()));

    // ── ATM ───────────────────────────────────────────────────────
    public static final Supplier<Block> ATM = BLOCKS.register("atm",
            () -> new ATMBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL).sound(SoundType.METAL)
                    .strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()));
    public static final Supplier<Item> ATM_ITEM = BLOCK_ITEMS.register("atm",
            () -> new BlockItem(ATM.get(), new Item.Properties()));

    // ── Тюрьма ───────────────────────────────────────────────────
    public static final Supplier<Block> PRISON_WALL = BLOCKS.register("prison_wall",
            () -> new PrisonWallBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).sound(SoundType.STONE)
                    .strength(-1.0F, 3600000.0F).noLootTable().requiresCorrectToolForDrops()));
    public static final Supplier<Item> PRISON_WALL_ITEM = BLOCK_ITEMS.register("prison_wall",
            () -> new BlockItem(PRISON_WALL.get(), new Item.Properties()));

    public static final Supplier<Block> PRISON_DOOR = BLOCKS.register("prison_door",
    () -> new PrisonDoorBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.METAL)
        .sound(SoundType.METAL)
        .strength(-1.0F, 3600000.0F)
        .noOcclusion()
        .noLootTable()
        .requiresCorrectToolForDrops()
    ));
    public static final Supplier<Item> PRISON_DOOR_ITEM = BLOCK_ITEMS.register("prison_door",
            () -> new BlockItem(PRISON_DOOR.get(), new Item.Properties()));

    // ── Mining Spot — три отдельных блока (железо / золото / алмаз) ──
    public static final Supplier<Block> MINING_SPOT_IRON = BLOCKS.register("mining_spot_iron",
            () -> new MiningSpotBlock(MiningSpotBlock.OreType.IRON));
    public static final Supplier<Item> MINING_SPOT_IRON_ITEM = BLOCK_ITEMS.register("mining_spot_iron",
            () -> new BlockItem(MINING_SPOT_IRON.get(), new Item.Properties()));

    public static final Supplier<Block> MINING_SPOT_GOLD = BLOCKS.register("mining_spot_gold",
            () -> new MiningSpotBlock(MiningSpotBlock.OreType.GOLD));
    public static final Supplier<Item> MINING_SPOT_GOLD_ITEM = BLOCK_ITEMS.register("mining_spot_gold",
            () -> new BlockItem(MINING_SPOT_GOLD.get(), new Item.Properties()));

    public static final Supplier<Block> MINING_SPOT_DIAMOND = BLOCKS.register("mining_spot_diamond",
            () -> new MiningSpotBlock(MiningSpotBlock.OreType.DIAMOND));
    public static final Supplier<Item> MINING_SPOT_DIAMOND_ITEM = BLOCK_ITEMS.register("mining_spot_diamond",
            () -> new BlockItem(MINING_SPOT_DIAMOND.get(), new Item.Properties()));

    // Старый MINING_SPOT оставляем как алиас на железо чтобы не ломать старый код
    /** @deprecated Используй MINING_SPOT_IRON / GOLD / DIAMOND */
    @Deprecated
    public static final Supplier<Block> MINING_SPOT = MINING_SPOT_IRON;
}