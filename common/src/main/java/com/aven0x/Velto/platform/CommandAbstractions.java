package com.aven0x.Velto.platform;

/** Process-wide access point for the active {@link CommandAbstraction}, installed in onEnable. */
public final class CommandAbstractions {

    private static volatile CommandAbstraction instance;

    private CommandAbstractions() {
    }

    public static void set(CommandAbstraction abstraction) {
        instance = abstraction;
    }

    /**
     * @return the installed implementation
     * @throws IllegalStateException if called before {@link #set(CommandAbstraction)}
     */
    public static CommandAbstraction get() {
        CommandAbstraction a = instance;
        if (a == null) {
            throw new IllegalStateException(
                    "CommandAbstraction not initialised — call CommandAbstractions.set(...) in onEnable() first");
        }
        return a;
    }
}
