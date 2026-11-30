---
description: "Complete quick-reference guide to all MinionX player and admin commands (/minion, /minionx), permission nodes, LuckPerms presets, PlaceholderAPI tokens, and internal config placeholders."
icon: terminal
layout:
  width: wide
---

# Commands, Permissions & Placeholders

A single fast-lookup reference for server owners, staff, and configuration authors covering every MinionX command, permission node, and placeholder token.

---

## 1. All Commands (`/minion` & `/minionx`)

**Command Aliases:**
- `/minion` also accepts `/minions` and `/mx` *(requires `minionx.use`)*.
- `/minionx` also accepts `/minionsx`, `/mxop`, `/minion op`, `/minion operator`, and `/minion hub` *(requires `minionx.admin`)*.

### Player Commands
| Command | Permission | Tab-Completed? | Explanation |
|---|---|---|---|
| `/minion list` | `minionx.use` | Yes | Lists every placed minion you own along with its tier, world, coordinates, and current status *(also prints a summary of active vs. max limit)*. |
| `/minion claim` | `minionx.use` | Yes | Safely delivers leftover items and XP saved when a pickup overflowed your inventory or interrupted safely. Uses an anti-spam lock and refuses entries flagged for staff audit to prevent dupes. |
| `/minion limit check` | `minionx.use` | Admin tab-complete only | Shows your current placed count, effective placement cap, remaining slots, and admin-granted bonus slots. |

### Admin & Studio Commands (`minionx.admin`)
| Command | Arguments & Purpose | Explanation |
|---|---|---|
| `/minionx` | `—` *(player-only)* | Opens the 54-slot Operator Hub with quick access to all Catalogs, all 6 Studios, Operator Kits, Reload, Quarantine toggle, and Server Purge. |
| `/minion create` | `[minion\|skin\|storage\|fuel\|upgrade\|hopper]` | Opens one of the 6 interactive In-Game Creator Studios *(defaults to Minion Creator when no sub-argument is given; feature sub-arguments require their `config.yml` toggle enabled)*. |
| `/minion tier` | `[list\|edit <tier>\|<minion_id>]` | Opens Global Tier Studio (`tiers.yml`) or Per-Minion Tier Studio (`minions.yml`), or runs `/minion tier list` in chat/console. |
| `/minion give` | `<player> <minion_type\|custom_id\|fuel_id\|upgrade_id> [tier]` | Gives any built-in or custom minion (`[tier]` defaults to `1` and clamps to max tier), fuel, or upgrade/shipping hopper. Overflow items drop safely at the target player's feet. |
| `/minion give` *(Skins & Storage)* | `<player> skin <skin_id>` or `<player> storage <storage_id> [amount]` | Gives cosmetic skins from `skins.yml` or stackable Minion Storage chests from `storages.yml` *(requires `features.skins` / `features.storage-chests` enabled)*. Direct `<skin_id>` or `<storage_id>` without prefix also works. |
| `/minion limit` | `<check\|add\|remove\|set> <player> [amount]` | Checks or updates persistent bonus placement slots stored for a player (`add` increases bonus slots, `remove` subtracts down to `0`, `set` overrides the bonus amount). |
| `/minion recover` | `[list]` | Lists pending or quarantined escrow tickets (`<opId>`, status, minion ID, and owner UUID) asynchronously without blocking gameplay. Running `/minion recover` with no sub-arg behaves like `list`. |
| `/minion recover resolve` | `<opId> <deliver\|complete> [reason]` *(plus log-verified overrides `deliver-force-all` / `deliver-force-all-with-xp`)* | Resolves a ticket safely: `deliver` delivers verified items & XP; `deliver-force-all` and `deliver-force-all-with-xp` handle crash-ambiguous entries after log audit *(omitted from tab-completion intentionally to prevent accidental use)*; `complete` closes a ticket without giving items. |
| `/minion quarantine` | `[on\|off\|status\|toggle]` | Enables, disables, toggles, or checks Global Quarantine Mode (`config.yml` `settings.quarantine-mode`), freezing placement, pickups, chest breaking, and GUI withdrawals for non-bypass players. |
| `/minion backup` | `—` | Creates a timestamped backup folder inside `plugins/MinionX/backups/` for **SQLite** or **YAML** servers *(for MySQL servers, displays a reminder to run `mysqldump` externally)*. |
| `/minion migrate` | `<yaml\|sqlite\|mysql> confirm` | Transfers placed minions, inventories, anti-dupe removal locks, unloaded chest cleanup queue, and player bonus limits from your active backend into the target backend. Requires `confirm`. |
| `/minion killall` | `—` *(alias: `/minion purge`)* | Removes all active placed minions, linked chests, holograms, armor stands, and queued tick tasks across all worlds and clears saved minion data. |
| `/minion reload` | `—` | Reloads `config.yml`, modular YAML registries, soft-dependency hooks, PlaceholderAPI expansion, quarantine settings, and refreshes loaded minion visuals. |

