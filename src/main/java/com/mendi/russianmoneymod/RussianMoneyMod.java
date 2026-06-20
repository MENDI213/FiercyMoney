package com.mendi.russianmoneymod;

import com.mendi.russianmoneymod.bank.BankCommand;
import com.mendi.russianmoneymod.bank.BankSystem;
import com.mendi.russianmoneymod.blocks.ModBlocks;
import com.mendi.russianmoneymod.command.*;
import com.mendi.russianmoneymod.config.*;
import com.mendi.russianmoneymod.entity.ModEntities;
import com.mendi.russianmoneymod.faction.FactionSystem;
import com.mendi.russianmoneymod.faction.SalaryScheduler;
import com.mendi.russianmoneymod.item.ModCreativeModeTabs;
import com.mendi.russianmoneymod.item.ModItems;
import com.mendi.russianmoneymod.jail.*;
import com.mendi.russianmoneymod.jobs.LoaderJob;
import com.mendi.russianmoneymod.jobs.NPCManager;
import com.mendi.russianmoneymod.network.PacketHandler;
import com.mendi.russianmoneymod.plots.PlotSystem;
import com.mendi.russianmoneymod.plots.PlotTextServerHandler;
import com.mendi.russianmoneymod.police.*;
import com.mendi.russianmoneymod.scheduler.PayDayCommand;
import com.mendi.russianmoneymod.scheduler.PayDayScheduler;
import com.mendi.russianmoneymod.wallet.registry.ModMenuTypes;
import com.mendi.russianmoneymod.wanted.WantedSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;

@Mod(RussianMoneyMod.MODID)
public class RussianMoneyMod {
    public static final String MODID = "russianmoneymod";
    public static final Logger LOGGER = LogManager.getLogger();
    private static MinecraftServer serverInstance;

    public RussianMoneyMod(IEventBus modEventBus, ModContainer modContainer) {
        ModMenuTypes.MENUS.register(modEventBus);

        // Конфиги
        /*modContainer.registerConfig(ModConfig.Type.SERVER, JobsConfig.SPEC, "russianmoneymod-server.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, FactionConfig.SPEC, "russianmoneymod-factions.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, LotteryConfig.SPEC, "russianmoneymod-lottery.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, JailConfig.SPEC, "russianmoneymod-jail.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, PoliceConfig.SPEC, "russianmoneymod-police.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, CasinoConfig.SPEC, "russianmoneymod-casino.toml");*/
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC, "FiercyMoney-Config.toml");

        // Предметы/блоки
        ModItems.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.BLOCK_ITEMS.register(modEventBus);
        ModCreativeModeTabs.register(modEventBus);
        ModEntities.register(modEventBus);
        //врем регистрация
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(this);

        // Слушатели
        /*modEventBus.register(LoaderJob.class);
        modEventBus.register(NPCManager.class);
        modEventBus.register(SalaryScheduler.class);
        modEventBus.register(PlotTextServerHandler.class);
        modEventBus.register(JailTimer.class);
        modEventBus.register(JailProtection.class);
        modEventBus.register(PoliceNPC.class);
        modEventBus.register(PayDayScheduler.class);
        modEventBus.register(HandcuffManager.class);
        modEventBus.register(PoliceSpawnHandler.class);*/

