package com.aven0x.Velto.platform;

/**
 * Process-wide access point for the active {@link VeltoMessenger}, installed in
 * {@code onEnable} right after {@link Schedulers#set}, before {@code LangUtil.load()}:
 * <pre>{@code
 * Messengers.set(new AdventureMessenger()); // paper module
 * Messengers.set(new BukkitMessenger());    // bukkit module
 * }</pre>
 */
public final class Messengers {

    private static volatile VeltoMessenger instance;

    private Messengers() {
    }

    /** Installs the platform messenger. Call once, in {@code onEnable}. */
    public static void set(VeltoMessenger messenger) {
        instance = messenger;
    }

    /**
     * @return the installed messenger
     * @throws IllegalStateException if called before {@link #set(VeltoMessenger)}
     */
    public static VeltoMessenger get() {
        VeltoMessenger m = instance;
        if (m == null) {
            throw new IllegalStateException(
                    "VeltoMessenger not initialised — call Messengers.set(...) in onEnable() first");
        }
        return m;
    }
}
