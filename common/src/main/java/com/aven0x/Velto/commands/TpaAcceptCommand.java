package com.aven0x.Velto.commands;

import com.aven0x.Velto.managers.TpaManager;
import com.aven0x.Velto.managers.TeleportManager;
import com.aven0x.Velto.managers.TpaManager.TpaRequest;
import com.aven0x.Velto.utils.LangUtil;
import com.aven0x.Velto.utils.PlayerUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

public class TpaAcceptCommand extends BaseCommand {

    public TpaAcceptCommand() {
        super("tpaaccept");
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return checkPermission(sender, "velto.tpa");
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (!isPlayer(sender)) return true;
        if (!hasPermission(sender, "velto.tpa")) return true;

        Player target = (Player) sender;
        TpaRequest request;

        if (args.length >= 1) {
            // Accept from a specific requester.
            Player requester = Bukkit.getPlayerExact(args[0]);
            if (requester == null) {
                LangUtil.send(target, "invalid-player");
                return true;
            }
            request = TpaManager.getIncomingFrom(requester.getUniqueId(), target.getUniqueId());
        } else {
            // Accept the most recent incoming request.
            List<TpaRequest> incoming = TpaManager.getIncoming(target.getUniqueId());
            request = incoming.isEmpty() ? null : incoming.get(0);
        }

        if (request == null) {
            LangUtil.send(target, "tpa-no-request");
            return true;
        }

        Player requester = Bukkit.getPlayer(request.requester());

        if (requester == null || !requester.isOnline()) {
            TpaManager.cancelRequest(request.requester());
            LangUtil.send(target, "tpa-requester-offline");
            return true;
        }

        TpaManager.cancelRequest(request.requester());

        LangUtil.send(target, "tpa-accepted-target", Map.of("%requester%", requester.getName()));
        LangUtil.send(requester, "tpa-accepted-requester", Map.of("%target%", target.getName()));
        final String targetName = target.getName();
        // target is the accepter (this sender) and owns itself, so read its location here; then
        // run the countdown teleport on the requester's own region.
        Location dest = target.getLocation().clone();
        PlayerUtil.onOwningRegion(requester, () ->
                TeleportManager.getInstance().teleport(requester, dest,
                        () -> LangUtil.send(requester, "tpa-teleported", Map.of("%target%", targetName))), sender);
        return true;
    }

    @Override
    public List<String> complete(CommandSender sender, String label, String[] args) {
        if (args.length <= 1 && sender instanceof Player target) {
            String typed = args.length == 0 ? "" : args[0].toLowerCase();
            return TpaManager.getIncoming(target.getUniqueId()).stream()
                    .map(r -> Bukkit.getPlayer(r.requester()))
                    .filter(p -> p != null && p.getName().toLowerCase().startsWith(typed))
                    .map(Player::getName)
                    .toList();
        }
        return List.of();
    }
}