---

## 2. All Permissions & Ready-Made LuckPerms Setup

### Permission Nodes
| Permission | Default | Who Should Have It & What It Grants |
|---|---|---|
| `minionx.use` | `true` | Base player permission. Allows placing minions, opening dashboards, collecting resources, running `/minion list`, `/minion claim`, and `/minion limit check`. |
| `minionx.place` | `true` | Fallback placement permission checked if `minionx.use` is explicitly negated or missing. |
| `minionx.storage` | `true` | Allows placing and opening linked external Minion Storage chests. |
| `minionx.limit.<number>` | `—` | Grants a rank-based base minion cap (e.g., `minionx.limit.15`). Highest matching node wins, plus any `/minion limit add` bonus slots. |
| `minionx.bypass.limit` | `op` | Removes the maximum placed minion limit completely (`Unlimited`). |
| `minionx.bypass.protection` | `op` | Bypasses SkyBlock, WorldGuard, GriefPrevention, Towny, and Lands build/access checks for minion placement, GUIs, and storage chests. |
| `minionx.offline.unlimited` | `op` | Ignores `settings.max-offline-hours` (`168`h default) so offline production catch-up calculates the full downtime duration. |
| `minionx.admin.bypass` | `op` | Allows staff to interact with, inspect, and pick up minions even while Emergency Quarantine is active. |
| `minionx.quarantine.bypass` | `op` | Equivalent quarantine bypass node allowing interaction and recovery verification during Emergency Quarantine. |
| `minionx.admin` | `op` | Full operator access: `/minionx`, Creator Studios, `/minion give`, `/minion limit` edits, `/minion recover`, `/minion quarantine`, `/minion backup`, `/minion migrate`, `/minion killall`, `/minion reload`, and protection/quarantine bypasses. |

### Copy-Paste LuckPerms Role Matrix
```bash
# Default Players (base placement cap from config.yml + claims & storage enabled)
lp group default permission set minionx.use true
lp group default permission set minionx.storage true

# VIP / Donator Rank (15 minion cap + uncapped offline catch-up)
lp group vip permission set minionx.limit.15 true
lp group vip permission set minionx.offline.unlimited true

# Moderator / Support Staff (assist trapped players & inspect protected areas without Studio editing)
lp group moderator permission set minionx.bypass.protection true
lp group moderator permission set minionx.quarantine.bypass true

# Server Administrators (full plugin, Studio, database migration & escrow recovery access)
lp group admin permission set minionx.admin true
lp group admin permission set minionx.bypass.limit true
```

---

## 3. All Placeholders Explained

### A. External PlaceholderAPI Tokens (`%minionx_...%`)
Use these tokens in **TAB**, **DeluxeMenus**, **FeatherBoard**, scoreboards, holograms, or chat once **PlaceholderAPI** is installed.

| Placeholder | Sample Output | Explanation |
|---|---|---|
| `%minionx_placed%` | `4` | Total number of placed minions currently owned by the player. |
| `%minionx_limit%` | `15` or `Unlimited` | Player's effective placement limit (highest `minionx.limit.<n>` rank cap or default `config.yml` cap + bonus slots, or `Unlimited` with `minionx.bypass.limit`). |
| `%minionx_available%` | `11` or `Unlimited` | Remaining minion slots the player can still place (`limit - placed`). |
| `%minionx_bonus%` | `2` | Extra bonus slots granted via `/minion limit add\|set`. |
| `%minionx_quarantine_status%` | `&aNORMAL` or `&cQUARANTINED` | Global Emergency Quarantine status formatted with color codes *(works with or without a player context)*. |
| `%minionx_is_quarantined%` | `false` or `true` | Boolean Emergency Quarantine status *(alias: `%minionx_quarantined%`)* *(works with or without a player context)*. |

