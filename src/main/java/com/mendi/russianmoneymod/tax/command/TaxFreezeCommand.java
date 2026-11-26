package com.mendi.russianmoneymod.tax.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;

import java.util.UUID;

/**
 * Совместимость со старым регистрационным кодом мода.
 * Теперь все команды инспектора зарегистрированы в TaxCommand.
 */
public final class TaxFreezeCommand {
    private TaxFreezeCommand() {}

    public static boolean isTaxInspector(UUID uuid) {
        return false; // Больше не используется
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // Ничего не регистрируем
    }
}