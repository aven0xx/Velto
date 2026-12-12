package com.aven0x.Velto.utils;

import com.aven0x.Velto.VeltoPlugin;
import com.aven0x.Velto.platform.Messengers;
import com.aven0x.Velto.platform.Schedulers;
import com.aven0x.Velto.platform.TextPart;
import com.aven0x.Velto.platform.VeltoMessenger;
import com.aven0x.Velto.platform.VeltoMessenger.BossBarHandle;
import com.aven0x.Velto.platform.VeltoMessenger.RenderedText;
import com.aven0x.Velto.platform.VeltoTask;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads lang.yml and sends its messages. Parsing, placeholders and scheduling live here;
 * turning text into the platform's chat type is done by the installed {@link VeltoMessenger}
 * (Adventure on paper, BungeeCord chat on bukkit).
 */
public class LangUtil {

    private static volatile FileConfiguration lang;
    // volatile + rebuilt-then-swapped in buildCache(), so a reader mid-reload never sees a
    // half-refilled message map (which would flash "missing message").
    private static volatile Map<String, ParsedMessage> cache = new HashMap<>();

    private static final Set<String> BAR_COLORS =
            Set.of("PINK", "BLUE", "RED", "GREEN", "YELLOW", "PURPLE", "WHITE");

    // One independently-styled, independently-clickable span of text.
    private static final class ParsedSegment {
        final String rawText;
        final TextPart.ClickAction clickAction;
        final String rawClickValue;
        final String rawHover;

        ParsedSegment(Map<?, ?> map) {
            Object textObj = map.get("text");
            rawText = textObj != null ? textObj.toString() : "";

            Object clickObj = map.get("click");
            if (clickObj instanceof Map<?, ?> clickMap) {
                Object actionObj = clickMap.get("action");
                clickAction = parseClickAction(actionObj != null ? actionObj.toString() : "");
                Object valueObj = clickMap.get("value");
                rawClickValue = valueObj != null ? valueObj.toString() : "";
            } else {
                clickAction = null;
                rawClickValue = null;
            }

            Object hoverObj = map.get("hover");
            rawHover = hoverObj instanceof String s ? s : null;
        }

        TextPart toPart(Map<String, String> placeholders) {
            return new TextPart(
                    ColorUtil.colorize(applyPlaceholders(rawText, placeholders)),
                    clickAction,
                    rawClickValue != null ? applyPlaceholders(rawClickValue, placeholders) : null,
                    rawHover != null ? ColorUtil.colorize(applyPlaceholders(rawHover, placeholders)) : null);
        }
    }

    private static final class ParsedMessage {
        final String type;
        final String rawMessage;
        final int duration;
        final String rawSubtitle;
        final String barColor;
        // Click / hover (legacy single-message format only)
        final TextPart.ClickAction clickAction;
        final String rawClickValue;
        final String rawHover;
        // Segmented format — null means use the legacy fields above
        final List<ParsedSegment> segments;
        // Rendered once at load: used whenever a send has no placeholders.
        final RenderedText prebuilt;
        final RenderedText prebuiltSubtitle;

        ParsedMessage(ConfigurationSection sec, VeltoMessenger messenger) {
            type = sec.getString("type", "chat").toLowerCase();
            rawMessage = sec.getString("message", sec.getName());
            duration = sec.getInt("duration", 40);
            rawSubtitle = sec.getString("subtitle", "");

            String colorName = sec.getString("color", "BLUE").toUpperCase();
            barColor = BAR_COLORS.contains(colorName) ? colorName : "BLUE";

            ConfigurationSection clickSec = sec.getConfigurationSection("click");
            if (clickSec != null) {
                clickAction = parseClickAction(clickSec.getString("action", ""));
                rawClickValue = clickSec.getString("value", "");
            } else {
                clickAction = null;
                rawClickValue = null;
            }
            rawHover = sec.getString("hover", null);

            List<?> segList = sec.getList("segments");
            List<ParsedSegment> segs = new ArrayList<>();
            if (segList != null) {
                for (Object item : segList) {
                    if (item instanceof Map<?, ?> segMap) segs.add(new ParsedSegment(segMap));
                }
            }
            segments = segs.isEmpty() ? null : segs;

            prebuilt = messenger.render(parts(null));
            prebuiltSubtitle = messenger.render(ColorUtil.colorize(rawSubtitle));
        }

