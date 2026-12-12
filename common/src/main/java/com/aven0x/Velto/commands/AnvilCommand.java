package com.aven0x.Velto.commands;

import com.aven0x.Velto.platform.CommandAbstractions;
import com.aven0x.Velto.utils.LangUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /anvil. Only registered on Paper: opening an anvil goes through {@link CommandAbstractions}. */
public class AnvilCommand extends BaseCommand {
    public AnvilCommand() {
        super("anvil");
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return checkPermission(sender, "velto.anvil");
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (!hasPermission(sender, "velto.anvil")) {
            return true;
        }

        if (!(sender instanceof Player player)) {
            return true;
        }

        if (CommandAbstractions.get().openAnvil(player)) {
            LangUtil.send(player, "opened-anvil");
        }
        return true;
    }
}
