package com.aven0x.VeltoBukkit.platform;

import com.aven0x.Velto.platform.CommandAbstraction;
import org.bukkit.entity.Player;

/** {@link CommandAbstraction} on Spigot. */
public final class BukkitCommandAbstraction implements CommandAbstraction {

    /** Spigot has no openAnvil; /anvil is not registered on this platform. */
    @Override
    public boolean openAnvil(Player player) {
        return false;
    }
}
