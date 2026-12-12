package com.aven0x.Velto.platform;

import com.aven0x.Velto.commands.BaseCommand;
import com.aven0x.Velto.utils.CommandUtil;

import java.util.function.Supplier;

/**
 * Registers a command label with the server. Implemented per platform: Paper's Brigadier
 * lifecycle API ({@code PaperCommandRegistrar}) and the Bukkit CommandMap
 * ({@code BukkitCommandRegistrar}). Each platform's CommandManager decides which commands
 * to register and calls {@link #registerEnabled}.
 */
public interface CommandRegistrar {

    /** Registers one label (a command name or an alias) for the command. */
    void register(String label, BaseCommand command);

    /**
     * Registers the command under its name and its commands.yml aliases, unless commands.yml
     * disables it. The command is only constructed when enabled.
     */
    default void registerEnabled(String name, Supplier<? extends BaseCommand> factory) {
        if (!CommandUtil.isEnabled(name)) return;

        BaseCommand command = factory.get();
        register(name, command);
        for (String alias : CommandUtil.getAliases(name)) {
            register(alias, command);
        }
    }
}