{% hint style="info" %}
Note for offline players: if a scoreboard requests `%minionx_limit%` or `%minionx_available%` while the player is offline, MinionX calculates using `settings.max-minions-per-player + bonus slots` because live permission groups are only checked cleanly while online.
{% endhint %}

### B. Collection Reward Commands (`collection-commands` in `config.yml`) & Inline Math
When a player collects harvested items from a minion, console commands configured under `collection-commands:` automatically expand these placeholders *(plus any PlaceholderAPI tags)*:

| Group | Tokens | Explanation & Example Value |
|---|---|---|
| **Player & Limits** | `%player%`, `%player_uuid%`, `%minionx_placed%` (`%minions_placed%`), `%minionx_limit%` (`%minions_limit%`), `%minionx_available%` (`%minions_available%`), `%minionx_bonus%` (`%minions_bonus%`), `%minions_quarantine_status%`, `%minion_is_quarantined%` | Expands player identity (`Steve`), placement counts, and quarantine state. *(Note: both `%minionx_*%` and legacy `%minions_*%` limit tokens work here.)* |
| **Collected Item** | `%amount%`, `%item%` *(alias: `%item_material%`)* | Exact item stack count (`64`) and Bukkit material name (`DIAMOND`). |
| **Minion Details** | `%minion_type%`, `%minion_type_id%`, `%minion_tier%` (`%tier%`), `%minion_tier_roman%` (`%tier_roman%`), `%total_harvested%`, `%stored%`, `%max_capacity%` | Minion display name, config ID (`diamond`), numeric/Roman tier (`11` / `XI`), lifetime harvests, stored items, and slot/stack capacity. |
| **World Coordinates** | `%world%`, `%x%`, `%y%`, `%z%` | Exact block coordinates and world name of the collected minion. |
| **Linked Storage** | `%minion_has_storage%`, `%minion_storage_name%`, `%minion_storage_used%`, `%minion_storage_capacity%`, `%minion_storage_full%` | Whether a Minion Storage chest is attached (`true`/`false`), chest name (`None` if unlinked), occupied slots, max slots, and fullness state. |
| **Inline Math** | `{expression}` | Evaluates arithmetic using `amount`, `+`, `-`, `*`, `/` — e.g. `"eco give %player% {amount * 2.5}"` becomes `"eco give Steve 160"`. |

### C. Visuals, GUIs & Chat Message Placeholders (`config.yml` / `messages.yml`)
| Config Area | Supported Placeholders | Purpose |
|---|---|---|
| **Nametag Format** (`nametags.format`) | `%tier%`, `%tier_roman%`, `%minion_name%`, `%status%`, `%total%` | Controls the floating hologram above each minion *(MinionX automatically avoids duplicate `"Minion Minion"` text if your display name already ends in `"Minion"`)*. |
| **Speech Bubbles** (`dialogues.format`) | `%message%` | Inserts the active dialogue line from `messages.yml`. |
| **Minion GUI Central Skull** (`gui.head-lore`) | `%tier%`, `%tier_roman%`, `%minion_tier%`, `%minion_tier_roman%`, `%delay%`, `%harvested%`, `%stored%`, `%capacity%`, `%status%` | Live action speed (`seconds`), lifetime stats, capacity, and state inside Slot `4` of the Minion Dashboard. |
| **Equipped Shipping & Upgrade Footers** (`config.yml`) | Upgrade: `%name%`, `%id%`<br>Shipping: `%name%`, `%id%`, `%ratio%`, `%coins%` | Custom lore lines appended automatically when an upgrade or hopper is socketed in the dashboard. |
| **Chat Notifications** (`messages.yml` / `config.yml`) | `%minion%`, `%type%`, `%tier%`, `%cost%`, `%material%`, `%amount%`, `%xp%`, `%fuel%`, `%time%`, `%limit%`, `%owner%` | Context values substituted dynamically inside MinionX pickup, fuel, upgrade, limit, and claim-protection chat alerts. |
