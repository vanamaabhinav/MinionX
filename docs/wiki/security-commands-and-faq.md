---
description: "Deep guide to anti-theft & chest locks, /minion claim escrow, /minion recover modes, Emergency Quarantine, auto-recovery, /minion backup & migrate, commands, permissions, and FAQ."
icon: shield-halved
layout:
  width: wide
---

# Anti-Theft Security, Quarantine, Commands & FAQ

MinionX enforces layered safeguards around placed minions, linked chests, economy payouts, inventory pickups, and storage backends so player drops cannot be duped, siphoned, or lost across crashes or database hiccups.

---

## 1. Anti-Theft, Entity & Container Protections

### World & Entity Tamper Blocking
- **Piston & Movement Locks:** Pistons cannot push or pull active minion models, and placed minions lock their movement natively so players or explosions cannot displace them out of protected regions.
- **Dispenser & Equipment Tamper Protection:** Dispensers are blocked from equipping armor, carved pumpkins, skulls, or shields onto minions, and players cannot right-click or shift-click minion entities to steal equipped armor or tools.
- **Custom Item World Protection:** Fuels and upgrades (including buckets such as Enchanted Lava Bucket, Magma Bucket, Plasma Bucket, and edible fuels such as Enchanted Bread) are blocked from being poured as liquids, placed as blocks, dispensed, eaten by players, or consumed inside vanilla crafting tables.

### Linked Storage Chest Safeguards
- **No Double-Chest Merging or Hopper Siphoning:** MinionX blocks placing regular or trapped chests directly beside (North/South/East/West) a linked Minion Storage chest, and blocks placing a new Minion Storage beside any existing chest. Vanilla hoppers, droppers, and hopper minecarts are also blocked from extracting or inserting items.
- **Withdrawal-Only Container UI:** Players can withdraw items cleanly from linked storage chests, while dragging or inserting outside items back in is rejected.

### Island & Claim Co-op Security (`security:` in `config.yml`)

{% tabs %}
{% tab title="Access Modes Explained" %}
- **`TEAM_ACCESS` *(Default)*:** Co-op teammates inside your island or claim can open the Minion Dashboard, insert fuel/upgrades, and withdraw harvested resources—**but dismantling/picking up someone else's minion and breaking linked chests remain blocked** (`allow-team-pickup: false`, `allow-team-break-storage: false`).
- **`OWNER_ONLY`:** Strict private mode. Only the original minion placer (or staff with `minionx.admin` / `minionx.bypass.protection`) can open the GUI, claim items, or pick up the minion.
- **`FULL_COOP`:** Shared island ownership. Trusted co-op members can manage and pick up minions freely (chest breaking still follows `allow-team-break-storage`).
{% endtab %}

{% tab title="YAML Configuration (config.yml)" %}
```yaml
# plugins/MinionX/config.yml
security:
  # TEAM_ACCESS (default), OWNER_ONLY, or FULL_COOP
  access-mode: "TEAM_ACCESS"

  # Allow island/claim teammates to dismantle other players' minions
  allow-team-pickup: false

  # Allow island/claim teammates to break chests linked to others' minions
  allow-team-break-storage: false
```

**Key Explanation:**
- Keep `allow-team-pickup: false` on public SkyBlock networks so temporary island members cannot take high-tier minions.
- Keep `allow-team-break-storage: false` so breaking a chest containing 27 slots of items requires either ownership or `minionx.admin`.
{% endtab %}
{% endtabs %}

---

## 2. Zero-Loss Pickup Escrow (`/minion claim`) & Crash Recovery (`/minion recover`)

### Multi-Phase Safe Pickup (`/minion claim`)
1. When a player clicks **Pickup Minion (Slot 53)**, active action locks prevent concurrent click-spam or double withdrawals.
2. MinionX collects the minion token, equipped skin, active fuel, upgrades, shipping hopper (plus coins), and stored drops **before** removing the entity from the world.
3. Any items or XP that cannot fit inside the player's 36 inventory slots move into a durable pending escrow queue. Once slots are cleared, running **`/minion claim`** delivers the queued items safely (guarded by a per-player claim lock and async storage lookup).

### Crash-Proof Recovery Ledger (`/minion recover`)
If the server loses power or crashes mid-pickup or mid-economy transfer, the operation stays tracked inside the recovery ledger (`pending_operations.yml` or SQL tables) so items are neither silently deleted nor duplicated.

