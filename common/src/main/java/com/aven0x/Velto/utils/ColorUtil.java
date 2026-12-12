package com.aven0x.Velto.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns {@code &}-coded text into legacy {@code §}-coded text without the deprecated
 * {@code org.bukkit.ChatColor} or BungeeCord {@code ChatColor}.
 */
public final class ColorUtil {

    // Matches &#RRGGBB hex color codes (Minecraft 1.16+).
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final String CODES = "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx";

    private ColorUtil() {
    }

    /**
     * Translates {@code &#RRGGBB} to {@code §x§R§R§G§G§B§B} first, then the classic
     * {@code &}-codes, same output as the previous Bukkit/BungeeCord ChatColor based code.
     */
    public static String colorize(String input) {
        if (input == null) return "";
        Matcher matcher = HEX_PATTERN.matcher(input);
        StringBuilder sb = new StringBuilder(input.length() + 16);
        while (matcher.find()) {
            StringBuilder hex = new StringBuilder("§x");
            for (char c : matcher.group(1).toCharArray()) hex.append('§').append(c);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(hex.toString()));
        }
        matcher.appendTail(sb);

        char[] chars = sb.toString().toCharArray();
        for (int i = 0; i < chars.length - 1; i++) {
            if (chars[i] == '&' && CODES.indexOf(chars[i + 1]) > -1) {
                chars[i] = '§';
                chars[i + 1] = Character.toLowerCase(chars[i + 1]);
            }
        }
        return new String(chars);
    }
}
