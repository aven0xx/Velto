# Architecture

## Module layout

Velto is a 3-module Gradle build (`settings.gradle`: `common`, `bukkit`, `paper`),
producing two independent, standalone plugin jars. There is no "core jar + platform
add-on" runtime relationship — `bukkit` and `paper` each bundle their own copy of
`common`'s compiled classes and default resources via Shadow (`shadowJar`,
`mergeServiceFiles()`). A server
installs exactly one of the two jars.

```
Velto/
├── common/   shared code — targets the (lowest common denominator) Bukkit/Spigot API
│   └── src/main/java/com/aven0x/Velto/
│       ├── VeltoCore.java  the enable/disable sequence shared by both platforms
│       ├── commands/       every /command (extends BaseCommand), Paper-only ones included
│       ├── managers/       stateful singletons (TeleportManager, UserdataManager, EconomyManager, ...)
│       ├── listeners/      Bukkit event listeners
│       ├── integrations/   optional soft-dependency hooks (Vault, PlaceholderAPI)
│       ├── platform/       the platform SPIs: scheduler (VeltoScheduler, VeltoTask, Schedulers — see FOLIA.md)
│       │                   messaging (VeltoMessenger, TextPart, Messengers) and commands
│       │                   (CommandRegistrar, CommandAbstraction, CommandAbstractions),
│       │                   and VeltoPlatform (what a platform module gives VeltoCore)
│       └── utils/          stateless/static helpers (LangUtil, ColorUtil, ConfigUtil, CommandUtil, ...)
├── bukkit/   Bukkit/Spigot entry point (com.aven0x.VeltoBukkit.VeltoBukkit, a VeltoPlatform)
│   └── src/main/java/com/aven0x/VeltoBukkit/
│       ├── managers/CommandManager.java       the commands Spigot registers
│       ├── managers/ChatManager.java          AsyncPlayerChatEvent + join/quit → ChatFormatter
│       ├── platform/BukkitSchedulerAdapter.java  VeltoScheduler on the classic BukkitScheduler
│       ├── platform/BukkitMessenger.java      VeltoMessenger on BungeeCord chat + Bukkit boss bars
│       ├── platform/BukkitCommandRegistrar.java  CommandRegistrar via reflection into the CommandMap
│       └── platform/BukkitCommandAbstraction.java  CommandAbstraction on Spigot
├── paper/    Paper entry point (com.aven0x.VeltoPaper.VeltoPaper, a VeltoPlatform)
│   └── src/main/java/com/aven0x/VeltoPaper/
│       ├── managers/CommandManager.java       the commands Paper registers (+ bonus /anvil)
│       ├── managers/ChatManager.java          AsyncChatEvent + join/quit → ChatFormatter
│       ├── platform/FoliaScheduler.java       VeltoScheduler on Folia's region schedulers
│       ├── platform/AdventureMessenger.java   VeltoMessenger on Adventure
│       ├── platform/PaperCommandRegistrar.java  CommandRegistrar on Paper's Brigadier lifecycle API
│       └── platform/PaperCommandAbstraction.java  CommandAbstraction on Paper (openAnvil)
├── build.gradle           root: repos, Java 21, shared dependencies, jar setup; blocks the root `build` task
├── gradle/libs.versions.toml  every dependency and plugin version
├── settings.gradle        declares the 3 modules
└── docs/                  you are here
```

The build is declared once. `gradle/libs.versions.toml` holds every dependency and plugin
version; the root `build.gradle` sets the repositories, the Java 21 toolchain, the
PlaceholderAPI/Vault `compileOnly` dependencies of every module, and the shadow /
`processResources` setup of the two server jars (`implementation project(':common')`,
descriptor expansion). Each module's own `build.gradle` only declares its server API:
spigot-api for `common` and `bukkit`, paper-api for `paper`.

**Building:** `./gradlew :bukkit:build` or `./gradlew :paper:build`. The root `build`
task is deliberately overridden to throw (end of the root `build.gradle`) so `./gradlew build`
can't silently build things in the wrong order or produce a jar nobody asked for.
Output jars land in `bukkit/build/libs/` / `paper/build/libs/`.

## Commands: code in `common`, one `CommandManager` per platform

Bukkit (pre-Paper) and Paper now have genuinely different, non-interoperable APIs for
registering commands dynamically at runtime:

- **Paper** (1.19+) ships a native Brigadier-based lifecycle API
  (`io.papermc.paper.command.brigadier`). `VeltoPaper` hooks
  `LifecycleEvents.COMMANDS` and registers each command as a `BasicCommand`. No
  reflection involved.
