package com.aven0x.VeltoBukkit.managers;

import com.aven0x.Velto.managers.ChatFormatter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Spigot's chat events, mapped to the shared {@link ChatFormatter}: AsyncPlayerChatEvent and
 * String join/quit messages.
 */
public final class ChatManager implements Listener {

    private final ChatFormatter formatter;

    public ChatManager(ChatFormatter formatter) {
        this.formatter = formatter;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncPlayerChatEvent event) {
        if (event.isCancelled()) return;

        List<CommandSender> viewers = new ArrayList<>(event.getRecipients());
        viewers.add(Bukkit.getConsoleSender());   // Spigot's recipients don't include the console
        event.setCancelled(true);
        formatter.handleChat(event.getPlayer(), event.getMessage(), viewers);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.setJoinMessage(formatter.joinMessage(event.getPlayer()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        event.setQuitMessage(formatter.quitMessage(event.getPlayer()));
    }
}
