package com.aven0x.VeltoBukkit;

import com.aven0x.Velto.VeltoCore;
import com.aven0x.Velto.VeltoPlugin;
import com.aven0x.Velto.managers.ChatFormatter;
import com.aven0x.Velto.managers.TeleportManager;
import com.aven0x.Velto.platform.CommandAbstraction;
import com.aven0x.Velto.platform.VeltoMessenger;
import com.aven0x.Velto.platform.VeltoPlatform;
import com.aven0x.Velto.platform.VeltoScheduler;
import com.aven0x.Velto.utils.ServerUtil;
import com.aven0x.VeltoBukkit.managers.ChatManager;
import com.aven0x.VeltoBukkit.managers.CommandManager;
import com.aven0x.VeltoBukkit.platform.BukkitCommandAbstraction;
import com.aven0x.VeltoBukkit.platform.BukkitCommandRegistrar;
import com.aven0x.VeltoBukkit.platform.BukkitMessenger;
import com.aven0x.VeltoBukkit.platform.BukkitSchedulerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Spigot / Bukkit entry point. The enable/disable sequence is {@link VeltoCore}'s. */
public class VeltoBukkit extends JavaPlugin implements VeltoPlatform {

    @Override
    public void onEnable() {
        VeltoCore.enable(this, this);
    }

    @Override
    public void onDisable() {
        VeltoCore.disable();
    }

    @Override
    public VeltoScheduler createScheduler() {
        return new BukkitSchedulerAdapter(this);
    }

    @Override
    public VeltoMessenger createMessenger() {
        return new BukkitMessenger();
    }

    @Override
    public CommandAbstraction createCommandAbstraction() {
        return new BukkitCommandAbstraction();
    }

    @Override
    public void logStartup() {
        if (ServerUtil.isPaper()) {
            Bukkit.getLogger().info("[Velto] Paper detected. Use the Velto-paper jar for Paper-only features (like /anvil).");
        } else {
            Bukkit.getLogger().warning("[Velto] Spigot detected. Some features (like /anvil) are disabled.");
        }
    }

    @Override
    public Listener createChatListener(ChatFormatter formatter) {
        return new ChatManager(formatter);
    }

    // Spigot has no command lifecycle event: register right away.
    @Override
    public void registerCommands() {
        CommandManager.registerAllCommands(new BukkitCommandRegistrar());
    }

    public static VeltoBukkit getInstance() {
        return (VeltoBukkit) VeltoPlugin.get();
    }

    public TeleportManager getTeleportManager() {
        return TeleportManager.getInstance();
    }
}