        // Segments and click/hover only apply to chat; other types show the plain message text.
        List<TextPart> parts(Map<String, String> placeholders) {
            if ("chat".equals(type) && segments != null) {
                List<TextPart> out = new ArrayList<>(segments.size());
                for (ParsedSegment seg : segments) out.add(seg.toPart(placeholders));
                return out;
            }
            String text = ColorUtil.colorize(applyPlaceholders(rawMessage, placeholders));
            if ("chat".equals(type) && (clickAction != null || rawHover != null)) {
                return List.of(new TextPart(
                        text,
                        clickAction,
                        rawClickValue != null ? applyPlaceholders(rawClickValue, placeholders) : null,
                        rawHover != null ? ColorUtil.colorize(applyPlaceholders(rawHover, placeholders)) : null));
            }
            return List.of(TextPart.plain(text));
        }

        boolean interactive() {
            return "chat".equals(type) && (segments != null || clickAction != null || rawHover != null);
        }

        RenderedText text(VeltoMessenger messenger, Map<String, String> placeholders) {
            return isEmpty(placeholders) ? prebuilt : messenger.render(parts(placeholders));
        }

        RenderedText subtitle(VeltoMessenger messenger, Map<String, String> placeholders) {
            return isEmpty(placeholders) ? prebuiltSubtitle
                    : messenger.render(ColorUtil.colorize(applyPlaceholders(rawSubtitle, placeholders)));
        }
    }

    // ===== Load =====

    public static void load() {
        File file = new File(VeltoPlugin.get().getDataFolder(), "lang.yml");
        if (!file.exists()) {
            VeltoPlugin.get().saveResource("lang.yml", false);
        }
        lang = YamlConfiguration.loadConfiguration(file);
        buildCache(loadBundledDefaults());
    }

    // The lang.yml shipped in the jar. Keys added in a new version (e.g. target-left,
    // warp-deleted) are missing from an existing server's lang.yml; they fall back to these
    // defaults instead of showing "Missing message". The server's file is never rewritten.
    private static FileConfiguration loadBundledDefaults() {
        InputStream in = VeltoPlugin.get().getResource("lang.yml");
        if (in == null) return null;
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (IOException e) {
            return null;
        }
    }

    private static void buildCache(FileConfiguration defaults) {
        VeltoMessenger messenger = Messengers.get();
        Map<String, ParsedMessage> fresh = new HashMap<>();
        if (defaults != null) addSections(defaults, fresh, messenger);
        addSections(lang, fresh, messenger);   // the server's own messages win
        cache = fresh;   // publish the fully-built map in one volatile write
    }

    private static void addSections(FileConfiguration source, Map<String, ParsedMessage> into,
                                    VeltoMessenger messenger) {
        for (String key : source.getKeys(false)) {
            ConfigurationSection sec = source.getConfigurationSection(key);
            if (sec != null) into.put(key, new ParsedMessage(sec, messenger));
        }
    }

    // ===== Per-player send =====

    public static void send(Player player, String key) {
        send(player, key, null);
    }

    public static void send(Player player, String key, Map<String, String> placeholders) {
        if (lang == null) load();
        VeltoMessenger messenger = Messengers.get();

        ParsedMessage msg = cache.get(key);
        if (msg == null) {
            messenger.chat(player, messenger.render("§cMissing message: " + key));
            return;
        }

        switch (msg.type) {
            case "chat" -> messenger.chat(player, msg.text(messenger, placeholders));

            case "actionbar" -> sendActionBar(player, msg.text(messenger, placeholders), msg.duration);

            case "title" -> messenger.title(player, msg.text(messenger, placeholders),
                    msg.subtitle(messenger, placeholders), 10, Math.max(1, msg.duration), 10);

            case "bossbar" -> sendBossBar(player,
                    messenger.createBossBar(msg.text(messenger, placeholders), msg.barColor), msg.duration);

            default -> messenger.chat(player, messenger.render("§cInvalid notification type: " + msg.type));
        }
    }

    // ===== Global send =====

    public static void sendGlobal(String key) {
        sendGlobal(key, null);
    }

    public static void sendGlobal(String key, Map<String, String> placeholders) {
        if (lang == null) load();
        VeltoMessenger messenger = Messengers.get();

        ParsedMessage msg = cache.get(key);
        if (msg == null) {
            Bukkit.getLogger().warning("Missing global notification: " + key);
            return;
        }

        RenderedText text = msg.text(messenger, placeholders);
        switch (msg.type) {
            case "chat" -> {
                if (msg.interactive()) {
                    for (Player p : PlayerUtil.onlineSnapshot()) messenger.chat(p, text);
                } else {
                    broadcast(messenger, text);
                }
            }

            case "actionbar" -> sendGlobalActionBar(text, msg.duration);

            case "title" -> {
                RenderedText subtitle = msg.subtitle(messenger, placeholders);
                for (Player p : PlayerUtil.onlineSnapshot()) {
                    messenger.title(p, text, subtitle, 10, Math.max(1, msg.duration), 10);
                }
            }

            case "bossbar" -> sendGlobalBossBar(messenger.createBossBar(text, msg.barColor), msg.duration);

            default -> Bukkit.getLogger().warning("Invalid global notification type: " + msg.type);
        }
    }

