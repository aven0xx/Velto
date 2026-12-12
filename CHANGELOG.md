# Changelog

## 0.8-Recode (unreleased)

Recode of the plugin into three modules (`common`, `bukkit`, `paper`) with Folia support.
`folia-supported: true` is set in `paper-plugin.yml`; Folia support is still being tested
(see [docs/FOLIA.md](docs/FOLIA.md#testing-on-folia)).

### Behaviour changes

- `/killall` on Folia only clears entities near the player (the region the command runs
  on) and ignores the `[world]` argument. On Spigot and Paper it still clears the whole
  world.
- Kit reward commands are fire-and-forget: a reward command that fails no longer marks
  the kit delivery as failed.
- `/sun`, `/rain` and `/thunder` no longer need the `minecraft:weather` permission and
  use Velto's own message.
- On Folia, if the target player leaves before a cross-player command reaches them
  (`/heal`, `/feed`, `/fly`, `/speed`, `/gamemode`, `/kill`, `/sudo`, `/kit`, `/tp`,
  `/tpaaccept`), the sender now gets the new `target-left` message instead of nothing.

### New

- `/delwarp` command (permission `velto.delwarp`).
- `target-left` message in `lang.yml`.
- Messages missing from a server's `lang.yml` fall back to the default `lang.yml` shipped
  in the jar instead of showing "Missing message: ...". Servers upgrading from 0.7.x get
  the new `/delwarp` and `target-left` messages without editing their file; their own
  messages still take priority and the file is never rewritten.

### Fixes

- Normal chat now counts as AFK activity.
- Economy: balance changes are atomic per account. Concurrent `/pay`, Vault deposits and
  withdrawals from different regions could lose money or overdraw an account.
- Warps and spawn/AFK-zone settings: `warps.yml` and `config.yml` are now written under a
  lock. Concurrent `/setwarp` / `/delwarp` could throw or lose warps.
- Chat on Spigot no longer shows `%` as `%%`.
- A `&` in chat that is not a color code ("Tom & Jerry") stays a `&` instead of turning
  into a stray `§`. Color and hex codes still work as before.

### Technical

- Messages from `lang.yml` are rendered with Adventure on Paper/Folia and with the
  BungeeCord chat API on Spigot (the `VeltoMessenger` SPI). Paper deprecates the
  BungeeCord chat API; the output is unchanged.
- The jars no longer embed Guava and commons-lang3 (about 4 MB → about 230 KB).
- The build uses an explicit Java 21 toolchain; a GitHub Actions workflow builds both jars
  on every push.
- Shared architecture: the code of every command, the chat logic and the enable/disable
  sequence (`VeltoCore`) live in `common`; `paper` and `bukkit` only implement the
  platform interfaces. The default YAML files and the permission list exist once.
- On the Bukkit jar running on Paper, the startup line now says to use the Velto-paper jar
  for Paper-only features (like `/anvil`).
