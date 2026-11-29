---
description: "Complete command syntax, recovery ledger overrides, /minion backup & migrate, and permission nodes."
icon: terminal
layout:
  width: wide
---

# Complete Commands & Permissions Reference

## 1. Commands

| Command | Permission | Description |
|---|---|---|
| `/minionx` | `minionx.admin` | Opens the MinionX Operator Hub (aliases: `/minion op`, `/minionsx`, `/mxop`). |
| `/minion create [minion\|upgrade\|fuel\|skin\|storage]` | `minionx.admin` | Opens the specified in-game creator studio. |
| `/minion tier [id]` | `minionx.admin` | Opens Global (`tiers.yml`) or Per-Minion (`minions.yml`) Tier Studio. |
| `/minion give <player> <type> [tier]` | `minionx.admin` | Gives a minion head item (Tiers `I`–`XII+`). |
| `/minion give <player> <fuel_id>` | `minionx.admin` | Gives a fuel item from `fuels.yml`. |
| `/minion give <player> <upgrade_id>` | `minionx.admin` | Gives an upgrade or Automated Shipping hopper from `upgrades.yml`. |
| `/minion give <player> skin <skin_id>` | `minionx.admin` | Gives a cosmetic skin from `skins.yml`. |
| `/minion give <player> storage <storage_id>` | `minionx.admin` | Gives an external storage chest from `storages.yml`. |
| `/minion limit <check\|add\|remove\|set>` | `minionx.admin` | Views or modifies player minion limits (persisted across YAML and SQL Schema v4). |
| `/minion quarantine [on\|off\|status]` | `minionx.admin` | Toggles or inspects Emergency Quarantine Mode. |
| `/minion list` | `minionx.use` | Lists a player's placed minions and world coordinates. |
| `/minion claim` | `minionx.use` | Safely recovers verified escrow items & XP (runs storage query asynchronously with concurrency locking; blocks ambiguous entries). |
| `/minion recover list` | `minionx.admin` | Lists pending, quarantined, or ambiguous operations in the escrow ledger asynchronously. |
| `/minion recover resolve <opId> complete [reason]` | `minionx.admin` | Marks an operation `COMPLETE` and clears it from the ledger with an audit record. |
| `/minion recover resolve <opId> deliver [reason]` | `minionx.admin` | Delivers verified escrow items and safe XP (rejects ambiguous operations). |
| `/minion recover resolve <opId> deliver-force-all [reason]` | `minionx.admin` | Force-delivers items for an ambiguous operation while withholding unverified XP until audited. |
| `/minion recover resolve <opId> deliver-force-all-with-xp [reason]` | `minionx.admin` | Explicit admin override delivering both items and XP after manual log verification. |
| `/minion killall` | `minionx.admin` | Removes all placed minion entities/holograms and purges asynchronously across storage. |
| `/minion reload` | `minionx.admin` | Hot-reloads YAML configs, registries, quarantine state, and loaded minion visuals. |
| `/minion backup` | `minionx.admin` | Creates an on-demand online SQLite (`VACUUM INTO`) or YAML backup (MySQL prints safety warning). |
| `/minion migrate <yaml\|sqlite\|mysql> confirm` | `minionx.admin` | Migrates minion snapshots, recovery tombstones, pending purges, and player limits between backends. |

---

## 2. Permissions Matrix

| Permission | Default | Effect |
|---|---|---|
| `minionx.use` | `true` | Place, open, claim from, and list own minions. |
| `minionx.place` | `true` | Fallback permission allowing minion placement when `minionx.use` is absent. |
| `minionx.storage` | `true` | Open and withdraw from linked external minion storage chests. |
| `minionx.admin` | `op` | Full access to admin commands, studios, recovery, migrations, backups, and `/minionx`. |
| `minionx.bypass.limit` | `op` | Bypass maximum placed minions cap. |
| `minionx.limit.<number>` | — | Assign custom max placed minion count (e.g. `minionx.limit.10`). |
| `minionx.bypass.protection` | `op` | Bypass claim/island build and access checks. |
| `minionx.offline.unlimited` | `op` | Bypass `settings.max-offline-hours` cap. |
| `minionx.admin.bypass` | `op` | Interact with and release quarantined minion instances. |
| `minionx.quarantine.bypass` | `op` | Bypass global quarantine protections alongside `minionx.admin` / `minionx.admin.bypass`. |
