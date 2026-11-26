package com.mendi.russianmoneymod.items;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.item.BankCardItem;
import com.mendi.russianmoneymod.blocks.ModBlocks;
import com.mendi.russianmoneymod.core.item.BlockRemoverItem;
import com.mendi.russianmoneymod.core.item.NPCRemoverItem;
import com.mendi.russianmoneymod.jail.item.CriminalLockpickItem;
import com.mendi.russianmoneymod.jail.item.LockpickItem;
import com.mendi.russianmoneymod.jobs.item.CargoBoxItem;
import com.mendi.russianmoneymod.jobs.item.MinedResourceItem;
import com.mendi.russianmoneymod.lottery.item.LotteryTicketItem;
import com.mendi.russianmoneymod.passport.PassportItem;
import com.mendi.russianmoneymod.phone.PhoneItem;
import com.mendi.russianmoneymod.police.item.HandcuffKeyItem;
import com.mendi.russianmoneymod.police.item.HandcuffsItem;
import com.mendi.russianmoneymod.police.item.PoliceCompassItem;
import com.mendi.russianmoneymod.bandit.item.RopeItem;
import com.mendi.russianmoneymod.wallet.item.WalletItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, RussianMoneyMod.MODID);

    // ===== КУПЮРЫ =====
    public static final Supplier<Item> RUBLE_50 = ITEMS.register("50_rubliei", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_100 = ITEMS.register("100_rubliei", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_200 = ITEMS.register("200_rubliei", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_500 = ITEMS.register("500_rubliei", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_1000 = ITEMS.register("1000_rubliei", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_5000 = ITEMS.register("5000_rubliei", () -> new Item(new Item.Properties().stacksTo(64)));

    // ===== КАРТЫ (3 штуки) =====
    public static final Supplier<Item> BANK_CARD_STANDART = ITEMS.register("bank_card_standart",
            () -> new BankCardItem(new Item.Properties().stacksTo(1)));

    public static final Supplier<Item> BANK_CARD_GOLD = ITEMS.register("bank_card_gold",
            () -> new BankCardItem(new Item.Properties().stacksTo(1)));

    public static final Supplier<Item> BANK_CARD_PLATINUM = ITEMS.register("bank_card_platinum",
            () -> new BankCardItem(new Item.Properties().stacksTo(1)));

    // ===== КОШЕЛЁК =====
    public static final Supplier<Item> WALLET = ITEMS.register("wallet",
            () -> new WalletItem(new Item.Properties().stacksTo(1)));

    // ===== ГРУЗ =====
    public static final Supplier<Item> CARGO_BOX = ITEMS.register("cargo_box",
            () -> new CargoBoxItem(new Item.Properties().stacksTo(1)));

    // ===== ЛОТЕРЕЙНЫЕ БИЛЕТЫ =====
    public static final Supplier<Item> LOTTERY_TICKET_COMMON = ITEMS.register("lottery_ticket_common",
            () -> new LotteryTicketItem(new Item.Properties().stacksTo(64), LotteryTicketItem.TicketRarity.COMMON));
    public static final Supplier<Item> LOTTERY_TICKET_RARE = ITEMS.register("lottery_ticket_rare",
            () -> new LotteryTicketItem(new Item.Properties().stacksTo(64), LotteryTicketItem.TicketRarity.RARE));
    public static final Supplier<Item> LOTTERY_TICKET_EPIC = ITEMS.register("lottery_ticket_epic",
            () -> new LotteryTicketItem(new Item.Properties().stacksTo(64), LotteryTicketItem.TicketRarity.EPIC));
    public static final Supplier<Item> LOTTERY_TICKET_LEGENDARY = ITEMS.register("lottery_ticket_legendary",
            () -> new LotteryTicketItem(new Item.Properties().stacksTo(64), LotteryTicketItem.TicketRarity.LEGENDARY));

    // ===== ПОЛИЦЕЙСКИЕ ПРЕДМЕТЫ =====
    public static final Supplier<Item> HANDCUFFS = ITEMS.register("handcuffs",
            () -> new HandcuffsItem(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> HANDCUFF_KEY = ITEMS.register("handcuff_key",
            () -> new HandcuffKeyItem(new Item.Properties().stacksTo(16)));

    // ===== ОТМЫЧКИ =====
    public static final Supplier<Item> LOCKPICK = ITEMS.register("lockpick",
            () -> new LockpickItem(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> CRIMINAL_LOCKPICK = ITEMS.register("criminal_lockpick",
            () -> new CriminalLockpickItem(new Item.Properties().stacksTo(1)));

    // ===== АДМИНСКИЕ ПРЕДМЕТЫ =====
    public static final Supplier<Item> NPC_REMOVER = ITEMS.register("npc_remover",
            () -> new NPCRemoverItem(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> BLOCK_REMOVER = ITEMS.register("block_remover",
            () -> new BlockRemoverItem(new Item.Properties().stacksTo(64)));

    // ===== ВЕРЁВКА БАНДИТА =====
    public static final Supplier<Item> ROPE = ITEMS.register("rope",
            () -> new RopeItem(new Item.Properties().stacksTo(16)));

    // ===== БАНДИТСКИЙ МЕШОК НА ГОЛОВУ =====
    public static final Supplier<Item> BANDIT_BAG = ITEMS.register("bandit_bag",
            () -> new com.mendi.russianmoneymod.blindfold.item.BlindfoldItem(new Item.Properties().stacksTo(16)));

    // ===== ШАХТЁРСКИЕ РЕСУРСЫ =====
    public static final Supplier<Item> MINED_IRON = ITEMS.register("mined_iron",
            () -> new MinedResourceItem(new Item.Properties().stacksTo(64), MinedResourceItem.ResourceType.IRON));
    public static final Supplier<Item> MINED_GOLD = ITEMS.register("mined_gold",
            () -> new MinedResourceItem(new Item.Properties().stacksTo(64), MinedResourceItem.ResourceType.GOLD));
    public static final Supplier<Item> MINED_DIAMOND = ITEMS.register("mined_diamond",
            () -> new MinedResourceItem(new Item.Properties().stacksTo(64), MinedResourceItem.ResourceType.DIAMOND));

    // ===== ДОКУМЕНТЫ =====
    public static final Supplier<Item> LICENZI = ITEMS.register("licenzi", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> PASPORT = ITEMS.register("pasport", () -> new PassportItem(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> PRAVA = ITEMS.register("prava", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> ZEMLA = ITEMS.register("zemla", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> YDO_FSB = ITEMS.register("ydo_fsb", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> YDO_MVD = ITEMS.register("ydo_mvd", () -> new Item(new Item.Properties().stacksTo(1)));

    // ===== ПОЛИЦЕЙСКИЙ КОМПАС =====
    public static final Supplier<Item> POLICE_COMPASS = ITEMS.register("police_compass",
            () -> new PoliceCompassItem(new Item.Properties().stacksTo(1)));

    // ===== ЕДА =====
    public static final Supplier<Item> DOSHIRAKC = ITEMS.register("doshirakc", () -> new DoshirakItem());

    public static final Supplier<Item> PHONE = ITEMS.register("phone", () -> new PhoneItem(new Item.Properties().stacksTo(1)));

    // ===== ЯЙЦА ПРИЗЫВА NPC =====
    public static final Supplier<Item> LOADER_NPC_SPAWN_EGG = ITEMS.register("loader_npc_spawn_egg",
            () -> new net.minecraft.world.item.SpawnEggItem(net.minecraft.world.entity.EntityType.VILLAGER, 0x8B8B8B, 0xFF6B00, new Item.Properties()));
    public static final Supplier<Item> MINER_NPC_SPAWN_EGG = ITEMS.register("miner_npc_spawn_egg",
            () -> new net.minecraft.world.item.SpawnEggItem(net.minecraft.world.entity.EntityType.VILLAGER, 0x8B8B8B, 0xFFAA00, new Item.Properties()));
    public static final Supplier<Item> FARMER_NPC_SPAWN_EGG = ITEMS.register("farmer_npc_spawn_egg",
            () -> new net.minecraft.world.item.SpawnEggItem(net.minecraft.world.entity.EntityType.VILLAGER, 0x8B8B8B, 0x00AA00, new Item.Properties()));
    public static final Supplier<Item> TAXI_NPC_SPAWN_EGG = ITEMS.register("taxi_npc_spawn_egg",
            () -> new net.minecraft.world.item.SpawnEggItem(net.minecraft.world.entity.EntityType.VILLAGER, 0x8B8B8B, 0xFFFF00, new Item.Properties()));
    public static final Supplier<Item> POLICE_CHIEF_SPAWN_EGG = ITEMS.register("police_chief_spawn_egg",
            () -> new net.minecraft.world.item.SpawnEggItem(net.minecraft.world.entity.EntityType.VILLAGER, 0x8B8B8B, 0x0055FF, new Item.Properties()));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ITEMS.register(bus);
    }

    @SubscribeEvent
    public static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "russian_money_tab"))) {

            // ===== КУПЮРЫ =====
            event.accept(new ItemStack(RUBLE_50.get(), 1));
            event.accept(new ItemStack(RUBLE_100.get(), 1));
            event.accept(new ItemStack(RUBLE_200.get(), 1));
            event.accept(new ItemStack(RUBLE_500.get(), 1));
            event.accept(new ItemStack(RUBLE_1000.get(), 1));
            event.accept(new ItemStack(RUBLE_5000.get(), 1));

            // ===== 3 КАРТЫ =====
            event.accept(new ItemStack(BANK_CARD_STANDART.get(), 1));
            event.accept(new ItemStack(BANK_CARD_GOLD.get(), 1));
            event.accept(new ItemStack(BANK_CARD_PLATINUM.get(), 1));

            // ===== БЛОКИ =====
            try { event.accept(new ItemStack(ModBlocks.LOADER_START.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.LOADER_END.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.ATM.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.PRISON_WALL.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.PRISON_DOOR.get(), 1)); } catch (Exception e) {}

            // ===== ПРЕДМЕТЫ =====
            event.accept(new ItemStack(WALLET.get(), 1));
            event.accept(new ItemStack(CARGO_BOX.get(), 1));
            event.accept(new ItemStack(DOSHIRAKC.get(), 1));
            event.accept(new ItemStack(LICENZI.get(), 1));
            event.accept(new ItemStack(PASPORT.get(), 1));
            event.accept(new ItemStack(PRAVA.get(), 1));
            event.accept(new ItemStack(ZEMLA.get(), 1));
            event.accept(new ItemStack(YDO_FSB.get(), 1));
            event.accept(new ItemStack(YDO_MVD.get(), 1));

            // ===== ЛОТЕРЕЙНЫЕ БИЛЕТЫ =====
            event.accept(new ItemStack(LOTTERY_TICKET_COMMON.get(), 1));
            event.accept(new ItemStack(LOTTERY_TICKET_RARE.get(), 1));
            event.accept(new ItemStack(LOTTERY_TICKET_EPIC.get(), 1));
            event.accept(new ItemStack(LOTTERY_TICKET_LEGENDARY.get(), 1));

            // ===== ПОЛИЦЕЙСКОЕ =====
            event.accept(new ItemStack(HANDCUFFS.get(), 1));
            event.accept(new ItemStack(HANDCUFF_KEY.get(), 1));

            // ===== ОТМЫЧКИ =====
            event.accept(new ItemStack(LOCKPICK.get(), 1));
            event.accept(new ItemStack(CRIMINAL_LOCKPICK.get(), 1));

            // ===== АДМИНСКИЕ ПРЕДМЕТЫ =====
            event.accept(new ItemStack(NPC_REMOVER.get(), 1));
            event.accept(new ItemStack(BLOCK_REMOVER.get(), 1));

            // ===== ВЕРЁВКА =====
            event.accept(new ItemStack(ROPE.get(), 1));
            event.accept(new ItemStack(BANDIT_BAG.get(), 1));

            // ===== КОМПАС =====
            event.accept(new ItemStack(POLICE_COMPASS.get(), 1));

            // ===== ШАХТЁРСКИЕ БЛОКИ =====
            try { event.accept(new ItemStack(ModBlocks.MINING_SPOT_IRON.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.MINING_SPOT_GOLD.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.MINING_SPOT_DIAMOND.get(), 1)); } catch (Exception e) {}

            // ===== ДОБЫТЫЕ РЕСУРСЫ =====
            event.accept(new ItemStack(MINED_IRON.get(), 1));
            event.accept(new ItemStack(MINED_GOLD.get(), 1));
            event.accept(new ItemStack(MINED_DIAMOND.get(), 1));

            // ===== ЯЙЦА ПРИЗЫВА NPC =====
            event.accept(new ItemStack(LOADER_NPC_SPAWN_EGG.get(), 1));
            event.accept(new ItemStack(MINER_NPC_SPAWN_EGG.get(), 1));
            event.accept(new ItemStack(FARMER_NPC_SPAWN_EGG.get(), 1));
            event.accept(new ItemStack(TAXI_NPC_SPAWN_EGG.get(), 1));
            event.accept(new ItemStack(POLICE_CHIEF_SPAWN_EGG.get(), 1));

            event.accept(new ItemStack(ModItems.PHONE.get(), 1));
        }
    }
}