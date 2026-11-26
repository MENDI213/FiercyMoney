package com.mendi.russianmoneymod.police.command;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class PoliceSpawnCommand {

    private static final String SPAWN_FILE = "police_spawn.dat";
    private static BlockPos policeSpawn = null;

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("setpolicespawn")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                policeSpawn = player.blockPosition();
                saveSpawn(player.level());

                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("§9§l╔══════════════════════════╗"));
                player.sendSystemMessage(Component.literal("§9§l║     СПАВН ПОЛИЦИИ         ║"));
                player.sendSystemMessage(Component.literal("§9§l╚══════════════════════════╝"));
                player.sendSystemMessage(Component.literal(" §fСпавн установлен!"));
                player.sendSystemMessage(Component.literal(" §fКоординаты: §e" + 
                    policeSpawn.getX() + " " + policeSpawn.getY() + " " + policeSpawn.getZ()));
                player.sendSystemMessage(Component.literal(""));

                for (int i = 0; i < 20; i++) {
                    player.level().addParticle(
                        net.minecraft.core.particles.ParticleTypes.FIREWORK,
                        player.getX() + (Math.random() - 0.5) * 2,
                        player.getY() + 1,
                        player.getZ() + (Math.random() - 0.5) * 2,
                        0, 0.1, 0
                    );
                }

                return 1;
            }));
    }

    public static void teleportPoliceToSpawn(ServerPlayer player) {
        if (policeSpawn == null) {
            loadSpawn(player.level());
        }

        if (policeSpawn != null) {
            player.teleportTo(
                policeSpawn.getX() + 0.5,
                policeSpawn.getY() + 1,
                policeSpawn.getZ() + 0.5
            );
            RussianMoneyMod.LOGGER.debug("Полицейский {} телепортирован на спавн", player.getName().getString());
        }
    }

    public static boolean isPoliceSpawnSet() {
        return policeSpawn != null;
    }

    private static void saveSpawn(Level level) {
        if (policeSpawn == null) return;

        try {
            Path modDir = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get()
                .resolve("russianmoneymod");
            Files.createDirectories(modDir);

            Path filePath = modDir.resolve(SPAWN_FILE);

            CompoundTag tag = new CompoundTag();
            tag.putInt("x", policeSpawn.getX());
            tag.putInt("y", policeSpawn.getY());
            tag.putInt("z", policeSpawn.getZ());

            NbtIo.writeCompressed(tag, filePath);
            RussianMoneyMod.LOGGER.info("Спавн полиции сохранён: {}", policeSpawn);

        } catch (IOException e) {
            RussianMoneyMod.LOGGER.error("Ошибка сохранения спавна полиции", e);
        }
    }

    private static void loadSpawn(Level level) {
        try {
            Path modDir = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get()
                .resolve("russianmoneymod");
            Path filePath = modDir.resolve(SPAWN_FILE);

            if (Files.exists(filePath)) {
                CompoundTag tag = NbtIo.readCompressed(filePath, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                int x = tag.getInt("x");
                int y = tag.getInt("y");
                int z = tag.getInt("z");
                policeSpawn = new BlockPos(x, y, z);
                RussianMoneyMod.LOGGER.info("Спавн полиции загружен: {}", policeSpawn);
            }
        } catch (IOException e) {
            RussianMoneyMod.LOGGER.error("Ошибка загрузки спавна полиции", e);
        }
    }
}