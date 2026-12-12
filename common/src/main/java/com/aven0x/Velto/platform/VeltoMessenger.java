package com.aven0x.Velto.platform;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Platform-neutral message rendering, the messaging counterpart of {@link VeltoScheduler}.
 *
 * <p>common builds messages from lang.yml as {@link TextPart}s (legacy {@code §}-colored text
 * plus optional click/hover) and hands them to the installed implementation, which turns them
 * into the platform's native chat type:
 * <ul>
 *   <li>paper: Adventure {@code Component}s ({@code AdventureMessenger})</li>
 *   <li>bukkit: BungeeCord chat {@code BaseComponent}s ({@code BukkitMessenger})</li>
 * </ul>
 * Paper deprecates the BungeeCord chat API, {@code ChatColor}, {@code sendTitle(String...)} and
 * {@code Bukkit.createBossBar}; routing all LangUtil output through this interface keeps those
 * APIs out of common and off Paper.
 *
 * <p>Only Bukkit and Java types appear in this interface, so common never depends on paper.
 * Implementations must be safe to call from any thread (region, global or async).
 */
public interface VeltoMessenger {

    /**
     * Renders parts into the platform's native text. The result is immutable and may be cached
     * and sent to many players.
     */
    RenderedText render(List<TextPart> parts);

    /** Renders a single legacy {@code §}-colored string with no click or hover. */
    default RenderedText render(String legacyText) {
        return render(List.of(TextPart.plain(legacyText)));
    }

    /** Sends a chat message. The console receives the same text without click/hover. */
    void chat(CommandSender to, RenderedText text);

    /** Shows the text once in the action bar. */
    void actionBar(Player to, RenderedText text);

    /** Shows a title. Times are in ticks. */
    void title(Player to, RenderedText title, RenderedText subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks);

    /**
     * Creates a full, solid boss bar not yet shown to anyone.
     *
     * @param color one of PINK, BLUE, RED, GREEN, YELLOW, PURPLE, WHITE (case-insensitive);
     *              anything else falls back to BLUE
     */
    BossBarHandle createBossBar(RenderedText title, String color);

    /** Text produced by {@link #render}; opaque to common. */
    interface RenderedText {
    }

    /** A boss bar created by {@link #createBossBar}. */
    interface BossBarHandle {
        void show(Player player);

        /** Hides the bar from every player it was shown to. */
        void hideAll();
    }
}
