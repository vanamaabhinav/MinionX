---
description: "Bounded scheduler mechanics, modular YAML architecture, SQLite WAL mode, HikariCP MySQL pooling, and Schema v4 migrations."
icon: database
layout:
  width: wide
---

# Work Cycles, Modular Config & Storage Architecture

## 1. Two-Phase Operational Loop

All minions run inside a bounded-budget generational scheduler across a `5×5` base radius (`7×7` with 1 Expander, `9×9` max at `settings.max-working-radius: 4`):

1. **Generation Phase:** Places target ore/block (`MINER`), plants/hydrates crop (`FARMING`), grows saplings/logs (`FORAGING`), or spawns tracked entities (`COMBAT`, capped by `settings.combat.max-mobs-per-minion`).
2. **Harvest Phase:** Harvests mature targets and applies Auto-Smelter, Compactor/Super Compactor 3000, Item Spreading, internal storage, linked adjacent chests, or Slot 28 shipping overflow.

### Runtime Safety Details
- **Undead Daylight Protection:** Event interception prevents daylight burn on combat-minion undead mobs without helmets.
- **Range Scanning & Tracking:** Targets pushed outside bounds pause harvest cleanly (`No Mobs in Range!`) while staying tracked to stop runaway respawning.
- **Pickup Preservation:** Dismantling a minion leaves existing world blocks/entities in place safely.

---

## 2. Modular Configuration Architecture (`plugins/MinionX/`)

```text
plugins/MinionX/
├── config.yml        # Core runtime settings, toggles, storage, metrics & hooks
├── tiers.yml         # Global delays, storage slots & upgrade costs per tier
├── minions.yml       # 37 built-in + custom minions, caps, overrides & multi-drops
├── minion_heads.yml  # Tier-by-tier head textures for built-in minion families
├── fuels.yml         # Temporary/permanent fuels, multipliers & burn durations
├── upgrades.yml      # Smelters, compactors, expanders, spreading & shipping hoppers
├── skins.yml         # 55 cosmetic skins, armor presets/RGB dyes & held items
├── storages.yml      # External chest models & slot capacities (1-27)
├── prices.yml        # Base NPC prices & default-price fallback for hoppers
├── recipes.yml       # Compactor and Super Compactor 3000 compression recipes
└── messages.yml      # Prefix, alerts, localization & speech dialogue pools
```

### Core `config.yml` Tuning Block

```yaml
settings:
  destroy-temporary-fuel-on-removal: true
  geyser-touch-friendly: true
  tick-interval: 1
  auto-save-interval: 6000
  max-minions-per-player: 5
  max-offline-hours: 168
  max-working-radius: 4
  enable-animations: true
  enable-sounds: true
  enable-particles: true

metrics:
  enabled: true
```

---

## 3. Storage Engines & `v1.0.4` Schema v4 Hardening

```yaml
storage:
  type: YAML           # Options: YAML (default), SQLITE, MYSQL
  sqlite:
    file: "minions.db"
  mysql:
    host: "localhost"
    port: 3306
    database: "minions"
    username: "root"
    password: ""
    maximum-pool-size: 10
    minimum-idle: 2
    connection-timeout-ms: 5000
```

### Key Technical Details (`v1.0.4`)
{% hint style="warning" %}
**Single-Server Isolation:** MySQL storage is designed strictly for single-server relational persistence; multiple servers **must** point to separate isolated schemas (no cross-server proxy state sync).
{% endhint %}

- **SQLite Optimization:** Honors `storage.sqlite.file` (with `data/<file>` fallback) and applies `PRAGMA journal_mode=WAL`, `PRAGMA synchronous=NORMAL`, and `PRAGMA busy_timeout=5000`.
- **HikariCP Pooling (`5.1.0`):** Reuses pooled SQLite/MySQL connections governed by `maximum-pool-size`, `minimum-idle`, `connection-timeout-ms`, and `use-ssl`, with UTF-8 encoding and `allowPublicKeyRetrieval` for MySQL/MariaDB compatibility.
- **Schema v4 Parity:** Persists placed minions (loaded with bulk `JOIN` queries), recovery tombstones/escrow operations, `minion_player_limits` (auto-importing legacy `data/player_limits.yml` when empty), and `minion_pending_storage_purges`.
- **Live Migration & Backups:**
  - `/minion migrate <yaml|sqlite|mysql> confirm` migrates minions, tombstones, pending storage purges, and player limits between backends.
  - `/minion backup` performs online SQLite `VACUUM INTO` or YAML directory snapshots (MySQL emits a safety warning recommending external `mysqldump`).

### Safe Storage Migration Walkthrough

{% stepper %}
{% step %}
### Create an On-Demand Backup
Run `/minion backup` (for YAML/SQLite) or `mysqldump` (if migrating from an external MySQL database).
{% endstep %}

{% step %}
### Run `/minion migrate <target> confirm`
Execute `/minion migrate sqlite confirm` (or `mysql` / `yaml`) while active server operations are paused or in low-traffic maintenance.
{% endstep %}

{% step %}
### Update `storage.type` in `config.yml` & Reload
Confirm migration counts succeed, ensure `config.yml` points to the target backend, and run `/minion reload` (or restart for cold pool verification).
{% endstep %}
{% endstepper %}
