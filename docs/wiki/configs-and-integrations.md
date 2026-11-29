---
description: "Reference for all 11 YAML config files, MythicMobs, SkyBlock/land claims, custom item plugins, Bedrock support, and PAPI tokens."
icon: sliders
layout:
  width: wide
---

# Configuration Files & Plugin Integrations

MinionX keeps every subsystem clean inside `plugins/MinionX/` and detects server integrations automatically on startup and `/minion reload`.

---

## 1. Configuration Files Guide (`plugins/MinionX/`)

| File | Purpose |
|---|---|
| `config.yml` | Core plugin settings, feature toggles, bStats metrics toggle (`metrics.enabled`), storage backends (YAML, SQLite with WAL mode, pooled single-instance MySQL), display modes, and skill/collection/protection hooks. |
| `tiers.yml` | Global default action delays, storage slot counts, and upgrade costs (`1`–`12+`). |
| `minions.yml` | All `37` built-in minions + `3` multi-item examples (`amethyst`, `spider_example`, `ruby_minion`), target blocks/mobs, drop tables, per-tier heads, and tier overrides. |
| `minion_heads.yml` | Bundled tier-by-tier custom head textures for built-in minion families. |
| `fuels.yml` | Temporary and permanent fuel definitions and speed multipliers. |
| `upgrades.yml` | Functional accessories, compactors, auto-smelters, spreading drops, and shipping hoppers. |
| `skins.yml` | Cosmetic skin definitions, armor materials/colors, and held items (`55` skins included). |
| `storages.yml` | External minion storage chest types and slot capacities. |
| `prices.yml` | Base NPC sell prices and `default-price` fallback used by Automated Shipping hoppers. |
| `recipes.yml` | Compactor and Super Compactor 3000 compression recipes (`vanilla` and custom RPG items). |
| `messages.yml` | Configurable chat messages, prefixes, alerts, and minion dialogue lines. |

### Storage Backend Snippet (`config.yml`)

```yaml
# plugins/MinionX/config.yml
storage:
  type: YAML           # Supported: YAML (default), SQLITE, MYSQL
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

**Key Explanation:**
- `YAML`: Default flat-file storage (`minions_data.yml`). Requires zero setup for small-to-medium servers.
- `SQLITE`: Local embedded database (`minions.db`) running in WAL mode with fast non-blocking saves—recommended for medium-to-large single servers.
- `MYSQL`: Pooled relational database for dedicated single servers (**Note:** each server instance requires its own separate database schema; cross-server syncing across live proxies is not supported).
- Switching backends live is handled safely with **`/minion migrate <yaml|sqlite|mysql> confirm`**, and on-demand snapshots use **`/minion backup`**.

---

## 2. Supported Plugin Integrations

### MythicMobs (Combat Boss & Custom Mob Minions)
Combat minions can spawn and harvest custom MythicMobs entities (`v4` & `v5`) via `target-mob` in `minions.yml` or directly inside `/minion create` (right-click **Slot 10** to enter a MythicMobs ID in chat):

```yaml
# plugins/MinionX/minions.yml
custom-minions:
  skeletal_knight_minion:
    display-name: "&6Skeletal Knight Minion"
    archetype: COMBAT
    target-mob: "SkeletalKnight"   # MythicMobs internal ID
    held-tool: DIAMOND_SWORD
    drops:
      - material: BONE
        amount: 2
        chance: 1.0
```

### SkyBlock & Land Protection (SuperiorSkyblock2, BentoBox, WorldGuard, GriefPrevention, Towny, Lands)
- **9-Point Perimeter Validation:** MinionX checks the minion's center **and** outer boundary corners (`5×5`, `7×7`, or `9×9`) so minions cannot extend or harvest across neighboring claims or islands.
- **Island Co-op Controls (`config.yml`):**

```yaml
# plugins/MinionX/config.yml
security:
  access-mode: "TEAM_ACCESS"       # TEAM_ACCESS, OWNER_ONLY, or FULL_COOP
  allow-team-pickup: false         # Block teammates from picking up others' minions
  allow-team-break-storage: false  # Block teammates from breaking others' linked chests
```

- **SuperiorSkyblock2 & EcoCollections:** Island and player collections credit automatically when items are claimed.

### Economy & RPG Skills
- **Economy (`Vault`, `RoyaleEconomy`):** Automated Shipping hoppers in **Slot 28** deposit coins cleanly into player accounts.
- **RPG Skills (`AuraSkills`, `EcoSkills`, `mcMMO`):** Configured under `skill-rewards.types` in `config.yml`.

### Custom Item Packs (`ItemsAdder`, `MMOItems`, `Oraxen`, `EcoItems`, `Nexo`)
- Reference custom items anywhere in drops, recipes, or upgrades:
  - `itemsadder:<namespace>:<id>` or `itemsadder:<id>`
  - `mmoitems:<TYPE>:<ID>`
  - `oraxen:<id>`
  - `ecoitems:<id>`
  - `nexo:<id>`
- Or clone held items live in **Minion Creator Studio** (click **Slots 12–13** for drops or **Slot 24** for weapons).

### Bedrock Edition (`GeyserMC` & `Floodgate`)
- Automatically detects Bedrock clients and uses `settings.geyser-touch-friendly: true` in `config.yml` for mobile/console-friendly layouts.

---

## 3. Placeholders Reference (`PlaceholderAPI` & Config Tokens)

Only the **6 global `%minionx_...%` placeholders** evaluate inside external plugins (TAB, scoreboards, DeluxeMenus):

| Placeholder | Returns | Notes |
|---|---|---|
| `%minionx_placed%` | Placed minion count | Per player |
| `%minionx_limit%` | Effective placement cap (`Unlimited` if bypassed) | Per player |
| `%minionx_available%` | Remaining minion slots | Per player |
| `%minionx_bonus%` | Bonus slots granted | Per player |
| `%minionx_quarantine_status%` | `&cQUARANTINED` or `&aNORMAL` | Global (no player needed) |
| `%minionx_is_quarantined%` | `true` or `false` *(alias: `%minionx_quarantined%`)* | Global (no player needed) |

*(Per-minion and reward tokens such as `%tier_roman%`, `%delay%`, `%stored%`, `%capacity%`, `%harvested%`, `%amount%`, and `{expression}` apply inside `config.yml` and `messages.yml` sections.)*
