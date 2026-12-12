package com.aven0x.Velto.platform;

/**
 * One independently clickable span of a message.
 *
 * @param text       legacy {@code §}-colored text (see {@code ColorUtil.colorize})
 * @param clickAction what a click does, or {@code null} for none
 * @param clickValue the command, URL or text used by {@code clickAction}
 * @param hover      legacy {@code §}-colored hover text, or {@code null} for none
 */
public record TextPart(String text, ClickAction clickAction, String clickValue, String hover) {

    public enum ClickAction { RUN_COMMAND, SUGGEST_COMMAND, OPEN_URL, COPY_TO_CLIPBOARD }

    public TextPart {
        if (text == null) text = "";
        if (clickAction == null || clickValue == null) {
            clickAction = null;
            clickValue = null;
        }
    }

    public static TextPart plain(String text) {
        return new TextPart(text, null, null, null);
    }

    public boolean interactive() {
        return clickAction != null || hover != null;
    }
}
