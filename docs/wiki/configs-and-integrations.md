---
description: "Complete guide to all 11 modular YAML config files, YAML/SQLite/MySQL storage backends, MythicMobs, 9-point claim boundaries, RPG hooks, Bedrock support, and placeholders."
icon: sliders
layout:
  width: wide
---

# Configuration Files & Plugin Integrations

MinionX keeps plugin configuration cleanly organized across **11 purpose-built YAML files** inside `plugins/MinionX/` and detects supported protection, economy, skill, and custom item plugins automatically on startup and `/minion reload`.

---

## 1. Configuration Files Architecture (`plugins/MinionX/`)

| File | Responsibility | Modified In-Game By |
|---|---|---|
| `config.yml` | Feature toggles, runtime limits, offline catch-up caps, nametag modes, GUI slot map, storage backend (`YAML`, `SQLITE`, `MYSQL`), security rules, skill rewards, collection commands, and bStats (`metrics.enabled`). | `/minion quarantine`, `/minion reload`, `/minion migrate` |
| `tiers.yml` | Global default action delays, internal storage slots (`1–15`), and single-item upgrade costs (`1–12+`). | Global Tier Studio (`/minion tier`) |
| `minions.yml` | `37` built-in minions + `3` multi-item examples (`amethyst`, `spider_example`, `ruby_minion`), drops, `max-tier` caps, `tier-styles`, and tier overrides. | Minion Creator Studio (`/minion create`) & Per-Minion Tier Studio |
| `minion_heads.yml` | Bundled tier-by-tier custom head texture families (`1–12`) used by built-in minions and quick-copy in Minion Studio. | Shipped defaults |
| `fuels.yml` | Temporary & permanent fuel definitions, multipliers, durations, `CustomModelData`, and glow flags. | Fuel Studio (`/minion create fuel`) |
| `upgrades.yml` | Standalone shipping hoppers (`AUTO_SELLER`) and multi-behavior upgrades (`AUTO_SMELTER`, `COMPACTOR`, `SUPER_COMPACTOR`, `SPEED_BUFF`, `EXPANDER`, `ITEM_SPREADING`). | Upgrade Studio (`/minion create upgrade`) |
| `skins.yml` | `55` built-in cosmetic skins plus custom heads, armor types, Hex/RGB dyes, and held tools. | Skin Creator (`/minion create skin`) |
| `storages.yml` | External minion storage chests (`CHEST`, `BARREL`, `TRAPPED_CHEST`, `ENDER_CHEST`) and `1–27` slot capacities. | Storage Studio (`/minion create storage`) |
| `prices.yml` | Base NPC sell prices (`prices:`) and `default-price` fallback used by Automated Shipping hoppers. | Manual YAML edits |
| `recipes.yml` | Super Compactor 3000 compression rules for vanilla and custom-tagged RPG items (`compression-recipes:`). | Manual YAML edits |
| `messages.yml` | Chat prefix, action feedback, security alerts, Hex color strings, and archetype speech bubble pools (`dialogues:`). | Manual YAML edits |

### Choosing a Storage Backend (`config.yml`)

{% tabs %}
{% tab title="Backend Comparison" %}
- **`YAML` *(Default)*:** Stores placed minions in `minions_data.yml` using temp-file atomic swaps. Zero setup—ideal for small-to-medium single servers.
- **`SQLITE` *(Recommended Single-Server)*:** Local embedded `minions.db` running with WAL journaling (`WAL`), normal sync, and lock busy timeouts for fast async saves and online snapshots (`/minion backup`).
- **`MYSQL` *(Pooled Single-Instance Relational)*:** Uses **HikariCP** connection pooling (`maximum-pool-size`, `minimum-idle`, `connection-timeout-ms`). Use an **isolated database schema per server instance**—multi-proxy shared cross-server synchronization is not supported.
{% endtab %}

{% tab title="YAML Configuration (config.yml)" %}
```yaml
# plugins/MinionX/config.yml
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

**Switching Safely:** Always run `/minion backup` first, update `storage.type`, then run `/minion migrate <yaml|sqlite|mysql> confirm` to migrate placed minions, tombstones, pending storage purges, and player limits.
{% endtab %}
{% endtabs %}

---

## 2. Plugin Integrations & Protection Hooks

### Land & SkyBlock 9-Point Perimeter Protection
Supported plugins: **WorldGuard**, **GriefPrevention**, **Towny**, **Lands**, **SuperiorSkyblock2**, and **BentoBox**.

- **Why 9-Point Validation Matters:** When placing a minion (or equipping `Minion Expander` upgrades that grow its area from `5×5` to `7×7` or `9×9`), MinionX validates build permissions at **all 9 points**—the minion center plus the 4 corners and 4 edge midpoints of its working boundary—preventing players from placing a minion just inside their claim to harvest a neighbor's claim or wilderness.
- **Granular Checks per Plugin:**
  - **WorldGuard:** Evaluates region build flags across the perimeter.
  - **GriefPrevention:** Verifies claim build trust for placement/expansion and container trust for opening/accessing minion GUIs and linked chests.
  - **Towny:** Verifies resident/town plot build permissions.
  - **Lands:** Verifies land area `canBuild` and `canAccess` role permissions.
  - **SuperiorSkyblock2 & BentoBox:** Verifies island membership/build access and forwards SuperiorSkyblock2 resource claims automatically to island collections with zero extra command setup.

### MythicMobs (`v4` & `v5` Combat Integration)
Combat minions spawn MythicMobs bosses or custom mobs natively when `target-mob` is set to your MythicMobs internal ID:

```yaml
# plugins/MinionX/minions.yml
custom-minions:
  skeletal_knight_minion:
    display-name: "&6Skeletal Knight Minion"
    archetype: COMBAT
    target-mob: "SkeletalKnight"   # Exact MythicMobs internal ID
    held-tool: DIAMOND_SWORD
    drops:
      - material: BONE
        amount: 2
        chance: 1.0
      - item: "mmoitems:SWORD:BONE_DAGGER"
        amount: 1
        chance: 0.15
