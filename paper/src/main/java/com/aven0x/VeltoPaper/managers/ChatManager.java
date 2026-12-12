package com.aven0x.VeltoPaper.managers;

import com.aven0x.Velto.managers.ChatFormatter;
import com.aven0x.VeltoPaper.platform.AdventureMessenger;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Paper's chat events, mapped to the shared {@link ChatFormatter}: AsyncChatEvent and
 * Component join/quit messages.
 */
public final class ChatManager implements Listener {

    private final ChatFormatter formatter;

    public ChatManager(ChatFormatter formatter) {
        this.formatter = formatter;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncChatEvent event) {
        if (event.isCancelled()) return;

        String rawMessage = LegacyComponentSerializer.legacySection().serialize(event.message());
        List<CommandSender> viewers = new ArrayList<>();
        for (Audience viewer : event.viewers()) {
            if (viewer instanceof CommandSender sender) viewers.add(sender);
        }
        event.setCancelled(true);
        formatter.handleChat(event.getPlayer(), rawMessage, viewers);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        String message = formatter.joinMessage(event.getPlayer());
        event.joinMessage(message != null ? AdventureMessenger.fromLegacy(message) : null);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        String message = formatter.quitMessage(event.getPlayer());
        event.quitMessage(message != null ? AdventureMessenger.fromLegacy(message) : null);
    }
}
