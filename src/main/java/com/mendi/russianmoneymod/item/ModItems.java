package com.mendi.russianmoneymod.item;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.blocks.ModBlocks;
import com.mendi.russianmoneymod.wallet.WalletItem;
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

    // Купюры (stack size 64)
    public static final Supplier<Item> RUBLE_50 = ITEMS.register("50_rubliei", 
        () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_100 = ITEMS.register("100_rubliei", 
        () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_200 = ITEMS.register("200_rubliei", 
        () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_500 = ITEMS.register("500_rubliei", 
        () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_1000 = ITEMS.register("1000_rubliei", 
        () -> new Item(new Item.Properties().stacksTo(64)));
    public static final Supplier<Item> RUBLE_5000 = ITEMS.register("5000_rubliei", 
        () -> new Item(new Item.Properties().stacksTo(64)));

    // Кошелёк (stack size 1)
    public static final Supplier<Item> WALLET = ITEMS.register("wallet",
            () -> new WalletItem(new Item.Properties().stacksTo(1)));

    // Груз (ящик) (stack size 1)
    public static final Supplier<Item> CARGO_BOX = ITEMS.register("cargo_box",
            () -> new CargoBoxItem(new Item.Properties().stacksTo(1)));

    // Банковская карта (stack size 1)
    public static final Supplier<Item> BANK_CARD = ITEMS.register("bank_card",
            () -> new BankCardItem(new Item.Properties().stacksTo(1)));

    // Лотерейные билеты (stack size 64)
    public static final Supplier<Item> LOTTERY_TICKET_COMMON = ITEMS.register("lottery_ticket_common",
        () -> new LotteryTicketItem(new Item.Properties().stacksTo(64), LotteryTicketItem.TicketRarity.COMMON));
    public static final Supplier<Item> LOTTERY_TICKET_RARE = ITEMS.register("lottery_ticket_rare",
        () -> new LotteryTicketItem(new Item.Properties().stacksTo(64), LotteryTicketItem.TicketRarity.RARE));
    public static final Supplier<Item> LOTTERY_TICKET_EPIC = ITEMS.register("lottery_ticket_epic",
        () -> new LotteryTicketItem(new Item.Properties().stacksTo(64), LotteryTicketItem.TicketRarity.EPIC));
    public static final Supplier<Item> LOTTERY_TICKET_LEGENDARY = ITEMS.register("lottery_ticket_legendary",
        () -> new LotteryTicketItem(new Item.Properties().stacksTo(64), LotteryTicketItem.TicketRarity.LEGENDARY));

    // Полицейские предметы
    public static final Supplier<Item> HANDCUFFS = ITEMS.register("handcuffs",
        () -> new HandcuffsItem(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> HANDCUFF_KEY = ITEMS.register("handcuff_key",
        () -> new HandcuffKeyItem(new Item.Properties().stacksTo(16)));

    // Отмычка для тюрьмы (stack size 1)
    public static final Supplier<Item> LOCKPICK = ITEMS.register("lockpick",
        () -> new LockpickItem(new Item.Properties().stacksTo(1)));

        //шахтер
    public static final Supplier<Item> MINED_IRON = ITEMS.register("mined_iron",
            () -> new MinedResourceItem(new Item.Properties().stacksTo(64), MinedResourceItem.ResourceType.IRON));
    public static final Supplier<Item> MINED_GOLD = ITEMS.register("mined_gold",
            () -> new MinedResourceItem(new Item.Properties().stacksTo(64), MinedResourceItem.ResourceType.GOLD));
    public static final Supplier<Item> MINED_DIAMOND = ITEMS.register("mined_diamond",
            () -> new MinedResourceItem(new Item.Properties().stacksTo(64), MinedResourceItem.ResourceType.DIAMOND));

    // Документы (stack size 1)
    public static final Supplier<Item> LICENZI = ITEMS.register("licenzi", 
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> PASPORT = ITEMS.register("pasport", 
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> PRAVA = ITEMS.register("prava", 
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> ZEMLA = ITEMS.register("zemla", 
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> YDO_FSB = ITEMS.register("ydo_fsb", 
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final Supplier<Item> YDO_MVD = ITEMS.register("ydo_mvd", 
        () -> new Item(new Item.Properties().stacksTo(1)));

    public static final Supplier<Item> POLICE_COMPASS = ITEMS.register("police_compass",
        () -> new PoliceCompassItem(new Item.Properties().stacksTo(1)));

    // Еда (stack size 64)
    public static final Supplier<Item> DOSHIRAKC = ITEMS.register("doshirakc", 
        () -> new DoshirakItem());

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ITEMS.register(bus);
    }

    @SubscribeEvent
    public static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "russian_money_tab"))) {
            // Купюры
            event.accept(new ItemStack(RUBLE_50.get(), 1));
            event.accept(new ItemStack(RUBLE_100.get(), 1));
            event.accept(new ItemStack(RUBLE_200.get(), 1));
            event.accept(new ItemStack(RUBLE_500.get(), 1));
            event.accept(new ItemStack(RUBLE_1000.get(), 1));
            event.accept(new ItemStack(RUBLE_5000.get(), 1));
            
            // Блоки
            try { event.accept(new ItemStack(ModBlocks.LOADER_START.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.LOADER_END.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.ATM.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.PRISON_WALL.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.PRISON_DOOR.get(), 1)); } catch (Exception e) {}
            
            // Предметы
            event.accept(new ItemStack(WALLET.get(), 1));
            event.accept(new ItemStack(CARGO_BOX.get(), 1));
            event.accept(new ItemStack(BANK_CARD.get(), 1));
            event.accept(new ItemStack(DOSHIRAKC.get(), 1));
            event.accept(new ItemStack(LICENZI.get(), 1));
            event.accept(new ItemStack(PASPORT.get(), 1));
            event.accept(new ItemStack(PRAVA.get(), 1));
            event.accept(new ItemStack(ZEMLA.get(), 1));
            event.accept(new ItemStack(YDO_FSB.get(), 1));
            event.accept(new ItemStack(YDO_MVD.get(), 1));
            
            // Лотерейные билеты
            event.accept(new ItemStack(LOTTERY_TICKET_COMMON.get(), 1));
            event.accept(new ItemStack(LOTTERY_TICKET_RARE.get(), 1));
            event.accept(new ItemStack(LOTTERY_TICKET_EPIC.get(), 1));
            event.accept(new ItemStack(LOTTERY_TICKET_LEGENDARY.get(), 1));
            
            // Полицейское снаряжение
            event.accept(new ItemStack(HANDCUFFS.get(), 1));
            event.accept(new ItemStack(HANDCUFF_KEY.get(), 1));
            event.accept(new ItemStack(LOCKPICK.get(), 1));
            event.accept(new ItemStack(POLICE_COMPASS.get(), 1));
            
            // Шахтёрские блоки
            try { event.accept(new ItemStack(ModBlocks.MINING_SPOT_IRON.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.MINING_SPOT_GOLD.get(), 1)); } catch (Exception e) {}
            try { event.accept(new ItemStack(ModBlocks.MINING_SPOT_DIAMOND.get(), 1)); } catch (Exception e) {}
            
            // Добытые ресурсы (для теста)
            event.accept(new ItemStack(MINED_IRON.get(), 1));
            event.accept(new ItemStack(MINED_GOLD.get(), 1));
            event.accept(new ItemStack(MINED_DIAMOND.get(), 1));
        }
    }
}