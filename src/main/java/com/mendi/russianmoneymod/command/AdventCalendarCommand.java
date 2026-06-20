package com.mendi.russianmoneymod.command;

import com.mendi.russianmoneymod.network.OpenAdventScreenPacket;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class AdventCalendarCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("advent")
            .executes(ctx -> {
                if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                    PacketDistributor.sendToPlayer(player, new OpenAdventScreenPacket());
                }
                return 1;
            })
        );
    }
}