- **Bukkit/Spigot** has no equivalent public API for registering commands that aren't
  declared in `plugin.yml` ahead of time. `BukkitCommandRegistrar`
  reaches into the server's private `commandMap` field via reflection
  (`Field.setAccessible(true)`) and registers a raw `BukkitCommand` for each one. This
  is the standard (if inelegant) way plugins have done this on Bukkit for years.

Both mechanisms implement one interface from `common`, `CommandRegistrar`
(`PaperCommandRegistrar`, `BukkitCommandRegistrar`). Its `registerEnabled(name,
Ctor::new)` applies `commands.yml` (enabled flag, aliases) the same way on both.

Each platform keeps its own `CommandManager`, on purpose: both register the same
commands, and Paper's also registers the Paper-only bonus commands (today `/anvil`). The
command *code* (`BaseCommand` subclasses, bonus commands included) lives only in `common`
— see [COMMANDS.md](COMMANDS.md) for how a `BaseCommand` is registration-agnostic (it only
needs `execute`/`complete`/`canUse`, which both registrars call identically).

When a command needs an action only one platform can do, it calls `CommandAbstraction`
(`CommandAbstractions.get()`), an interface in `common` implemented by
`PaperCommandAbstraction` and `BukkitCommandAbstraction`. `common` never imports
`paper`: the platform module installs its implementation in `onEnable`, as for the
scheduler. Keep that interface small — plain Bukkit API calls that work everywhere stay
direct calls in `common`.

Chat follows the same rule. All chat logic lives in `common/.../managers/ChatFormatter`:
format and group resolution, PlaceholderAPI, the ignore check, AFK activity, `@mentions`
and join/quit messages. Each platform's `ChatManager` only maps its event to it: Paper's
listens for `AsyncChatEvent` and sets join/quit messages as Adventure `Component`s,
Bukkit's listens for `AsyncPlayerChatEvent` and sets them as strings. Chat lines are sent
through the `VeltoMessenger`.

`AnvilCommand` (in `common`) opens the anvil through
`CommandAbstraction.openAnvil`: Paper implements it with `Player#openAnvil`, Spigot
returns `false`, and only Paper's `CommandManager` registers `/anvil`.

## `VeltoPlugin`: the shared plugin handle

`common`'s classes need a `JavaPlugin` instance (for `getDataFolder()`,
`getLogger()`, the scheduler, etc.) but can't statically depend on `VeltoPaper` or
`VeltoBukkit`. `VeltoPlugin` (`common/.../VeltoPlugin.java`) is a static holder:
`VeltoCore.enable` calls `VeltoPlugin.set(plugin)` as its **very first line**, and every manager/util in `common` calls `VeltoPlugin.get()` instead of
holding its own plugin reference.

## Scheduling: the `VeltoScheduler` SPI

`common` must schedule work (timers, delayed tasks, async I/O) but compiles against the
Spigot API, which has none of Folia's region-scheduler types — and Folia has no main
thread, so `BukkitScheduler` throws there. The fix is a platform-neutral scheduling
interface, `VeltoScheduler` (`common/.../platform/`), that `common` code reaches through
the `Schedulers.get()` static holder. Each module installs its own implementation in
`onEnable` — `FoliaScheduler` on Paper, `BukkitSchedulerAdapter` on Bukkit — so `common`
stays free of any Paper/Folia type and there's one choke point for every scheduling
decision. The same jars then run correctly on Spigot, Paper, and Folia.

**All scheduling in `common` and `paper` goes through `Schedulers.get()` — never
`BukkitScheduler` or `BukkitRunnable`.** The full model (the four lanes, the region-safety
patterns, the Bukkit-compat guarantee, and how to test it) is in [FOLIA.md](FOLIA.md);
read it before adding anything that schedules, teleports, mutates another player, or
iterates the online-player list.

## Messaging: the `VeltoMessenger` SPI

Same pattern for chat output. Paper deprecates the BungeeCord chat API, `ChatColor`,
`sendTitle(String...)` and `Bukkit.createBossBar`, while Spigot has no Adventure. So
`LangUtil` (in `common`) only parses `lang.yml`, applies placeholders and schedules
repeats; it builds each message as `TextPart`s (legacy `§`-colored text from
`ColorUtil.colorize`, plus optional click/hover) and hands them to `Messengers.get()`:

- `AdventureMessenger` (paper): Adventure components, titles, action bars and boss bars.
- `BukkitMessenger` (bukkit): BungeeCord chat components and Bukkit boss bars.

Messages without placeholders are rendered once when `lang.yml` loads. Commands keep using
`LangUtil.send` / `sendGlobal` / `sendGlobalRaw`; nothing in `common` should import
`net.md_5.bungee` or `net.kyori`.

## Plugin lifecycle (`onEnable`)

