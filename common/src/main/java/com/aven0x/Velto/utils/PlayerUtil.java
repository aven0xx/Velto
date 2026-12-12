package com.aven0x.Velto.utils;

import com.aven0x.Velto.platform.Schedulers;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class PlayerUtil {

    /**
     * A stable snapshot of the currently online players, safe to iterate from any region.
     * {@code Bukkit.getOnlinePlayers()} returns a live view whose iteration is undefined off the
     * thread mutating it — which on Folia is every region thread but the one owning the list.
     */
    public static List<Player> onlineSnapshot() {
        return new ArrayList<>(Bukkit.getOnlinePlayers());
    }

    /**
     * Checks if the player is vanished.
     * Works with EssentialsX, SuperVanish, and other plugins that set "vanished" metadata.
     */
    public static boolean isVanished(Player player) {
        return player.hasMetadata("vanished");
    }

    /**
     * Optional helper: Checks if the player is visible (not vanished).
     */
    public static boolean isVisible(Player player) {
        return !isVanished(player);
    }

    /**
     * Runs {@code action} on the region that owns {@code target} — inline when the caller
     * already owns it (always the case on Spigot's single main thread), otherwise hopped onto
     * the target's own region. Use this before reading or mutating a player the current thread
     * may not own, so the same call is safe on Paper, Spigot and Folia alike.
     */
    public static void onOwningRegion(Player target, Runnable action) {
        onOwningRegion(target, action, null);
    }

    /**
     * As {@link #onOwningRegion(Player, Runnable)}, but if the target leaves before the hop to
     * its region could run (Folia only — the action always runs inline on Spigot), the action is
     * skipped and {@code sender} is told instead of the command failing silently.
     * {@code sender} may be {@code null} for no feedback.
     */
    public static void onOwningRegion(Player target, Runnable action, CommandSender sender) {
        if (Schedulers.get().owns(target)) {
            action.run();
            return;
        }
        Runnable retired = sender == null ? null : () -> notifyTargetLeft(sender, target.getName());
        Schedulers.get().entity(target, action, retired);
    }

    // Runs from the retired callback, which must stay cheap: a single message, nothing else.
    private static void notifyTargetLeft(CommandSender sender, String targetName) {
        if (sender instanceof Player player) {
            LangUtil.send(player, "target-left", java.util.Map.of("%target%", targetName));
        } else {
            sender.sendMessage(targetName + " left before the action could be applied.");
        }
    }
}
