package com.aven0x.VeltoPaper.platform;

import com.aven0x.Velto.platform.CommandAbstraction;
import org.bukkit.entity.Player;

/** {@link CommandAbstraction} on Paper. */
public final class PaperCommandAbstraction implements CommandAbstraction {

    @Override
    @SuppressWarnings("deprecation") // openAnvil: deprecated since Paper 1.21.4, not for removal
    public boolean openAnvil(Player player) {
        player.openAnvil(null, true);
        return true;
    }
}
