// Файл: JailZoneCommand.java
package com.mendi.russianmoneymod.jail.command;

import com.mendi.russianmoneymod.jail.event.JailZone;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class JailZoneCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("setjailzone")
            .requires(s -> s.hasPermission(2))
            .executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();

                JailZone zone = JailZone.get(player.level());
                zone.setZone(player.blockPosition());

                // Визуализация зоны
                for (int x = -5; x <= 5; x+=2) {
                    for (int z = -5; z <= 5; z+=2) {
                        for (int y = -5; y <= 5; y+=2) {
                            if (Math.abs(x) == 5 || Math.abs(y) == 5 || Math.abs(z) == 5) {
                                player.level().addParticle(ParticleTypes.END_ROD,
                                    player.getX() + x, 
                                    player.getY() + y, 
                                    player.getZ() + z,
                                    0, 0.1, 0);
                            }
                        }
                    }
                }

                ctx.getSource().sendSuccess(() -> 
                    Component.literal("§a✓ Зона КПЗ установлена! (5x5 блоков)"), true);

                return 1;
            }));
    }
}