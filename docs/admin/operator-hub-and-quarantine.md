---
description: "54-slot Operator Control Center, tamper/hopper/co-op locks, runtime auto-quarantine circuit breaker, escrow recovery, and migrations."
icon: shield-halved
---

# Operator Hub, Anti-Theft Security & Quarantine Mode

## 1. Operator Control Center (`/minionx`)

The 54-slot Operator Hub (`/minionx`, aliases `/minion op`, `/minionsx`, `/mxop`) centralizes catalogs, creator studios, and administrative emergency actions:

- **Slot 4 (`Server Overview`):** Active minion totals, registered counts (Minions, Skins, Fuels, Upgrades, Storages), and live Quarantine state.
- **Row 1 Catalogs (`Slots 10, 11, 13, 15, 16`):** Minions (`37+`), Fuels, Upgrades & Accessories, Storages, and Skins (`55`).
- **Row 2 Studios (`Slots 19, 21, 22, 23, 25`):** Minion Creator (`19`), Tier Studio (`21`), Custom Skin Creator (`22`), Fuel Studio (`23`), and Upgrade Studio (`25`).
- **Row 3 Tools (`Slots 30, 32`):** Storage Creator Studio (`30`) and Admin Starter Kits (`32`).
- **Row 5 Admin Controls (`Slots 45, 47, 49, 53`):** Close (`45`), Hot-Reload (`47`), Quarantine Toggle (`49`), and Purge All Active Minions (`53`, **Shift-Click required**).

---

## 2. Layered Anti-Theft & Tamper Controls

- **Entity & World Tamper Locks:** Cancels piston shifting (`BlockPistonExtendEvent` / `BlockPistonRetractEvent`), dispenser equipping (`BlockDispenseArmorEvent`), manual stand manipulation (`PlayerArmorStandManipulateEvent`), and sets native Paper `setCanMove(false)` stand locks.
- **Container & Siphon Blocking:** Minion storage chests block adjacent regular/trapped chest placement (preventing double-chest merges), block placing storages beside existing chests, stay withdrawal-only, and cancel vanilla hoppers, droppers, and hopper minecarts (`InventoryMoveItemEvent`).
- **Co-op Isolation (`config.yml`):** `security.access-mode` supports `TEAM_ACCESS` (default), `OWNER_ONLY`, and `FULL_COOP`, while `allow-team-pickup: false` and `allow-team-break-storage: false` lock dismantling and chest breaking to the owner or `minionx.admin`.
- **Bypass Permissions:** `QuarantineManager.canBypass(player)` honors `minionx.admin`, `minionx.admin.bypass`, and `minionx.quarantine.bypass`.
- **Atomic Disk Writes & Thread-Safe Claims:** File writes stage to temporary files and replace atomically; `/minion claim` uses per-player concurrency locking and async escrow queries so slow storage cannot freeze the main thread.

---

## 3. Runtime Auto-Quarantine, Escrow Recovery & Migration (`v1.0.4`)

```yaml
settings:
  quarantine-mode: false
  quarantine-freeze-ticks: false
  quarantine-auto-recovery:
    enabled: false
    interval-seconds: 60
```

- **Circuit-Breaker Separation:** Reaching `3` consecutive storage write failures (`AUTO_QUARANTINE_FAILURE_THRESHOLD = 3`) engages a **runtime** auto-quarantine state independently from `settings.quarantine-mode` in `config.yml`.
- **Auto-Recovery Flushing:** When `settings.quarantine-auto-recovery.enabled` is `true`, periodic storage health checks (`interval-seconds`, clamped to minimum `10` seconds) call `isHealthy()`, flush queued pending mutations (`flushPendingMutationsSync()`), reset failure counters, lift runtime quarantine cleanly, and broadcast `MinionQuarantineEvent`.

```mermaid
flowchart TD
    W["Async Storage Write"] --> OK{"Write Succeeded?"}
    OK -- Yes --> R["Reset Failure Counter"]
    OK -- No --> F["Increment Failure Count"]
    F --> T{"Count >= 3 Consecutive Failures?"}
    T -- No --> W
    T -- Yes --> Q["Engage Runtime Auto-Quarantine (config.yml Untouched)"]
    Q --> AR{"auto-recovery.enabled?"}
    AR -- No --> M["Admin Verifies Storage & Runs /minion quarantine off"]
    AR -- Yes --> P["Periodic Ping Succeeds?"]
    P -- Yes --> FL["Flush Pending Mutations & Lift Quarantine"]
```
- **Crash-Proof Recovery Ledger (`/minion recover` & `/minion claim`):**
  - Unfinished pickups or payouts interrupted mid-operation persist in the escrow ledger (`pending_operations.yml` / SQL tables).
  - `/minion claim` delivers verified unambiguous escrow items/XP safely while rejecting ambiguous entries for admin review via `/minion recover list` and `/minion recover resolve <opId> ...`.
- **Live Migration & Online Backups:**
  - `/minion backup` executes SQLite `VACUUM INTO` or YAML snapshots (MySQL prints a guard warning recommending external `mysqldump`).
  - `/minion migrate <yaml|sqlite|mysql> confirm` transfers placed minions, tombstones, pending storage purges, and `minion_player_limits`.
