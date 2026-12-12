package com.aven0x.Velto.platform;

import com.aven0x.Velto.managers.ChatFormatter;
import org.bukkit.event.Listener;

/**
 * What a platform module (paper, bukkit) gives {@code VeltoCore}: its implementations of the
 * common interfaces, plus the steps that use a platform-only API. Implemented by the plugin
 * main class ({@code VeltoPaper}, {@code VeltoBukkit}).
 */
public interface VeltoPlatform {

    VeltoScheduler createScheduler();

    VeltoMessenger createMessenger();

    CommandAbstraction createCommandAbstraction();

    /** Logs the platform line after "[Velto] has been enabled". */
    void logStartup();

    /** The listener that maps this platform's chat and join/quit events to the formatter. */
    Listener createChatListener(ChatFormatter formatter);

    /**
     * Registers the commands through this platform's {@link CommandRegistrar}, now or at the
     * platform's command registration event.
     */
    void registerCommands();
}
