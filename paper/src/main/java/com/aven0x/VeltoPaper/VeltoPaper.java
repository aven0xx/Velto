package com.aven0x.VeltoPaper;

import com.aven0x.Velto.VeltoCore;
import com.aven0x.Velto.VeltoPlugin;
import com.aven0x.Velto.managers.ChatFormatter;
import com.aven0x.Velto.managers.TeleportManager;
import com.aven0x.Velto.platform.CommandAbstraction;
import com.aven0x.Velto.platform.VeltoMessenger;
import com.aven0x.Velto.platform.VeltoPlatform;
import com.aven0x.Velto.platform.VeltoScheduler;
import com.aven0x.VeltoPaper.managers.ChatManager;
import com.aven0x.VeltoPaper.managers.CommandManager;
import com.aven0x.VeltoPaper.platform.AdventureMessenger;
import com.aven0x.VeltoPaper.platform.FoliaScheduler;
import com.aven0x.VeltoPaper.platform.PaperCommandAbstraction;
import com.aven0x.VeltoPaper.platform.PaperCommandRegistrar;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Paper / Folia entry point. The enable/disable sequence is {@link VeltoCore}'s. */
@SuppressWarnings("UnstableApiUsage")
public class VeltoPaper extends JavaPlugin implements VeltoPlatform {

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
        return new FoliaScheduler(this);
    }

    @Override
    public VeltoMessenger createMessenger() {
        return new AdventureMessenger();
    }

    @Override
    public CommandAbstraction createCommandAbstraction() {
        return new PaperCommandAbstraction();
    }

    @Override
    public void logStartup() {
        Bukkit.getLogger().info("[Velto] Paper detected. All features enabled.");
    }

    @Override
    public Listener createChatListener(ChatFormatter formatter) {
        return new ChatManager(formatter);
    }

    // Paper's native lifecycle API (no reflection).
    @Override
    public void registerCommands() {
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                CommandManager.registerAllCommands(new PaperCommandRegistrar(event.registrar())));
    }

    public static VeltoPaper getInstance() {
        return (VeltoPaper) VeltoPlugin.get();
    }

    public TeleportManager getTeleportManager() {
        return TeleportManager.getInstance();
    }
}
