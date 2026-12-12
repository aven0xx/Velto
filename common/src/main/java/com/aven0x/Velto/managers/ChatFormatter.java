package com.aven0x.Velto.managers;

import com.aven0x.Velto.platform.Messengers;
import com.aven0x.Velto.platform.Schedulers;
import com.aven0x.Velto.platform.VeltoMessenger;
import com.aven0x.Velto.platform.VeltoMessenger.RenderedText;
import com.aven0x.Velto.utils.AtMentionHandler;
import com.aven0x.Velto.utils.ColorUtil;
import com.aven0x.Velto.utils.ConfigUtil;
import com.aven0x.Velto.utils.PlayerUtil;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;

/**
 * Chat logic shared by both platforms: chat format and group resolution, PlaceholderAPI,
 * ignore check, AFK activity, @mentions and join/quit messages.
 *
 * <p>The platform {@code ChatManager} (paper: {@code AsyncChatEvent}, bukkit:
 * {@code AsyncPlayerChatEvent}) only turns its event into a call here and applies the
 * result in its native message type.
 */
public final class ChatFormatter {

    private final boolean papiAvailable;

    public ChatFormatter() {
        this.papiAvailable = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }

    /**
     * Handles a chat message the platform has already cancelled. Called from the async chat
     * event; formatting and sending happen on the global region.
     *
     * @param viewers who would have seen the message (players and console)
     */
    public void handleChat(Player player, String rawMessage, Collection<? extends CommandSender> viewers) {
        AfkManager.updateActivity(player);   // chat counts as activity; AfkManager can't see this event itself

        if (isAtMentionMessage(rawMessage)) {
            Schedulers.get().global(() -> AtMentionHandler.handle(player, rawMessage));
            return;
        }

        List<CommandSender> recipients = List.copyOf(viewers);
        // Chat events fire off-tick; defer the formatting + send to the global region.
        Schedulers.get().global(() -> {
            if (!player.isOnline()) return;

            VeltoMessenger messenger = Messengers.get();
            RenderedText formatted = messenger.render(format(player, rawMessage));
            for (CommandSender recipient : recipients) {
                if (recipient instanceof Player viewer) {
                    // Hide this player's chat from anyone who's ignoring them.
                    if (!viewer.isOnline() || IgnoreManager.isBlocked(player, viewer)) continue;
                }
                messenger.chat(recipient, formatted);
            }
        });
    }

    /** @return the legacy §-colored join message, or null to show none (vanished player) */
    public String joinMessage(Player player) {
        return PlayerUtil.isVanished(player) ? null : resolve(player, ConfigUtil.getJoinMessage());
    }

    /** @return the legacy §-colored quit message, or null to show none (vanished player) */
    public String quitMessage(Player player) {
        return PlayerUtil.isVanished(player) ? null : resolve(player, ConfigUtil.getQuitMessage());
    }

    private String format(Player player, String messageText) {
        String format = resolveChatFormat(player).replace("%player_name%", player.getName());
        format = applyPapi(player, format);
        // Inserted after PlaceholderAPI so a player can't inject placeholders.
        format = format.replace("%message%", messageText);
        return ColorUtil.colorize(format);
    }

    private String resolve(Player player, String message) {
        return ColorUtil.colorize(applyPapi(player, message.replace("%player_name%", player.getName())));
    }

    private String applyPapi(Player player, String text) {
        if (!papiAvailable) return text;
        String resolved = PlaceholderAPI.setPlaceholders(player, text);
        return resolved != null ? resolved : text;
    }

    private static boolean isAtMentionMessage(String message) {
        if (!message.startsWith("@")) return false;
        int space = message.indexOf(' ');
        return space > 1 && !message.substring(space + 1).trim().isEmpty();
    }

    private static String resolveChatFormat(Player player) {
        String fallback = ConfigUtil.getChatFormat();

        List<String> priority = ConfigUtil.getChatPriority();
        if (priority == null || priority.isEmpty()) {
            return fallback;
        }

        for (String group : priority) {
            ConfigurationSection sec = ConfigUtil.getChatGroupSection(group);
            if (sec == null) continue;

            String groupFormat = sec.getString("format", "");
            if (groupFormat == null || groupFormat.isBlank()) continue;

            String perm = sec.getString("permission", "");
            if (perm != null && !perm.isBlank() && player.hasPermission(perm)) {
                return groupFormat;
            }
        }

        return fallback;
    }
}
