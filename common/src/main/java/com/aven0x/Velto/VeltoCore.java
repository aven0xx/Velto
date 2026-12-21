package com.aven0x.Velto;

import com.aven0x.Velto.integrations.VaultHook;
import com.aven0x.Velto.listeners.BackListener;
import com.aven0x.Velto.listeners.ChatListener;
import com.aven0x.Velto.listeners.GodListener;
import com.aven0x.Velto.listeners.KitPreviewListener;
import com.aven0x.Velto.listeners.UserdataListener;
import com.aven0x.Velto.managers.AfkManager;
import com.aven0x.Velto.managers.AutoMsgManager;
import com.aven0x.Velto.managers.ChatFormatter;
import com.aven0x.Velto.managers.EconomyManager;
import com.aven0x.Velto.managers.KitManager;
import com.aven0x.Velto.integrations.PlaceholderManager;
import com.aven0x.Velto.managers.TeleportManager;
import com.aven0x.Velto.managers.UserdataManager;
import com.aven0x.Velto.managers.WarpManager;
import com.aven0x.Velto.platform.CommandAbstractions;
import com.aven0x.Velto.platform.Messengers;
import com.aven0x.Velto.platform.Schedulers;
import com.aven0x.Velto.platform.VeltoPlatform;
import com.aven0x.Velto.utils.AfkPositionStorage;
import com.aven0x.Velto.utils.CommandUtil;
import com.aven0x.Velto.utils.ConfigUtil;
import com.aven0x.Velto.utils.LangUtil;
import org.bukkit.Bukkit;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

/**
 * The enable/disable sequence, shared by both platforms. {@code VeltoPaper} and
 * {@code VeltoBukkit} only call {@link #enable} / {@link #disable} and implement
 * {@link VeltoPlatform}.
 */
public final class VeltoCore {

    private static AutoMsgManager autoMsgManager;

    private VeltoCore() {
    }

    public static void enable(JavaPlugin plugin, VeltoPlatform platform) {
        // Plugin handle and platform implementations first: everything below uses them.
        VeltoPlugin.set(plugin);
        Schedulers.set(platform.createScheduler());
        Messengers.set(platform.createMessenger());
        CommandAbstractions.set(platform.createCommandAbstraction());

        Bukkit.getLogger().info("[Velto] has been enabled");
        platform.logStartup();

        File dataFolder = plugin.getDataFolder();
        PluginManager pluginManager = plugin.getServer().getPluginManager();

        // config.yml, then the other shipped files
        plugin.saveDefaultConfig();
        ConfigUtil.refreshCache();
        LangUtil.load();
        CommandUtil.load();
        KitManager.load();
        WarpManager.init(dataFolder);
        EconomyManager.load();
        VaultHook.refresh();

        // Core managers
        new TeleportManager();
        autoMsgManager = new AutoMsgManager();
        autoMsgManager.start();
        pluginManager.registerEvents(platform.createChatListener(new ChatFormatter()), plugin);

        platform.registerCommands();

        // Listeners
        pluginManager.registerEvents(new GodListener(), plugin);
        pluginManager.registerEvents(new BackListener(), plugin);
        pluginManager.registerEvents(new ChatListener(), plugin);
        pluginManager.registerEvents(new KitPreviewListener(), plugin);

        pluginManager.registerEvents(new AfkManager(), plugin);
        PlaceholderManager.init();
        AfkManager.start();
        AfkPositionStorage.init(dataFolder);
        UserdataManager.init(dataFolder);
        UserdataManager.startAutosave(ConfigUtil.getUserdataAutosaveIntervalTicks());
        pluginManager.registerEvents(new UserdataListener(), plugin);
    }

    public static void disable() {
        AfkManager.stop();
        if (autoMsgManager != null) {
            autoMsgManager.stop();
            autoMsgManager = null;
        }
        TeleportManager tm = TeleportManager.getInstance();
        if (tm != null) tm.cancelAll();
        UserdataManager.stopAutosave();
        // Stop in-flight async writers before the exclusive final flush.
        Schedulers.cancelAllQuietly();
        UserdataManager.saveAll();
    }
}
