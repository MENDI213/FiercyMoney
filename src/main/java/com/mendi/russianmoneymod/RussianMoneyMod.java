package com.mendi.russianmoneymod;

import com.mendi.russianmoneymod.bandit.BanditEventHandler;
import com.mendi.russianmoneymod.bandit.BanditInteractionHandler;
import com.mendi.russianmoneymod.bandit.BanditManager;
import com.mendi.russianmoneymod.bandit.BanditTickHandler;
import com.mendi.russianmoneymod.bank.command.*;
import com.mendi.russianmoneymod.bank.crypto.CryptoManager;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.blindfold.BlindfoldManager;
import com.mendi.russianmoneymod.blocks.ModBlocks;
import com.mendi.russianmoneymod.casino.command.CasinoCommand;
import com.mendi.russianmoneymod.market.MarketManager;
import com.mendi.russianmoneymod.notification.NotificationCommand;
import com.mendi.russianmoneymod.passport.PassportCommand;
import com.mendi.russianmoneymod.passport.PassportManager;
import com.mendi.russianmoneymod.market.MarketCommand;
import com.mendi.russianmoneymod.police.handcuff.HandcuffEventHandler;
import com.mendi.russianmoneymod.police.handcuff.HandcuffInteractionHandler;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import com.mendi.russianmoneymod.police.handcuff.HandcuffTickHandler;
import com.mendi.russianmoneymod.commands.*;
import com.mendi.russianmoneymod.core.config.*;
import com.mendi.russianmoneymod.core.entity.ModEntities;
import com.mendi.russianmoneymod.faction.command.FactionCommand;
import com.mendi.russianmoneymod.faction.data.FactionSystem;
import com.mendi.russianmoneymod.faction.event.SalaryScheduler;
import com.mendi.russianmoneymod.garage.command.GarageCommand;
import com.mendi.russianmoneymod.garage.command.GarageAdminCommand;
import com.mendi.russianmoneymod.items.ModCreativeModeTabs;
import com.mendi.russianmoneymod.items.ModItems;
import com.mendi.russianmoneymod.jail.data.JailSystem;
import com.mendi.russianmoneymod.jail.command.JailCommand;
import com.mendi.russianmoneymod.jail.command.JailZoneCommand;
import com.mendi.russianmoneymod.jail.command.PrisonCommand;
import com.mendi.russianmoneymod.jobs.command.TaxiCommand;
import com.mendi.russianmoneymod.jobs.command.FarmCommand;
import com.mendi.russianmoneymod.jobs.command.JobsCommand;
import com.mendi.russianmoneymod.jobs.command.LoaderCommand;
import com.mendi.russianmoneymod.jobs.command.SellCommand;
import com.mendi.russianmoneymod.jobs.data.FarmManager;
import com.mendi.russianmoneymod.jobs.event.LoaderJob;
import com.mendi.russianmoneymod.jobs.npc.NPCManager;
import com.mendi.russianmoneymod.core.network.PacketHandler;
import com.mendi.russianmoneymod.plots.command.PlotCommand;
import com.mendi.russianmoneymod.plots.data.PlotSystem;
import com.mendi.russianmoneymod.plots.event.PlotTextServerHandler;
import com.mendi.russianmoneymod.police.npc.PoliceNPCRenderer;
import com.mendi.russianmoneymod.police.entity.PoliceNPC;
import com.mendi.russianmoneymod.police.command.PoliceCommand;
import com.mendi.russianmoneymod.police.command.PoliceSpawnCommand;
import com.mendi.russianmoneymod.tax.command.TaxCommand;
import com.mendi.russianmoneymod.tax.command.TaxFreezeCommand;
import com.mendi.russianmoneymod.tax.data.TaxManager;
import com.mendi.russianmoneymod.core.event.PayDayScheduler;
import com.mendi.russianmoneymod.core.util.ModMenuTypes;
import com.mendi.russianmoneymod.wanted.data.WantedSystem;
import com.mendi.russianmoneymod.police.search.*;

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
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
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
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC, "FiercyMoney-Config.toml");

        // Предметы/блоки
        ModItems.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.BLOCK_ITEMS.register(modEventBus);
        ModCreativeModeTabs.register(modEventBus);
        ModEntities.register(modEventBus);
        
        // Регистрируем обработчики событий
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(this);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(HandcuffEventHandler.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(HandcuffTickHandler.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(HandcuffInteractionHandler.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(BanditEventHandler.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(BanditTickHandler.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(BanditInteractionHandler.class);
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
        TaxFreezeCommand.register(event.getDispatcher());
        PayDayCommand.register(event.getDispatcher());
        PoliceSpawnCommand.register(event.getDispatcher());
        RestraintCommand.register(event.getDispatcher());
        SellCommand.register(event.getDispatcher());
        LoaderCommand.register(event.getDispatcher());
        TaxiCommand.register(event.getDispatcher());
        FarmCommand.register(event.getDispatcher());
        TaxCommand.register(event.getDispatcher());
        OffshoreCommand.register(event.getDispatcher());
        //CryptoCommand.register(event.getDispatcher());
        BankCardCommand.register(event.getDispatcher());
        MarketCommand.register(event.getDispatcher());
        PassportCommand.register(event.getDispatcher());
        NotificationCommand.register(event.getDispatcher());
        SearchCommand.register(event.getDispatcher());
        GarageCommand.register(event.getDispatcher());
        GarageAdminCommand.register(event.getDispatcher());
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
        
        // ===== КРИПТА ВЫКЛЮЧЕНА - УДАЛЯЕМ ВСЕ ВАЛЮТЫ =====
        try {
            CryptoManager cm = CryptoManager.get(serverInstance.overworld());
            cm.getCurrencies().clear(); // Удаляем все валюты
            cm.setDirty();
            LOGGER.info("КРИПТОВАЛЮТА ОТКЛЮЧЕНА И ОЧИЩЕНА!");
        } catch (Exception e) {
            LOGGER.error("Ошибка очистки крипты: {}", e.getMessage());
        }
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
            PassportManager.get(player.level()).resetPlayTime(player);
            PassportManager.get(player.level()).syncFromSystems(player);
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
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // снять наручники
            if (HandcuffManager.isCuffed(player)) {
                HandcuffManager.releaseSuspect(player);
            }
            // снять верёвку
            if (BanditManager.isTied(player)) {
                BanditManager.untiePlayer(player);
            }
            // снять мешок
            if (BlindfoldManager.isBlindfolded(player)) {
                BlindfoldManager.remove(player);
            }
        }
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

    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void registerGuiOverlays(RegisterGuiLayersEvent event) {
            // ---- HUD грузчика ----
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

            // ---- HUD для фермера (автобусник временно убран) ----
            event.registerAbove(
                VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(MODID, "jobs_hud"),
                (guiGraphics, partialTick) -> {
                    Minecraft mc = Minecraft.getInstance();
                    net.minecraft.world.entity.player.Player player = mc.player;
                    if (player == null) return;

                    int yOffset = 10;
                    int x = 10;

                    // ---- Фермер ----
                    try {
                        FarmManager farmManager = FarmManager.get(player.level());
                        FarmManager.ActiveFarmTask farmTask = farmManager.getActiveTask(player.getUUID());
                        
                        if (farmTask != null) {
                            String status;
                            if (farmTask.hasCrop) {
                                status = "§a🌾 Собран урожай! Несите на мельницу! (§e" + farmTask.amountCollected + "§a ед.)";
                            } else {
                                status = "§e🌾 Сбор урожая... Идите к точке сбора!";
                            }
                            
                            int textWidth = mc.font.width(status);
                            guiGraphics.fill(x - 4, yOffset - 4, x + textWidth + 8, yOffset + 14, 0xCC000000);
                            guiGraphics.drawString(mc.font, Component.literal(status), x, yOffset, 0xFFFFFF, true);
                            yOffset += 22;
                        }
                    } catch (Exception ignored) {}

                    // ---- Статус фермы ----
                    try {
                        FarmManager farmManager = FarmManager.get(player.level());
                        int currentHarvest = farmManager.getCurrentHarvest();
                        int maxHarvest = farmManager.getMaxHarvestGoal();
                        
                        if (currentHarvest > 0 || farmManager.getTotalHarvested() > 0) {
                            String harvestStatus = "§6📦 Урожай на ферме: §e" + currentHarvest + "/" + maxHarvest;
                            
                            if (currentHarvest >= maxHarvest) {
                                harvestStatus = "§a§l✅ ФЕРМА ГОТОВА К ВЫВОЗУ! (" + currentHarvest + "/" + maxHarvest + ")";
                            }
                            
                            int textWidth = mc.font.width(harvestStatus);
                            guiGraphics.fill(x - 4, yOffset - 4, x + textWidth + 8, yOffset + 14, 0xCC000000);
                            guiGraphics.drawString(mc.font, Component.literal(harvestStatus), x, yOffset, 0xFFFFFF, true);
                        }
                    } catch (Exception ignored) {}
                }
            );
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.POLICE_NPC.get(), PoliceNPCRenderer::new);
            RussianMoneyMod.LOGGER.info("Зарегистрирован рендер для PoliceNPC");
        }
    }
    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 == 0) {
            TaxManager.get(event.getServer().overworld()).checkTaxes();
        }
    }
    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Выход из игры в наручниках считается побегом из-под стражи.
        if (HandcuffManager.isCuffed(player)) {
            // ===== ПОЛУЧАЕМ УРОВЕНЬ РОЗЫСКА =====
            WantedSystem wantedSystem = WantedSystem.get(player.level());
            WantedSystem.WantedPlayer wanted = wantedSystem.getWanted(player.getUUID());
            
            // ===== РАССЧИТЫВАЕМ ВРЕМЯ В ТЮРЬМЕ ИЗ РОЗЫСКА =====
            int jailMinutes;
            if (wanted != null) {
                // Берем время из уровня розыска
                jailMinutes = ConfigManager.getJailTimeForStars(wanted.level.getLevel());
                // Добавляем штраф за побег из-под стражи (+50%)
                jailMinutes = (int) (jailMinutes * 1.5);
            } else {
                // Если нет розыска - стандартное время из конфига
                jailMinutes = ServerConfig.COMMON.jail.defaultJailTime.get();
            }
            
            // Ограничиваем минимальное время
            if (jailMinutes < 10) jailMinutes = 10;

            // Сохраняем данные для тюрьмы
            HandcuffManager.savePendingJail(player, jailMinutes, 
                "Выход из игры в наручниках" + (wanted != null ? " (розыск " + wanted.level.getLevel() + "★)" : ""));

            // Добавляем звезды розыска
            wantedSystem.addWantedStars(player.getUUID(), 3, "Выход из игры в наручниках");

            // Сразу снимаем ограничения. Сохранённый инвентарь будет возвращён,
            // а при следующем входе pending_jail снова посадит игрока в камеру.
            HandcuffManager.releaseSuspect(player);

            LOGGER.warn("Игрок {} вышел из игры в наручниках: +3 розыска, тюрьма на {} мин.",
                    player.getName().getString(), jailMinutes);
        }

        PassportManager.get(player.level()).updatePlayTime(player);
    }
}