        // Конфиг слушатель
        modEventBus.addListener(this::onConfigLoad);
    }

    private void onConfigLoad(ModConfigEvent event) {
        if (event.getConfig().getType() == ModConfig.Type.SERVER) {
            LOGGER.info("Конфиги загружены NeoForge, инициализируем кэш...");
            ConfigManager.loadConfigs();
        }
    }

    // ===== Глобальные события =====
    @SubscribeEvent
    public void registerCommands(RegisterCommandsEvent event) {
        BankCommand.register(event.getDispatcher());
        BankAdminCommand.register(event.getDispatcher());
        BankAdminTakeCommand.register(event.getDispatcher());
        FactionCommand.register(event.getDispatcher());
        MoneyCommand.register(event.getDispatcher());
        PlotCommand.register(event.getDispatcher());
        CasinoCommand.register(event.getDispatcher());
        JobsCommand.register(event.getDispatcher());
        JailCommand.register(event.getDispatcher());
        PoliceCommand.register(event.getDispatcher());
        ConfigReloadCommand.register(event.getDispatcher());
        JailZoneCommand.register(event.getDispatcher());
        PrisonCommand.register(event.getDispatcher());
        BankAdminFreezeCommand.register(event.getDispatcher());
        TaxFreezeCommand.register(event.getDispatcher());
        PayDayCommand.register(event.getDispatcher());
        PoliceSpawnCommand.register(event.getDispatcher());
        SellCommand.register(event.getDispatcher());
        AdventCalendarCommand.register(event.getDispatcher());
        AdventCalendarAdminCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        serverInstance = event.getServer();
        ConfigManager.ensureLoaded();

        var factionSystem = FactionSystem.get(serverInstance.overworld());
        LOGGER.info("========== ФРАКЦИИ ПРИ СТАРТЕ ==========");
        LOGGER.info("Загружено фракций: {}", factionSystem.getFactionCount());
        LOGGER.info("========================================");

        LOGGER.info("FiercyMoney: сервер запущен, системы готовы.");
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        var factionSystem = FactionSystem.get(event.getServer().overworld());
        LOGGER.info("========== СОХРАНЕНИЕ ФРАКЦИЙ ==========");
        LOGGER.info("Сохраняется фракций: {}", factionSystem.getFactionCount());
        factionSystem.setDirty();
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            checkPendingTransfers(player);

            CompoundTag pendingJail = HandcuffManager.loadPendingJail(player.getUUID());
            if (pendingJail != null) {
                JailSystem jail = JailSystem.get(player.level());

                String cellId = pendingJail.getString("cellId");
                int minutes = pendingJail.getInt("minutes");
                String reason = pendingJail.getString("reason");
                String jailedBy = pendingJail.getString("jailedBy");

                LOGGER.info("Загрузка данных тюрьмы для {}: камера={}, минут={}, причина={}",
                        player.getName().getString(), cellId, minutes, reason);

                var cell = jail.getCell(cellId);
                if (cell == null) {
                    cell = jail.getBestCell();
                    LOGGER.info("Камера {} не найдена, используем лучшую доступную", cellId);
                }

                if (cell != null) {
                    var previousMode = player.gameMode.getGameModeForPlayer();
                    var prisoner = new JailSystem.Prisoner(
                            player.getUUID(),
                            player.getName().getString(),
                            cell.id,
                            minutes,
                            jailedBy,
                            reason,
                            previousMode
                    );

                    jail.getPrisoners().put(player.getUUID(), prisoner);
                    cell.occupant = player.getUUID();
                    cell.isOccupied = true;

                    player.getPersistentData().putBoolean("rm_in_jail", true);
                    player.getPersistentData().putLong("jail_time", prisoner.getRemainingSeconds());
                    player.getPersistentData().putString("jail_reason", reason);
                    player.getPersistentData().putLong("jail_cell_pos", cell.pos.asLong());

                    player.setInvulnerable(true);
                    player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);

                    player.teleportTo(
                            cell.pos.getX() + 0.5,
                            cell.pos.getY() + 1,
                            cell.pos.getZ() + 0.5
                    );

                    player.level().playSound(null, player.blockPosition(),
                            net.minecraft.sounds.SoundEvents.IRON_DOOR_CLOSE,
                            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);

                    for (int i = 0; i < 10; i++) {
                        ((ServerLevel) player.level()).sendParticles(
                                net.minecraft.core.particles.ParticleTypes.SMOKE,
                                player.getX(), player.getY() + 1, player.getZ(),
                                1, 0.5, 0.5, 0.5, 0.1
                        );
                    }

                    jail.setDirty();

                    player.sendSystemMessage(Component.literal(""));
                    player.sendSystemMessage(Component.literal("§c§l╔══════════════════════════╗"));
                    player.sendSystemMessage(Component.literal("§c§l║     ВЫ ПОСАЖЕНЫ В ТЮРЬМУ  ║"));
                    player.sendSystemMessage(Component.literal("§c§l╚══════════════════════════╝"));
                    player.sendSystemMessage(Component.literal(" §fПричина: §7" + reason));
                    player.sendSystemMessage(Component.literal(" §fСрок: §e" + minutes + " минут"));
                    player.sendSystemMessage(Component.literal(" §c⚠ Попытка побега из под стражи!"));
                    player.sendSystemMessage(Component.literal(""));

                    HandcuffManager.deletePendingJail(player.getUUID());

                    LOGGER.info("Игрок {} посажен в тюрьму при входе (побег из наручников)",
                            player.getName().getString());
                } else {
                    LOGGER.error("Нет доступных камер для игрока {}!", player.getName().getString());
                    player.sendSystemMessage(Component.literal("§c§l⚠ ОШИБКА: Нет свободных камер! Сообщите администратору."));
                }
            } else {
                player.getPersistentData().remove("rm_cuffed");
                player.getPersistentData().remove("rm_can_interact");
                player.getPersistentData().remove("rm_following_officer");
            }

            WantedSystem wantedSystem = WantedSystem.get(player.level());
            wantedSystem.syncWantedLevel(player);

            var jail = JailSystem.get(player.level());
            if (jail.isInJail(player.getUUID())) {
                var prisoner = jail.getPrisoner(player.getUUID());
                if (prisoner != null) {
                    player.getPersistentData().putLong("jail_time", prisoner.getRemainingSeconds());
                    player.getPersistentData().putString("jail_reason", prisoner.reason != null ? prisoner.reason : "");
                    player.getPersistentData().putBoolean("rm_in_jail", true);

                    var cell = jail.getCell(prisoner.cellId);
                    if (cell != null) {
                        player.teleportTo(
                                cell.pos.getX() + 0.5,
                                cell.pos.getY() + 1,
                                cell.pos.getZ() + 0.5
                        );
                    }
                }
            }

            LOGGER.debug("Player {} logged in", player.getName().getString());
        }
    }

    private void checkPendingTransfers(ServerPlayer player) {
        var bank = BankSystem.get(player.level());
        List<BankSystem.PendingTransfer> transfers = bank.getPendingTransfers(player.getUUID());

        if (transfers.isEmpty()) return;

        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal("§6§l╔══════════════════════════════════╗"));
        player.sendSystemMessage(Component.literal("§6§l║    ПЕРЕВОДЫ ПОКА ВАС НЕ БЫЛО     ║"));
        player.sendSystemMessage(Component.literal("§6§l╚══════════════════════════════════╝"));

        long total = 0;
        for (BankSystem.PendingTransfer t : transfers) {
            player.sendSystemMessage(Component.literal(
                    String.format(" §f[§7%s§f] §a+%,d₽ §fот §e%s",
                            t.getFormattedTime(), t.amount, t.fromName)
            ));
            total += t.amount;
        }

        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal(String.format(
                " §fВсего получено: §a%,d₽", total
        )));
        player.sendSystemMessage(Component.literal(""));

        var acc = bank.getAccount(player.getUUID());
        if (acc != null) {
            player.sendSystemMessage(Component.literal(String.format(
                    " §fТекущий баланс: §a%,d₽", acc.getBalance()
            )));
        }
        player.sendSystemMessage(Component.literal(""));
    }

    public static MinecraftServer getServer() {
        return serverInstance;
    }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var chunk = event.getChunk();
            BlockPos chunkPos = chunk.getPos().getWorldPosition();

            for (var entity : level.getAllEntities()) {
                if (entity != null &&
                        entity.blockPosition().getX() >> 4 == chunk.getPos().x &&
                        entity.blockPosition().getZ() >> 4 == chunk.getPos().z) {

                    if (entity instanceof Villager villager) {
                        if (villager.getTags().contains("russianmoney_police_chief")) {
                            if (!(villager instanceof PoliceNPC)) {
                                LOGGER.warn("Найден обычный житель с тегом полицейского, исправляем...");
                                double x = villager.getX();
                                double y = villager.getY();
                                double z = villager.getZ();
                                villager.discard();
                                PoliceNPC.spawn(level, x, y, z);
                            }
                        }
                    }
                }
            }
        }
    }

    // ===== Клиентский класс для GUI-оверлеев =====
    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void registerGuiOverlays(RegisterGuiLayersEvent event) {
            event.registerAbove(
                VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(MODID, "loader_money_hud"),
                (guiGraphics, partialTick) -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player == null || !mc.player.getPersistentData().getBoolean("rm_has_loader_job")) return;

                    int earned = mc.player.getPersistentData().getInt("rm_earned_money");
                    if (earned > 0) {
                        String text = "Заработано: " + earned + "₽";
                        int width = mc.getWindow().getGuiScaledWidth();
                        int height = mc.getWindow().getGuiScaledHeight();
                        int x = width / 2 - mc.font.width(text) / 2;
                        int y = height - 50;
                        guiGraphics.drawString(mc.font, Component.literal(text), x, y, 0x00FF00);
                    }
                }
            );
        }
    }
}