The enable/disable sequence lives once, in `common/.../VeltoCore.java`.
`VeltoPaper.onEnable()` and `VeltoBukkit.onEnable()` are one line,
`VeltoCore.enable(this, this)`: the plugin class implements `VeltoPlatform`
(`common/.../platform/`), which gives the core its implementations (scheduler, messenger,
command abstraction, chat listener) and the steps that need a platform-only API
(startup log line, command registration). `onDisable()` is `VeltoCore.disable()`.

`VeltoCore.enable` runs, in order:

1. `VeltoPlugin.set(plugin)`, then `Schedulers.set(...)`, `Messengers.set(...)` and
   `CommandAbstractions.set(...)` from the `VeltoPlatform` — all must happen before
   anything else touches `VeltoPlugin.get()`, schedules work or loads `lang.yml`. Then the
   startup log (`platform.logStartup()`).
2. `saveDefaultConfig()` + `ConfigUtil.refreshCache()` — load `config.yml`, cache its values.
3. Load the other shipped config files: `LangUtil.load()`, `CommandUtil.load()`,
   `KitManager.load()`, `WarpManager.init(dataFolder)`, `EconomyManager.load()`,
   `VaultHook.refresh()`.
4. Construct core managers: `new TeleportManager()`, `new AutoMsgManager()` (+`.start()`),
   and register the platform chat listener (`platform.createChatListener(new
   ChatFormatter())`).
5. `platform.registerCommands()` — Brigadier lifecycle event on Paper; immediate
   `CommandManager.registerAllCommands(...)` call on Bukkit, since there's no later
   lifecycle event to hook.
6. Register the remaining listeners (`GodListener`, `BackListener`, `ChatListener`,
   `KitPreviewListener`).
7. `AfkManager` listener registration, `PlaceholderManager.init()`,
   `AfkManager.start()`.
8. `AfkPositionStorage.init(dataFolder)`, `UserdataManager.init(dataFolder)`
   + `UserdataManager.startAutosave(...)`, then `UserdataListener`.

The ordering matters in a few places: `ConfigUtil.refreshCache()` must run before
anything reads a cached config value (nearly everything does, transitively);
`WarpManager`/`EconomyManager`/`UserdataManager` must be initialized before any
command can touch them (commands are only *registered* here, not invoked, so this is
naturally safe); soft-dependency hooks (`VaultHook.refresh()`,
`PlaceholderManager.init()`) run after their own config is loaded so they read
up-to-date settings.

### `onDisable`

`VeltoCore.disable()`, much shorter: `AfkManager.stop()`, `AutoMsgManager.stop()`,
`TeleportManager.getInstance().cancelAll()` (cancel pending countdowns),
`UserdataManager.stopAutosave()`, then `Schedulers.cancelAllQuietly()` to stop in-flight
async writers **before** the exclusive `UserdataManager.saveAll()` (synchronous — this is
the one place a blocking save is correct, since the server is shutting down; cancelling
the async writers first means the final flush can't race one). The pre-`saveAll` ordering
matters on Folia, where async tasks aren't halted automatically before `onDisable`.

### `/veltoreload`

`ReloadCommand` (registered as `veltoreload`) re-runs the load step of most of the
above (`ConfigUtil.reload()`, `LangUtil.load()`, `CommandUtil.load()`,
`KitManager.load()`, `WarpManager.reload()`, `EconomyManager.load()` +
`VaultHook.refresh()`, `AutoMsgManager.restart()`), each wrapped in its own
try/catch so one failing section doesn't abort the rest. It does **not** re-register
commands — `commands.yml`'s per-command `enabled`/`aliases` only take effect on the
next full restart, since command registration happens once during `onEnable`.

## Cross-platform compatibility shim

`ServerUtil` (`common/.../utils/ServerUtil.java`) detects the platform at runtime by
probing for marker classes via `Class.forName` (a string, so it adds no compile-time
dependency): `isPaper()` looks for `io.papermc.paper.configuration.Configuration`, and
`isFolia()` looks for `io.papermc.paper.threadedregions.RegionizedServer`. These let
`common` behave differently per platform without naming a Paper/Folia type — `isFolia()`
is what makes `/killall` fall back to a caller-region entity sweep on Folia while staying
world-wide on Spigot/Paper.

Platform-specific *behaviour* that used to live behind `isPaper()` reflection — notably
teleportation — now goes through the [scheduler SPI](#scheduling-the-veltoscheduler-spi)
instead. `TeleportManager.teleportAsync` delegates to `Schedulers.get().teleport(...)`,
which each module implements natively (`Entity#teleportAsync` on Paper/Folia, the classic
chunk-load-then-`teleport` on Spigot); no reflection is involved anymore. See
[FOLIA.md](FOLIA.md) for the whole model.
