---
description: "Co-op theft protection, /minion claim escrow, Emergency Quarantine, /minion backup & migrate, commands, permissions, and FAQ."
icon: shield-halved
layout:
  width: wide
---

# Anti-Theft Security, Quarantine, Commands & FAQ

MinionX protects player inventories, island economies, and server storage against click-spam exploits, co-op theft, and database interruptions.

---

## 1. Anti-Theft & Exploit Protections

- **Click & Duplication Locks:** Action locks serialize clicks, storage transfers, and shipping hopper claims (`Slot 28` and `/minion claim`).
- **Entity & Hopper Tamper Blocking:** Pistons cannot move minions, dispensers cannot swap minion armor or skulls, and vanilla hoppers/droppers/hopper minecarts cannot extract from or push into linked minion chests.
- **Co-op Safeguards (`security` in `config.yml`):** Only the original placer (or OPs) can pick up minions or break linked chests by default (`allow-team-pickup: false`, `allow-team-break-storage: false`).
- **Safe Inventory Escrow (`/minion claim` & `/minion recover`):**
  - If a player's inventory fills up during pickup, excess drops and stored XP are queued safely for `/minion claim`.
  - Unfinished pickups or payouts interrupted by a server crash are preserved in the recovery ledger for admins via `/minion recover list` and `/minion recover resolve`.

---

## 2. Emergency Quarantine & Storage Recovery

Running **`/minion quarantine on`** (or clicking **Slot 49** in `/minionx`) locks down pickups, placement, storage chest interactions, and withdrawals immediately without shutting down the server.

### Automatic Runtime Protection & Backups (`config.yml`)

```yaml
# plugins/MinionX/config.yml
settings:
  quarantine-mode: false           # Manual emergency lockdown flag
  quarantine-freeze-ticks: false   # true = pause work cycles too; false = keep producing safely
  quarantine-auto-recovery:
    enabled: false                 # Periodically verify storage and lift runtime quarantine once healthy
    interval-seconds: 60
```

**Key Explanation:**
- **Automatic Safety Circuit Breaker:** If consecutive storage write failures occur at runtime, MinionX pauses affected interactions automatically without overwriting your manual `quarantine-mode` setting in `config.yml`, restoring normal operations automatically once storage recovers.
- **`/minion backup`:** Creates an online snapshot for SQLite or YAML storage before maintenance.
- **`/minion migrate <yaml|sqlite|mysql> confirm`:** Migrates placed minions, recovery tombstones, pending mutations, and player limits cleanly between storage backends.

---

## 3. Commands & Permissions Reference

### Commands
| Command | Permission | Description |
|---|---|---|
| `/minionx` | `minionx.admin` | Opens the Operator Hub (aliases: `/minion op`, `/minionsx`, `/mxop`). |
| `/minion create [type]` | `minionx.admin` | Opens an In-Game Studio (`minion`, `fuel`, `skin`, `upgrade`, `storage`). |
| `/minion tier [id]` | `minionx.admin` | Opens Global or Per-Minion Tier Studio. |
| `/minion give <player> <item> [tier]` | `minionx.admin` | Gives a minion, fuel, upgrade, skin, or storage chest. |
| `/minion limit <check\|set\|add> <player>` | `minionx.admin` | Views or edits player minion placement limits. |
| `/minion quarantine [on\|off\|status]` | `minionx.admin` | Toggles or checks Emergency Quarantine Mode. |
| `/minion list` | `minionx.use` | Lists a player's placed minions and coordinates. |
| `/minion claim` | `minionx.use` | Claims queued escrow items and stored XP after a full-inventory pickup. |
| `/minion recover list` | `minionx.admin` | Lists pending or ambiguous entries in the recovery ledger. |
| `/minion recover resolve <opId> complete [reason]` | `minionx.admin` | Clears a verified ledger operation with an audit note. |
| `/minion recover resolve <opId> deliver [reason]` | `minionx.admin` | Delivers verified escrow items & XP for unambiguous entries. |
| `/minion recover resolve <opId> deliver-force-all [reason]` | `minionx.admin` | Force-delivers items from an ambiguous operation (withholds unverified XP). |
| `/minion recover resolve <opId> deliver-force-all-with-xp [reason]` | `minionx.admin` | Audited admin override delivering both items and XP. |
| `/minion killall` | `minionx.admin` | Removes all active minion entities across worlds. |
| `/minion reload` | `minionx.admin` | Reloads configs, registries, quarantine state, and loaded minion visuals. |
| `/minion backup` | `minionx.admin` | Creates an on-demand storage backup (SQLite or YAML). |
| `/minion migrate <yaml|sqlite|mysql> confirm` | `minionx.admin` | Migrates saved minions, tombstones, pending mutations, and player limits. |

### Permissions
- `minionx.use` — Place, open, claim from, and list own minions (Default: `true`)
- `minionx.place` — Fallback permission to place minions (Default: `true`)
- `minionx.storage` — Open linked external storage chests (Default: `true`)
- `minionx.admin` — Full access to studios, recovery commands, and `/minionx` (Default: `op`)
- `minionx.bypass.limit` — Bypass player placement limits (Default: `op`)
- `minionx.limit.<number>` — Grant a custom per-rank placement limit
- `minionx.bypass.protection` — Bypass claim/island protection checks (Default: `op`)
- `minionx.offline.unlimited` — Bypass `settings.max-offline-hours` cap (Default: `op`)
- `minionx.admin.bypass` — Interact with and release quarantined minions (Default: `op`)
- `minionx.quarantine.bypass` — Bypass global quarantine locks on interactions/pickups (Default: `op`)

---

## 4. Frequently Asked Questions (FAQ)

**Q: How does Automated Shipping sell items when storage fills up?**  
A: When both the minion's internal slots and any adjacent linked chest are full, Budget (`50%`) or Enchanted (`90%`) Hoppers convert overflow using `prices.yml`. Earned coins stay inside Slot 28 until collected.

**Q: Can co-op teammates steal items or break minion storage chests?**  
A: No. Under default `TEAM_ACCESS` security (`allow-team-pickup: false`, `allow-team-break-storage: false`), teammates cannot pick up another player's minions or break linked chests, and chests are withdrawal-only.

**Q: How does offline catch-up handle fuel expiration?**  
A: Elapsed downtime is segmented across active fuel burn windows so speed boosts apply only while the fuel lasted, stopping cleanly once storage saturates.

**Q: Can custom minions cap below Tier 12 or use multi-item upgrade recipes?**  
A: Yes. Set `max-tier` and per-tier `upgrade-requirements` inside `minions.yml` or live in-game via **Tier Studio** (`/minion tier <id>`).