```

- **Studio Shortcut:** In `/minion create` (`COMBAT` archetype), right-click **Slot 10** and type `SkeletalKnight` in chat—or drop any Spawn Egg for vanilla mobs.
- **Safe Behavior:** Spawned MythicMobs are tagged to prevent distance despawning (`No Mobs in Range!` pauses spawning if targets are pushed out of bounds), while manual player kills award standard MythicMobs loot and XP.

### Custom Item Frameworks (`ItemsAdder`, `MMOItems`, `Oraxen`, `EcoItems`, `Nexo`)
Use external custom items seamlessly across `minions.yml` drops, `recipes.yml` compression inputs/outputs, `prices.yml` custom values, or held tools:
- `itemsadder:<namespace>:<id>` or `itemsadder:<id>`
- `mmoitems:<TYPE>:<ID>`
- `oraxen:<id>`
- `ecoitems:<id>`
- `nexo:<id>`
- **No-YAML Alternative:** Pick up any custom item in survival/creative and click **Slot 12/13 (Drops)** or **Slot 24 (Held Weapon)** inside `/minion create`—MinionX clones the full item stack metadata automatically.

### Economy, RPG Skills & Bedrock Edition
- **Economy (`Vault` & `RoyaleEconomy`):** Required for Budget (`50%`) and Enchanted (`90%`) Shipping Hopper payouts (`Slot 28`). Coins held in Slot 28 never vanish if Vault isn't loaded yet.
- **RPG Skills (`AuraSkills`, `EcoSkills`, `mcMMO`):** Automatically awards configured `skill-rewards.types` experience when players collect drops from minions.
- **Bedrock Edition (`GeyserMC` & `Floodgate`):** When `settings.geyser-touch-friendly: true`, Bedrock clients receive symmetrical touch-friendly inventory pagination.

---

## 3. Placeholders Reference (`PlaceholderAPI` & Internal Configs)

### External PlaceholderAPI Tokens (`%minionx_...%`)
Use these 6 global placeholders anywhere **PlaceholderAPI** is supported (TAB, FeatherBoard, scoreboards, DeluxeMenus, holograms):

| Placeholder | Returns | Scope |
|---|---|---|
| `%minionx_placed%` | Active minion count | Per player |
| `%minionx_limit%` | Effective placement limit (`Unlimited` if bypassed) | Per player |
| `%minionx_available%` | Remaining slots available (`Unlimited` if bypassed) | Per player |
| `%minionx_bonus%` | Extra bonus cap granted to the player | Per player |
| `%minionx_quarantine_status%` | `&cQUARANTINED` or `&aNORMAL` | Global *(works without player)* |
| `%minionx_is_quarantined%` | `true` or `false` *(alias: `%minionx_quarantined%`)* | Global *(works without player)* |

### Internal Config & Message Placeholders
- **`collection-commands` (`config.yml`):** `%player%`, `%player_uuid%`, `%amount%`, `%item%`, `%item_material%`, `%minion_type%`, `%minion_type_id%`, `%tier%`, `%tier_roman%`, `%minion_tier%`, `%minion_tier_roman%`, `%total_harvested%`, `%stored%`, `%max_capacity%`, `%x%`, `%y%`, `%z%`, `%world%`, `%minion_has_storage%`, `%minion_storage_name%`, `%minion_storage_used%`, `%minion_storage_capacity%`, `%minion_storage_full%`, `{expression}` *(e.g., `{amount * 1.5}`)*, plus external PlaceholderAPI tags.
- **Nametags & Dialogues:** `%tier%`, `%tier_roman%`, `%minion_name%`, `%status%`, `%total%`, `%message%`.
- **Dashboard & Item Lores:** `%delay%`, `%harvested%`, `%stored%`, `%capacity%`, `%status%`, `%name%`, `%id%`, `%ratio%`, `%coins%`, `%type%`, `%slots%`.
- **Chat Messages (`messages.yml`):** `%minion%`, `%type%`, `%tier%`, `%cost%`, `%material%`, `%amount%`, `%xp%`, `%fuel%`, `%time%`, `%limit%`, `%owner%`.
