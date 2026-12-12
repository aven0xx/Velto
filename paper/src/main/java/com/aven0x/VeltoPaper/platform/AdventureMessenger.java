package com.aven0x.VeltoPaper.platform;

import com.aven0x.Velto.platform.TextPart;
import com.aven0x.Velto.platform.VeltoMessenger;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@link VeltoMessenger} on Adventure, Paper's native chat API. Replaces the BungeeCord chat
 * API, {@code ChatColor}, {@code sendTitle(String...)} and {@code Bukkit.createBossBar}, which
 * Paper deprecates.
 *
 * <p>Uses only Adventure calls that exist with the same signature in Adventure 4.x (compile
 * time, paper-api 1.21.8) and 5.x (Paper 26.x runtime).
 */
public final class AdventureMessenger implements VeltoMessenger {

    // Reads the §x§r§r§g§g§b§b hex format produced by ColorUtil.colorize as well as the
    // classic §-codes.
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private record Rendered(Component component) implements RenderedText {
    }

    /** Converts legacy §-colored text (hex included, see ColorUtil.colorize) to a Component. */
    public static Component fromLegacy(String legacyText) {
        return LEGACY.deserialize(legacyText);
    }

    @Override
    public RenderedText render(List<TextPart> parts) {
        if (parts.size() == 1) return new Rendered(toComponent(parts.get(0)));
        TextComponent.Builder builder = Component.text();
        for (TextPart part : parts) builder.append(toComponent(part));
        return new Rendered(builder.build());
    }

    private static Component toComponent(TextPart part) {
        Component c = LEGACY.deserialize(part.text());
        if (part.clickAction() != null) {
            String v = part.clickValue();
            c = c.clickEvent(switch (part.clickAction()) {
                case RUN_COMMAND -> ClickEvent.runCommand(v);
                case SUGGEST_COMMAND -> ClickEvent.suggestCommand(v);
                case OPEN_URL -> ClickEvent.openUrl(v);
                case COPY_TO_CLIPBOARD -> ClickEvent.copyToClipboard(v);
            });
        }
        if (part.hover() != null) {
            c = c.hoverEvent(HoverEvent.showText(LEGACY.deserialize(part.hover())));
        }
        return c;
    }

    private static Component component(RenderedText text) {
        return ((Rendered) text).component();
    }

    @Override
    public void chat(CommandSender to, RenderedText text) {
        to.sendMessage(component(text));
    }

    @Override
    public void actionBar(Player to, RenderedText text) {
        to.sendActionBar(component(text));
    }

    @Override
    public void title(Player to, RenderedText title, RenderedText subtitle,
                      int fadeInTicks, int stayTicks, int fadeOutTicks) {
        to.showTitle(Title.title(component(title), component(subtitle), Title.Times.times(
                ticks(fadeInTicks), ticks(stayTicks), ticks(fadeOutTicks))));
    }

    private static Duration ticks(int ticks) {
        return Duration.ofMillis(ticks * 50L);
    }

    @Override
    public BossBarHandle createBossBar(RenderedText title, String color) {
        BossBar.Color c = color != null ? BossBar.Color.NAMES.value(color.toLowerCase()) : null;
        BossBar bar = BossBar.bossBar(component(title), 1.0f,
                c != null ? c : BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        Set<Player> viewers = ConcurrentHashMap.newKeySet();
        return new BossBarHandle() {
            @Override
            public void show(Player player) {
                viewers.add(player);
                player.showBossBar(bar);
            }

            @Override
            public void hideAll() {
                for (Player p : viewers) p.hideBossBar(bar);
                viewers.clear();
            }
        };
    }
}
