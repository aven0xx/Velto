package com.aven0x.Velto.commands;

import com.aven0x.Velto.utils.LangUtil;
import com.aven0x.Velto.utils.PlayerUtil;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

public class HealCommand extends BaseCommand {

    public HealCommand() {
        super("heal");
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return checkPermission(sender, "velto.heal") || checkPermission(sender, "velto.heal.others");
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        Player target = args.length > 0 ? Bukkit.getPlayer(args[0]) : (sender instanceof Player ? (Player) sender : null);
        boolean self = args.length == 0;

        String perm = self ? "velto.heal" : "velto.heal.others";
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
            AttributeInstance attr = target.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) {
                target.setHealth(attr.getValue());
            }
            target.setFoodLevel(20);
            target.setSaturation(20f);
            LangUtil.send(target, "healed-self");
        }, sender);

        if (!self) {
            if (sender instanceof Player playerSender) {
                LangUtil.send(playerSender, "healed-other", Map.of("%target%", target.getName()));
            } else {
                sender.sendMessage("§aHealed: " + target.getName());
            }
        }

        return true;
    }

    @Override
    public List<String> complete(CommandSender sender, String label, String[] args) {
        if (args.length <= 1 && sender.hasPermission("velto.heal.others")) {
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
