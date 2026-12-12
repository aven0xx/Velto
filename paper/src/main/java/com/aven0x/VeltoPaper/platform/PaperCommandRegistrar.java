package com.aven0x.VeltoPaper.platform;

import com.aven0x.Velto.commands.BaseCommand;
import com.aven0x.Velto.platform.CommandRegistrar;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * {@link CommandRegistrar} on Paper's BasicCommand API. Built from the registrar of the
 * {@code LifecycleEvents.COMMANDS} event (no reflection).
 */
@SuppressWarnings("UnstableApiUsage")
public final class PaperCommandRegistrar implements CommandRegistrar {

    private final Commands registrar;

    public PaperCommandRegistrar(Commands registrar) {
        this.registrar = registrar;
    }

    @Override
    public void register(String label, BaseCommand command) {
        registrar.register(label, new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack source, @NotNull String[] args) {
                command.execute(source.getSender(), label, args);
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack source, @NotNull String[] args) {
                List<String> completions = command.complete(source.getSender(), label, args);
                return completions != null ? completions : List.of();
            }

            @Override
            public boolean canUse(@NotNull CommandSender sender) {
                return command.canUse(sender);
            }
        });
    }
}
