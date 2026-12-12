package com.aven0x.Velto.commands;

import com.aven0x.Velto.utils.LangUtil;
import com.aven0x.Velto.utils.PlayerUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public class KillCommand extends BaseCommand {

    public KillCommand() {
        super("kill");
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return checkPermission(sender, "velto.kill");
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (!hasPermission(sender, "velto.kill")) {
            return true;
        }

        Player target = args.length > 0
                ? Bukkit.getPlayer(args[0])
                : sender instanceof Player ? (Player) sender : null;

        if (target == null || !target.isOnline()) {
            if (sender instanceof Player player) {
                LangUtil.send(player, "invalid-player");
            } else {
                sender.sendMessage("§cInvalid player.");
            }
            return true;
        }

        PlayerUtil.onOwningRegion(target, () -> target.setHealth(0), sender);

        if (sender instanceof Player playerSender) {
            LangUtil.send(playerSender, "player-killed");
        } else {
            sender.sendMessage("§aKilled: " + target.getName());
        }

        return true;
    }

    @Override
    public List<String> complete(CommandSender sender, String label, String[] args) {
        if (args.length <= 1 && sender.hasPermission("velto.kill")) {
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