    // ===== Raw global send =====

    public static void sendGlobalRaw(String rawMessage) {
        sendGlobalRaw(rawMessage, "chat", 40);
    }

    public static void sendGlobalRaw(String rawMessage, String type, int durationTicks) {
        VeltoMessenger messenger = Messengers.get();
        RenderedText text = messenger.render(ColorUtil.colorize(rawMessage));

        switch (type.toLowerCase()) {
            case "chat" -> broadcast(messenger, text);

            case "actionbar" -> sendGlobalActionBar(text, durationTicks);

            case "title" -> {
                RenderedText empty = messenger.render("");
                for (Player p : PlayerUtil.onlineSnapshot()) {
                    messenger.title(p, text, empty, 10, Math.max(1, durationTicks), 10);
                }
            }

            case "bossbar" -> sendGlobalBossBar(messenger.createBossBar(text, "BLUE"), durationTicks);

            default -> Bukkit.getLogger().warning("Invalid global raw notification type: " + type);
        }
    }

    // Sends a message to all online players and the console. Snapshots the player view so we
    // never iterate the live collection off the owning thread — Bukkit.broadcastMessage iterates
    // it internally, which is unsafe from a region thread on Folia.
    private static void broadcast(VeltoMessenger messenger, RenderedText text) {
        for (Player p : PlayerUtil.onlineSnapshot()) messenger.chat(p, text);
        messenger.chat(Bukkit.getConsoleSender(), text);
    }

    // ===== Helpers =====

    private static TextPart.ClickAction parseClickAction(String raw) {
        if (raw == null) return null;
        return switch (raw.toLowerCase()) {
            case "run_command"       -> TextPart.ClickAction.RUN_COMMAND;
            case "suggest_command"   -> TextPart.ClickAction.SUGGEST_COMMAND;
            case "open_url"          -> TextPart.ClickAction.OPEN_URL;
            case "copy_to_clipboard" -> TextPart.ClickAction.COPY_TO_CLIPBOARD;
            default                  -> null;
        };
    }

    private static boolean isEmpty(Map<String, String> placeholders) {
        return placeholders == null || placeholders.isEmpty();
    }

    private static String applyPlaceholders(String raw, Map<String, String> placeholders) {
        if (isEmpty(placeholders)) return raw;
        for (Map.Entry<String, String> e : placeholders.entrySet()) {
            raw = raw.replace(e.getKey(), e.getValue());
        }
        return raw;
    }

    private static void sendActionBar(Player player, RenderedText text, int durationTicks) {
        VeltoMessenger messenger = Messengers.get();
        int repetitions = Math.max(1, durationTicks / 20);
        int[] count = { 0 };
        VeltoTask[] handle = new VeltoTask[1];
        handle[0] = Schedulers.get().entityTimer(player, () -> {
            if (count[0]++ >= repetitions || !player.isOnline()) {
                if (handle[0] != null) handle[0].cancel();
                return;
            }
            messenger.actionBar(player, text);
        }, null, 1L, 20L);
    }

    private static void sendGlobalActionBar(RenderedText text, int durationTicks) {
        VeltoMessenger messenger = Messengers.get();
        int repetitions = Math.max(1, durationTicks / 20);
        int[] count = { 0 };
        VeltoTask[] handle = new VeltoTask[1];
        handle[0] = Schedulers.get().globalTimer(() -> {
            if (count[0]++ >= repetitions) {
                if (handle[0] != null) handle[0].cancel();
                return;
            }
            for (Player p : PlayerUtil.onlineSnapshot()) messenger.actionBar(p, text);
        }, 1L, 20L);
    }

    private static void sendBossBar(Player player, BossBarHandle bar, int durationTicks) {
        bar.show(player);
        // retired: tear the bar down if the player disconnects before the timer fires.
        Schedulers.get().entityDelayed(player, bar::hideAll, bar::hideAll, Math.max(1L, durationTicks));
    }

    private static void sendGlobalBossBar(BossBarHandle bar, int durationTicks) {
        for (Player p : PlayerUtil.onlineSnapshot()) bar.show(p);
        Schedulers.get().globalDelayed(bar::hideAll, Math.max(1L, durationTicks));
    }
}
