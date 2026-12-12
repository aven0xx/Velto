package com.aven0x.Velto.platform;

import org.bukkit.entity.Player;

/**
 * Actions a command needs that only some platforms can do. Command classes all live in
 * common; when one needs such an action it calls this interface, implemented in paper
 * ({@code PaperCommandAbstraction}) and bukkit ({@code BukkitCommandAbstraction}) and
 * installed in onEnable like {@link Schedulers}.
 *
 * <p>Keep it small: only actions that really differ between platforms go here. Plain Bukkit
 * API calls that work everywhere stay direct calls in common.
 */
public interface CommandAbstraction {

    /**
     * Opens an anvil GUI for the player.
     *
     * @return false if this platform cannot (the command is then not registered there)
     */
    boolean openAnvil(Player player);
}
