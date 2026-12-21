# Guidelines.md

This file provides guidance for Claude Code/ChatGPT Codex when working in this repository.

## RULES

- A session link must never be attached to a commit or a Pull Request made by Claude or ChatGPT Codex
- Aven0xx is always the author of every commit while Claude/ChatGPT Codex is Co-Author
- Always ask before making changes to the codebase to get the permission to do it


## Project Overview

**Velto** is a lightweight Minecraft core plugin (alpha) targeting Paper/Spigot/Bukkit servers. It is intentionally minimal — no claims, towns, or minigame systems (an optional, fully toggleable economy module is the one exception — see "What Velto Intentionally Excludes" below). The goal is a plug-and-play core that plays well with other plugins with every command that can be disabled.

- Current version: `0.8-Recode`
- Supported MC versions: 1.21.8–26.4 (26.2 is LTS, supported until Spring 2027). 1.21.7 and earlier are unsupported/untested.
  - `api-version` in `plugin.yml`/`paper-plugin.yml` is intentionally kept at `1.21.4` — below the supported floor — so the plugin isn't refused by future server versions. This does **not** mean 1.21.4–1.21.7 are officially supported; it's a compatibility floor, not a support commitment.
- Java package root: `com.aven0x`

## Module Structure

```
common/   # All shared code and default resources: every command (Paper-only ones included),
          # listeners, managers, utils, VeltoCore, and the platform interfaces — targets Bukkit/Spigot API
bukkit/   # Spigot entry point + implementations of the common interfaces (scheduler, messages,
          # command registration, chat event)
paper/    # Paper/Folia entry point + the same implementations on Paper's APIs
```

Key classes:
- `common/.../VeltoCore.java` — the enable/disable sequence shared by both platforms
- `common/.../VeltoPlugin.java` — shared plugin handle (`VeltoPlugin.get()`)
- `common/.../platform/` — the interfaces paper/bukkit implement (`VeltoScheduler`, `VeltoMessenger`, `CommandRegistrar`, `CommandAbstraction`, `VeltoPlatform`)
- `paper/.../VeltoPaper.java`, `bukkit/.../VeltoBukkit.java` — entry points, implement `VeltoPlatform`
- `paper/.../managers/CommandManager.java`, `bukkit/.../managers/CommandManager.java` — the commands each platform registers
- `common/.../commands/BaseCommand.java` — base class all commands extend

## Build

```bash
# Build the Bukkit jar
./gradlew :bukkit:build

# Build the Paper jar
./gradlew :paper:build
```

Output jars land in `bukkit/build/libs/` and `paper/build/libs/`.

Do NOT run `./gradlew build` at the root — it is intentionally blocked.

## Adding a New Command

1. Create `SomeCommand.java` in `common/src/main/java/com/aven0x/Velto/commands/` extending `BaseCommand`.
2. Register it in both `CommandManager`s (`r.registerEnabled("name", SomeCommand::new)`), or only in Paper's for a Paper-only bonus command.
3. Add its entry to `commands.yml`, its messages to `lang.yml` (both in `common/src/main/resources/`) and its permission node to `common/permissions.txt`.
4. If it needs a Paper-only API, keep the class in `common` and reach the API through `CommandAbstraction` (implemented in paper and bukkit). Full guide: [`docs/EXTENDING.md`](docs/EXTENDING.md).

## Configuration Files

Shipped as default resources (one copy, in `common/src/main/resources/`, shaded into both jars) and extracted into the plugin's data folder on first run. Permission nodes are listed once in `common/permissions.txt` and expanded into `plugin.yml` / `paper-plugin.yml` at build time.

| File | Purpose |
|------|---------|
| `config.yml` | Spawn location, AFK/teleport/TPA/back/chat settings |
| `lang.yml` | All player-facing messages (supports chat/actionbar/title/bossbar) |
| `commands.yml` | Enable/disable commands, override permission nodes/aliases |
| `kits.yml` | Kit definitions (items, cooldowns, commands) |
| `economy.yml` | Economy module toggle, currency settings, Vault toggle |

Full reference: [`docs/CONFIGURATION.md`](docs/CONFIGURATION.md). Runtime-generated
data (userdata, warps, AFK positions) is covered separately in
[`docs/DATA_STORAGE.md`](docs/DATA_STORAGE.md).

## Code Style

- Standard Java conventions; no Lombok.
- Keep commands self-contained — avoid adding cross-cutting state.
- Schedule through the `VeltoScheduler` SPI (`Schedulers.get()`), never `BukkitScheduler`/`BukkitRunnable` — the plugin targets Folia. Teleport via `TeleportManager` only. See [`docs/FOLIA.md`](docs/FOLIA.md).
- Tab completion should be added to every command that accepts a player argument.
- New code goes into `common` by default. A class lives in `paper`/`bukkit` only if it needs a platform-only API, behind an interface declared in `common` (`VeltoScheduler`, `VeltoMessenger`, `CommandAbstraction`, `CommandRegistrar`, `VeltoPlatform`). `common` never imports `paper`. See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).
- Every command class lives in `common`; each platform's `CommandManager` lists what it registers (Paper adds its bonus commands). Send player messages through `LangUtil`, not the BungeeCord or Adventure APIs directly.

## What Velto Intentionally Excludes

Do not add: claims, towns, or minigame systems. These are left to dedicated plugins by design.

Velto does ship a lightweight, single-currency economy module (`/economy`, `/balance`, `/pay`, `/baltop`,
with an optional Vault hook) — but it is fully toggleable via `economy.yml` (`enabled: false`) for server
owners who prefer a dedicated economy plugin.