| Subcommand | Safety Rule & When Admins Should Use It |
|---|---|
| `/minion recover list` | Asynchronously lists all pending, quarantined, or ambiguous operations with their `<opId>`, owner, and status without freezing the main thread. |
| `/minion recover resolve <opId> deliver [reason]` | **Recommended first check:** Delivers verified escrow items and safe XP **only** when the ledger confirms no ambiguity. Automatically rejects ambiguous entries to block dupes. |
| `/minion recover resolve <opId> deliver-force-all [reason]` | Force-delivers items from an ambiguous operation **while withholding unresolved XP** in the ledger until logs are checked. |
| `/minion recover resolve <opId> deliver-force-all-with-xp [reason]` | Audited override that delivers both items and stored XP after an administrator verifies server logs manually. |
| `/minion recover resolve <opId> complete [reason]` | Marks an already-resolved or invalid ledger operation as `COMPLETE` and records an audit entry without giving duplicate items. |

{% hint style="warning" %}
Always inspect `/minion recover list` and check server logs before running `deliver-force-all-with-xp`. Normal players running `/minion claim` are automatically blocked from claiming ambiguous operations until staff review them.
{% endhint %}

---

## 3. Emergency Quarantine, Runtime Auto-Protection & Storage Migration

Running **`/minion quarantine on`** (or toggling **Slot 49** in `/minionx`) broadcasts a network alert and immediately locks placement, pickups, GUI withdrawals, and storage chest access across the server—without shutting down or kicking players.

### Manual Quarantine vs. Runtime Auto-Quarantine Circuit Breaker

{% tabs %}
{% tab title="How Auto-Protection Works" %}
1. **Manual Quarantine (`settings.quarantine-mode`):** Saved in `config.yml` and survives restarts until an admin runs `/minion quarantine off` or toggles `/minionx` Slot 49.
2. **Runtime Auto-Quarantine Circuit Breaker:** If `3` consecutive storage write failures occur (e.g., temporary SQL disconnect or full disk), MinionX automatically engages **runtime quarantine** to freeze withdrawals and prevent item loss/duplication—**without overwriting your manual `quarantine-mode: false` setting in `config.yml`**.
3. **Automatic Recovery (`quarantine-auto-recovery`):** When enabled, MinionX pings the storage engine every `interval-seconds` (minimum enforced at `10` seconds, default `60`). Once healthy, it flushes queued pending mutations, resets failure counts, and lifts runtime quarantine automatically.
4. **Optional AI Freeze (`quarantine-freeze-ticks`):** When `false` (default), placed minions still run harvest cycles privately while players cannot withdraw; when `true`, harvesting ticks pause too.
{% endtab %}

{% tab title="YAML Configuration (config.yml)" %}
```yaml
# plugins/MinionX/config.yml
settings:
  quarantine-mode: false           # Manual emergency lockdown flag
  quarantine-freeze-ticks: false   # true = freeze minion harvest ticks as well as GUI actions
  quarantine-auto-recovery:
    enabled: false                 # Periodically verify storage and lift quarantine once healthy
    interval-seconds: 60           # Health check interval (minimum 10s)
```
{% endtab %}
{% endtabs %}

### On-Demand Backups & Live Backend Migration
- **`/minion backup`:** Creates an online snapshot cleanly without stopping the server for **SQLite** and **YAML** storage. *(For external MySQL/MariaDB databases, `/minion backup` prints a safety notice recommending `mysqldump` rather than locking tables directly from Minecraft.)*
- **`/minion migrate <yaml|sqlite|mysql> confirm`:** Safely transfers all placed minion snapshots, recovery tombstones, pending storage purges, and per-player placement limits (`minion_player_limits`) between YAML, SQLite, and MySQL.

{% hint style="info" %}
Players with `minionx.admin`, `minionx.admin.bypass`, or `minionx.quarantine.bypass` (or OP) can bypass quarantine restrictions to inspect chests, release minions safely, or verify recovery states.
{% endhint %}

---

## 4. Complete Commands, Permissions & LuckPerms Setup

