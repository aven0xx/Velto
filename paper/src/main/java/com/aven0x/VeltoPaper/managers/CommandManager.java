package com.aven0x.VeltoPaper.managers;

import com.aven0x.Velto.commands.*;
import com.aven0x.Velto.platform.CommandRegistrar;

import static com.aven0x.Velto.commands.GamemodeCommands.*;

/**
 * The commands this platform registers. Command classes all live in common; each platform
 * keeps its own list. Paper registers the shared commands plus the Paper-only bonus commands (/anvil).
 * Registration itself goes through the Brigadier lifecycle event, see VeltoPaper.
 */
public final class CommandManager {

    private CommandManager() {
    }

    public static void registerAllCommands(CommandRegistrar r) {
        r.registerEnabled("spawn", SpawnCommand::new);
        r.registerEnabled("setspawn", SetSpawnCommand::new);
        r.registerEnabled("time", TimeCommand::new);
        r.registerEnabled("day", DayCommand::new);
        r.registerEnabled("night", NightCommand::new);
        r.registerEnabled("craft", CraftCommand::new);
        r.registerEnabled("enderchest", EnderChestCommand::new);
        r.registerEnabled("list", ListCommand::new);
        r.registerEnabled("notiftest", NotifTestCommand::new);
        r.registerEnabled("rename", RenameCommand::new);
        r.registerEnabled("feed", FeedCommand::new);
        r.registerEnabled("heal", HealCommand::new);
        r.registerEnabled("alert", AlertCommand::new);
        r.registerEnabled("weather", WeatherCommand::new);
        r.registerEnabled("sun", WeatherCommand.SunCommand::new);
        r.registerEnabled("rain", WeatherCommand.RainCommand::new);
        r.registerEnabled("thunder", WeatherCommand.ThunderCommand::new);
        r.registerEnabled("kill", KillCommand::new);
        r.registerEnabled("speed", SpeedCommand::new);
        r.registerEnabled("god", GodCommand::new);
        r.registerEnabled("killall", KillAllCommand::new);
        r.registerEnabled("gamemode", GamemodeCommand::new);
        r.registerEnabled("gmc", GmcCommand::new);
        r.registerEnabled("gms", GmsCommand::new);
        r.registerEnabled("gma", GmaCommand::new);
        r.registerEnabled("gmsp", GmspCommand::new);
        r.registerEnabled("itemlore", ItemLoreCommand::new);
        r.registerEnabled("veltoreload", ReloadCommand::new);
        r.registerEnabled("afk", AfkCommand::new);
        r.registerEnabled("back", BackCommand::new);
        r.registerEnabled("anvil", AnvilCommand::new);
        r.registerEnabled("fly", FlyCommand::new);
        r.registerEnabled("msg", MsgCommand::new);
        r.registerEnabled("reply", ReplyCommand::new);
        r.registerEnabled("ignore", IgnoreCommand::new);
        r.registerEnabled("unignore", UnignoreCommand::new);
        r.registerEnabled("tp", TpCommand::new);
        r.registerEnabled("tpall", TpAllCommand::new);
        r.registerEnabled("tpa", TpaCommand::new);
        r.registerEnabled("tpaaccept", TpaAcceptCommand::new);
        r.registerEnabled("tpadeny", TpaDenyCommand::new);
        r.registerEnabled("sudo", SudoCommand::new);
        r.registerEnabled("home", HomeCommand::new);
        r.registerEnabled("sethome", SetHomeCommand::new);
        r.registerEnabled("delhome", DelHomeCommand::new);
        r.registerEnabled("homes", HomesCommand::new);
        r.registerEnabled("kit", KitCommand::new);
        r.registerEnabled("kitreset", KitResetCommand::new);
        r.registerEnabled("warp", WarpCommand::new);
        r.registerEnabled("setwarp", SetWarpCommand::new);
        r.registerEnabled("delwarp", DelWarpCommand::new);
        r.registerEnabled("economy", EconomyCommand::new);
        r.registerEnabled("balance", BalanceCommand::new);
        r.registerEnabled("baltop", BalTopCommand::new);
        r.registerEnabled("pay", PayCommand::new);
    }
}
