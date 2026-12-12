package com.aven0x.VeltoBukkit.platform;

import com.aven0x.Velto.VeltoPlugin;
import com.aven0x.Velto.commands.BaseCommand;
import com.aven0x.Velto.platform.CommandRegistrar;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;

import java.lang.reflect.Field;
import java.util.List;

/**
 * {@link CommandRegistrar} on the server's CommandMap, reached by reflection (Spigot has no
 * public API to register commands that are not declared in plugin.yml).
 */
public final class BukkitCommandRegistrar implements CommandRegistrar {

    private final CommandMap commandMap;

    public BukkitCommandRegistrar() {
        CommandMap map = null;
        try {
            Field field = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            field.setAccessible(true);
            map = (CommandMap) field.get(Bukkit.getServer());
        } catch (Exception e) {
            Bukkit.getLogger().severe("[Velto] FATAL: Could not access CommandMap via reflection. No commands will be registered!");
            e.printStackTrace();
        }
        this.commandMap = map;
    }

    @Override
    public void register(String label, BaseCommand command) {
        if (commandMap == null) return;

        Command cmd = new BukkitCommand(label) {
            @Override
            public boolean execute(CommandSender sender, String usedLabel, String[] args) {
                return command.execute(sender, usedLabel, args);
            }

            @Override
            public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
                return command.complete(sender, alias, args);
            }

            @Override
            public boolean testPermissionSilent(CommandSender target) {
                return command.canUse(target);
            }
        };

        commandMap.register(VeltoPlugin.get().getName(), cmd);
    }
}