### Commands
| Command | Permission | Description |
|---|---|---|
| `/minionx` | `minionx.admin` | Opens the 54-slot Operator Hub (aliases: `/minion op`, `/minionsx`, `/mxop`). |
| `/minion create [minion\|upgrade\|fuel\|skin\|storage]` | `minionx.admin` | Opens the requested in-game Creator Studio (defaults to Minion Creator Studio). |
| `/minion tier [id]` | `minionx.admin` | Opens Global (`tiers.yml`) or Per-Minion (`minions.yml`) Tier Studio. |
| `/minion give <player> <minion_type\|custom_id> [tier]` | `minionx.admin` | Gives a built-in or custom minion head item (Tiers `I`–`XII+` or custom `max-tier`). |
| `/minion give <player> <fuel_id>` | `minionx.admin` | Gives a fuel item directly by its `fuels.yml` ID. |
| `/minion give <player> <upgrade_id>` | `minionx.admin` | Gives a utility upgrade or Slot `28` hopper directly by its `upgrades.yml` ID. |
| `/minion give <player> skin <skin_id>` | `minionx.admin` | Gives a cosmetic skin token from `skins.yml` *(direct `<skin_id>` also works)*. |
| `/minion give <player> storage <storage_id> [amount]` | `minionx.admin` | Gives external storage chests from `storages.yml` *(direct `<storage_id> [amount]` also works)*. |
| `/minion limit <check\|add\|remove\|set> <player> [amount]` | `minionx.admin` | Inspects (`check`) or edits persistent player minion limits (`<player> <amount>`). |
| `/minion quarantine [on\|off\|status\|toggle]` | `minionx.admin` | Toggles or checks Emergency Quarantine status. |
| `/minion list` | `minionx.use` | Displays a player's active minions and world coordinates. |
| `/minion claim` | `minionx.use` | Collects verified escrow items and XP asynchronously; blocks ambiguous entries. |
| `/minion recover list` | `minionx.admin` | Lists pending, quarantined, or ambiguous escrow operations asynchronously. |
| `/minion recover resolve <opId> complete [reason]` | `minionx.admin` | Clears an operation from the escrow ledger with an audit record. |
| `/minion recover resolve <opId> deliver [reason]` | `minionx.admin` | Delivers verified escrow items & safe XP (rejects ambiguous operations). |
| `/minion recover resolve <opId> deliver-force-all [reason]` | `minionx.admin` | Force-delivers items from an ambiguous entry while withholding unverified XP. |
| `/minion recover resolve <opId> deliver-force-all-with-xp [reason]` | `minionx.admin` | Audited admin override delivering both items and XP. |
| `/minion killall` | `minionx.admin` | Removes all active minion entities, holograms, and tasks across worlds cleanly. |
| `/minion reload` | `minionx.admin` | Hot-reloads YAML configs, registries, quarantine settings, and loaded visuals. |
| `/minion backup` | `minionx.admin` | Creates an on-demand online SQLite or YAML storage snapshot. |
| `/minion migrate <yaml\|sqlite\|mysql> confirm` | `minionx.admin` | Migrates minions, tombstones, pending purges, and limits to another backend. |

### Permissions
| Permission | Default | Effect |
|---|---|---|
| `minionx.use` | `true` | Place, open, claim from, and view own minions. |
| `minionx.place` | `true` | Fallback permission allowing placement if `minionx.use` is absent. |
| `minionx.storage` | `true` | Place and withdraw from external linked minion storage chests. |
| `minionx.admin` | `op` | Full access to Operator Hub, Studios, recovery, migrations, backups, and reload. |
| `minionx.bypass.limit` | `op` | Ignores `settings.max-minions-per-player` and rank limits. |
| `minionx.limit.<number>` | — | Assigns a rank-specific placement cap (e.g., `minionx.limit.15`). |
| `minionx.bypass.protection` | `op` | Bypasses SkyBlock/land claim placement and access verification. |
| `minionx.offline.unlimited` | `op` | Bypasses `settings.max-offline-hours` cap during offline catch-up. |
| `minionx.admin.bypass` | `op` | Allows interacting with and releasing quarantined minion instances. |
| `minionx.quarantine.bypass` | `op` | Allows bypassing global quarantine restrictions alongside `minionx.admin.bypass`. |

### Copy-Paste LuckPerms Role Matrix

```bash
# Default Player Group (5 global default limit + claims/storage enabled)
lp group default permission set minionx.use true
lp group default permission set minionx.storage true

# VIP / Donator Rank (raises placement cap to 15 + unlimited offline catch-up)
lp group vip permission set minionx.limit.15 true
lp group vip permission set minionx.offline.unlimited true

# Moderator / Support Staff (inspection + quarantine & protection bypass without Studio editing)
lp group moderator permission set minionx.bypass.protection true
lp group moderator permission set minionx.quarantine.bypass true

# Server Administrator (full studios, limits, recovery, backups, migrations)
lp group admin permission set minionx.admin true
lp group admin permission set minionx.bypass.limit true
```

---

## 5. Quick FAQ & Diagnostics

- **Looking for detailed diagnostics & troubleshooting?** See **[Troubleshooting & FAQ](troubleshooting-and-faq.md)** for compression isolation checks, tier auto-compression limits, `FULL` smart auto-wake rules, MySQL/SQLite migrations, and crash escrow recovery.
