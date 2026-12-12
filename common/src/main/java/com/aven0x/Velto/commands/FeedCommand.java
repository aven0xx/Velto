package com.aven0x.Velto.commands;

import com.aven0x.Velto.utils.LangUtil;
import com.aven0x.Velto.utils.PlayerUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

public class FeedCommand extends BaseCommand {

    public FeedCommand() {
        super("feed");
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return checkPermission(sender, "velto.feed") || checkPermission(sender, "velto.feed.others");
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        Player target = args.length > 0 ? Bukkit.getPlayer(args[0]) : (sender instanceof Player ? (Player) sender : null);
        boolean self = args.length == 0;
        String perm = self ? "velto.feed" : "velto.feed.others";

        if (!hasPermission(sender, perm)) return true;

        if (target == null || !target.isOnline()) {
            if (sender instanceof Player playerSender) {
                LangUtil.send(playerSender, "invalid-player");
            } else {
                sender.sendMessage("§cInvalid player.");
            }
            return true;
        }

        PlayerUtil.onOwningRegion(target, () -> {
            target.setFoodLevel(20);
            target.setSaturation(20f);
            LangUtil.send(target, "fed-self");
        }, sender);

        if (!self) {
            if (sender instanceof Player playerSender) {
                LangUtil.send(playerSender, "fed-other", Map.of("%target%", target.getName()));
            } else {
                sender.sendMessage("§aFed: " + target.getName());
            }
        }

        return true;
    }

    @Override
    public List<String> complete(CommandSender sender, String label, String[] args) {
        if (args.length <= 1 && sender.hasPermission("velto.feed.others")) {
            String typed = (args.length == 0 ? "" : args[0]).toLowerCase();
            return PlayerUtil.onlineSnapshot().stream()
                    .filter(player -> !PlayerUtil.isVanished(player))
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(typed))
                    .toList();
        }
        return List.of();
    }
}
