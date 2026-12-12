package com.aven0x.Velto.managers;

import com.aven0x.Velto.VeltoPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class WarpManager {

    private WarpManager() {}

    private static File file;
    // volatile: reload() swaps this whole object; readers on other regions must see the new one.
    private static volatile YamlConfiguration data;
    private static volatile boolean initialized = false;

    // YamlConfiguration is not thread-safe. On Folia, /setwarp, /delwarp, /warp and tab-completion
    // can run on different region threads at once, so every access to `data` (reads included, a
    // read can trip over a concurrent write) and every save goes through this lock. Warp writes are
    // rare admin actions, so the synchronous save under the lock stays cheap.
    private static final Object LOCK = new Object();

    private static Logger logger() {
        return VeltoPlugin.get().getLogger();
    }

    public static void init(File dataFolder) {
        File warpsFile = new File(dataFolder, "warps.yml");
        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(warpsFile);
        synchronized (LOCK) {
            file = warpsFile;
            data = loaded;
            initialized = true;
        }
    }

    // Re-reads warps.yml from disk, picking up any external edits.
    public static void reload() {
        synchronized (LOCK) {
            if (file == null) return;
            data = YamlConfiguration.loadConfiguration(file);
        }
    }

    public static void setWarp(String name, Location location) {
        if (!initialized) return;
        if (location.getWorld() == null) {
            logger().warning("[Velto] Cannot set warp '" + name + "': world is null (unloaded?).");
            return;
        }
        String base = "warps." + name + ".";
        synchronized (LOCK) {
            data.set(base + "world", location.getWorld().getName());
            data.set(base + "x", location.getX());
            data.set(base + "y", location.getY());
            data.set(base + "z", location.getZ());
            data.set(base + "yaw", (double) location.getYaw());
            data.set(base + "pitch", (double) location.getPitch());
            save();
        }
    }

    // Removes a warp. Returns false if it didn't exist (or storage isn't ready).
    public static boolean deleteWarp(String name) {
        if (!initialized) return false;
        synchronized (LOCK) {
            if (data.getConfigurationSection("warps." + name) == null) return false;
            data.set("warps." + name, null);
            save();
            return true;
        }
    }

    public static Location getWarp(String name) {
        if (!initialized) return null;
        String worldName;
        double x, y, z;
        float yaw, pitch;
        synchronized (LOCK) {
            ConfigurationSection sec = data.getConfigurationSection("warps." + name);
            if (sec == null) return null;
            worldName = sec.getString("world");
            x = sec.getDouble("x");
            y = sec.getDouble("y");
            z = sec.getDouble("z");
            yaw = (float) sec.getDouble("yaw");
            pitch = (float) sec.getDouble("pitch");
        }

        if (worldName == null || worldName.isBlank()) {
            logger().warning("[Velto] Warp '" + name + "' has no world set.");
            return null;
        }

        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            logger().warning("[Velto] Warp '" + name + "' references unloaded world '" + worldName + "'.");
            return null;
        }

        return new Location(world, x, y, z, yaw, pitch);
    }

    public static boolean hasWarp(String name) {
        if (!initialized) return false;
        synchronized (LOCK) {
            return data.getConfigurationSection("warps." + name) != null;
        }
    }

    public static List<String> getWarpNames() {
        if (!initialized) return Collections.emptyList();
        synchronized (LOCK) {
            ConfigurationSection sec = data.getConfigurationSection("warps");
            if (sec == null) return Collections.emptyList();
            return List.copyOf(sec.getKeys(false));
        }
    }

    // Callers hold LOCK.
    private static void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            logger().log(Level.SEVERE, "[Velto] Failed to save warps.yml", e);
        }
    }
}
