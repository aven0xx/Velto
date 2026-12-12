package com.aven0x.VeltoBukkit.platform;

import com.aven0x.Velto.platform.TextPart;
import com.aven0x.Velto.platform.VeltoMessenger;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * {@link VeltoMessenger} on Spigot's APIs: BungeeCord chat components for click/hover and the
 * action bar, legacy strings for plain chat and titles, Bukkit boss bars.
 */
public final class BukkitMessenger implements VeltoMessenger {

    // legacy: the whole text as a §-string (plain chat, titles, boss bars, console);
    // components: the same text with click/hover, built only when a part is interactive or for
    // the action bar.
    private record Rendered(String legacy, BaseComponent[] components, boolean interactive)
            implements RenderedText {
    }

    @Override
    public RenderedText render(List<TextPart> parts) {
        StringBuilder legacy = new StringBuilder();
        List<BaseComponent> all = new ArrayList<>();
        boolean interactive = false;
        for (TextPart part : parts) {
            legacy.append(part.text());
            BaseComponent[] comps = TextComponent.fromLegacyText(part.text());
            ClickEvent click = part.clickAction() != null
                    ? new ClickEvent(action(part.clickAction()), part.clickValue()) : null;
            HoverEvent hover = part.hover() != null
                    ? new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(TextComponent.fromLegacyText(part.hover())))
                    : null;
            for (BaseComponent c : comps) {
                if (click != null) c.setClickEvent(click);
                if (hover != null) c.setHoverEvent(hover);
            }
            all.addAll(Arrays.asList(comps));
            interactive |= part.interactive();
        }
        return new Rendered(legacy.toString(), all.toArray(new BaseComponent[0]), interactive);
    }

    private static ClickEvent.Action action(TextPart.ClickAction a) {
        return switch (a) {
            case RUN_COMMAND -> ClickEvent.Action.RUN_COMMAND;
            case SUGGEST_COMMAND -> ClickEvent.Action.SUGGEST_COMMAND;
            case OPEN_URL -> ClickEvent.Action.OPEN_URL;
            case COPY_TO_CLIPBOARD -> ClickEvent.Action.COPY_TO_CLIPBOARD;
        };
    }

    @Override
    public void chat(CommandSender to, RenderedText text) {
        Rendered r = (Rendered) text;
        if (r.interactive() && to instanceof Player p) {
            p.spigot().sendMessage(r.components());
        } else {
            to.sendMessage(r.legacy());
        }
    }

    @Override
    public void actionBar(Player to, RenderedText text) {
        to.spigot().sendMessage(ChatMessageType.ACTION_BAR, ((Rendered) text).components());
    }

    @Override
    public void title(Player to, RenderedText title, RenderedText subtitle,
                      int fadeInTicks, int stayTicks, int fadeOutTicks) {
        to.sendTitle(((Rendered) title).legacy(), ((Rendered) subtitle).legacy(),
                fadeInTicks, stayTicks, fadeOutTicks);
    }

    @Override
    public BossBarHandle createBossBar(RenderedText title, String color) {
        BarColor barColor;
        try {
            barColor = BarColor.valueOf(color.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            barColor = BarColor.BLUE;
        }
        BossBar bar = Bukkit.createBossBar(((Rendered) title).legacy(), barColor, BarStyle.SOLID);
        bar.setProgress(1.0);
        bar.setVisible(true);
        return new BossBarHandle() {
            @Override
            public void show(Player player) {
                bar.addPlayer(player);
            }

            @Override
            public void hideAll() {
                bar.removeAll();
                bar.setVisible(false);
            }
        };
    }
}
