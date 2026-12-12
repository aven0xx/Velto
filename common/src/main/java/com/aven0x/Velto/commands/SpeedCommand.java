package com.aven0x.Velto.commands;

import com.aven0x.Velto.utils.LangUtil;
import com.aven0x.Velto.utils.PlayerUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class SpeedCommand extends BaseCommand {
    public SpeedCommand() {
        super("speed");
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return checkPermission(sender, "velto.speed") || checkPermission(sender, "velto.speed.others");
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (args.length < 1) {
            if (sender instanceof Player player) {
                LangUtil.send(player, "invalid-usage");
            }
            return true;
        }

        int speedLevel;
        try {
            speedLevel = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            if (sender instanceof Player player) {
                LangUtil.send(player, "invalid-speed");
            }
            return true;
        }

        if (speedLevel < 0 || speedLevel > 10) {
            if (sender instanceof Player player) {
                LangUtil.send(player, "invalid-speed");
            }
            return true;
        }

        Player target = args.length > 1
                ? Bukkit.getPlayer(args[1])
                : (sender instanceof Player ? (Player) sender : null);

        if (target == null || !target.isOnline()) {
            if (sender instanceof Player player) {
                LangUtil.send(player, "invalid-player");
            }
            return true;
        }

        boolean self = sender instanceof Player p && target.getUniqueId().equals(p.getUniqueId());
        String perm = self ? "velto.speed" : "velto.speed.others";

        if (!hasPermission(sender, perm)) {
            return true;
        }

        float finalWalkSpeed;
        float finalFlySpeed;

        if (speedLevel <= 1) {
            finalWalkSpeed = 0.2f;
            finalFlySpeed = 0.1f;
        } else {
            finalWalkSpeed = 0.2f * speedLevel;
            finalFlySpeed = 0.1f * speedLevel;
        }

        final float walkSpeed = Math.min(finalWalkSpeed, 1.0f);
        final float flySpeed = Math.min(finalFlySpeed, 1.0f);
        PlayerUtil.onOwningRegion(target, () -> {
            target.setWalkSpeed(walkSpeed);
            target.setFlySpeed(flySpeed);
        }, sender);

        if (sender instanceof Player player) {
            String messageKey = (speedLevel <= 1) ? "speed-reset" : "speed-updated";
            LangUtil.send(player, messageKey);
        }

        return true;
    }

    @Override
    public List<String> complete(CommandSender sender, String label, String[] args) {
        if (args.length == 2 && sender.hasPermission("velto.speed.others")) {
            List<String> names = new ArrayList<>();
            for (Player p : PlayerUtil.onlineSnapshot()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    names.add(p.getName());
                }
            }
            return names;
        }
        return List.of();
    }
}
