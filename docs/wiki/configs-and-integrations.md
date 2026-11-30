---
description: "How to connect custom ItemsAdder, MMOItems, Oraxen, EcoItems, Nexo, and MythicMobs items into minions.yml, recipes.yml, and prices.yml, plus all 11 YAML configs, claims, and PAPI tokens."
icon: sliders
layout:
  width: wide
---

# Configuration Files & Plugin Integrations

MinionX organizes plugin settings across **11 modular YAML files** inside `plugins/MinionX/` and detects supported protection, economy, skill, boss mob, and custom-item plugins automatically on startup and `/minion reload`.

---

## 1. How to Wire Third-Party Custom Items & MythicMobs

When building custom minions, drops, upgrades, compression outputs, or sell prices using **MythicMobs**, **ItemsAdder**, **MMOItems**, **Oraxen**, **EcoItems**, or **Nexo**, you can link external content either interactively via cursor cloning or cleanly via prefix syntax across YAML files.

{% tabs %}
{% tab title="In-Game Cursor Cloning (/minion create)" %}
Fastest workflow requiring zero item-ID lookup:
1. Spawn your custom RPG sword, ore, gem, or tool from ItemsAdder, MMOItems, Oraxen, EcoItems, or Nexo into your inventory.
2. Open **`/minion create`** (`Slot 19` in `/minionx`) and drop it straight onto **Slot 12/13 (Drops)** or **Slot 24 (Held Weapon)**—MinionX clones the full stack metadata automatically.
3. For **MythicMobs (`v4` & `v5`)** Combat minions, switch Archetype (`Slot 6`) to `COMBAT`, right-click **Slot 10**, and enter the exact MythicMobs internal mob name *(e.g. `SkeletalKnight`)* in chat.
4. Similarly inside **Upgrade Studio (`/minion create upgrade`)**, cursor-drop any plugin custom item onto the **Spreading Shelf (`Slots 18–26`)** to add it as a bonus upgrade drop!
{% endtab %}

{% tab title="End-to-End YAML Linking (minions.yml + recipes.yml + prices.yml)" %}
Use prefix strings across `minions.yml`, `upgrades.yml`, `recipes.yml`, and `prices.yml`:
- **ItemsAdder:** `itemsadder:<namespace>:<id>` *(or `itemsadder:<id>`)*
- **MMOItems:** `mmoitems:<TYPE>:<ID>` *(also supports `mmoitems:<TYPE>.<ID>` in `prices.yml`)*
- **Oraxen:** `oraxen:<id>`
- **EcoItems:** `ecoitems:<id>`
- **Nexo:** `nexo:<id>`

```yaml
# 1. Custom MythicMob + MMOItems Minion in plugins/MinionX/minions.yml
custom-minions:
  skeletal_knight_minion:
    display-name: "&6Skeletal Knight Minion"
    archetype: COMBAT
    target-mob: "SkeletalKnight"   # Exact MythicMobs internal ID
    hand-item: DIAMOND_SWORD
    drops:
      - material: BONE
        amount: 2
        chance: 1.0
      - item: "mmoitems:SWORD:BONE_DAGGER"
        amount: 1
        chance: 0.15

# 2. Custom Plugin Drop Pricing in plugins/MinionX/prices.yml
custom-prices:
  mmoitems_mithril:
    item: "mmoitems:MATERIAL.MITHRIL_INGOT"
    price: 120.0
  ecoitems_void_core:
    item: "ecoitems:void_core"
    price: 500.0
```
{% endtab %}
{% endtabs %}

---

## 2. All 10 Editable Configs (`plugins/MinionX/`) + Bundled Head Library

| File | Location | Responsibility | Modified In-Game By |
|---|---|---|---|
| `config.yml` | `plugins/MinionX/` | Feature toggles, limits, offline caps, nametags, GUI slots, storage backend (`YAML`, `SQLITE`, `MYSQL`), security, skill rewards, commands, and metrics (`metrics.enabled`). | `/minion quarantine`, `/minion reload`, `/minion migrate` |
| `tiers.yml` | `plugins/MinionX/` | Global default action delays, internal storage slots (`1–15`), and single-item upgrade costs (`1–12+`). | Global Tier Studio (`/minion tier`) |
| `minions.yml` | `plugins/MinionX/` | `37` built-in minions + `3` multi-item showcases (`amethyst`, `spider_example`, `ruby_minion`), drops, `max-tier` caps, `tier-styles`, and tier overrides. | Minion Creator Studio (`/minion create`) & Per-Minion Tier Studio |
| `fuels.yml` | `plugins/MinionX/` | Temporary & permanent fuel definitions, speed buffs, durations, `CustomModelData`, and glint. | Fuel Studio (`/minion create fuel`) |
| `upgrades.yml` | `plugins/MinionX/` | Standalone shipping hoppers (`AUTO_SELLER`) and multi-behavior upgrades (`AUTO_SMELTER`, `COMPACTOR`, `SUPER_COMPACTOR`, `SPEED_BUFF`, `EXPANDER`, `ITEM_SPREADING`). | Upgrade Studio (`/minion create upgrade`) |
| `skins.yml` | `plugins/MinionX/` | `55` built-in cosmetic skins plus custom heads, armor types, Hex/RGB dyes, and held tools. | Skin Creator (`/minion create skin`) |
| `storages.yml` | `plugins/MinionX/` | External minion storage chests (`CHEST`, `BARREL`, `TRAPPED_CHEST`, `ENDER_CHEST`), `1–27` capacities, and `storage-layouts`. | Storage Studio (`/minion create storage`) |
| `prices.yml` | `plugins/MinionX/` | Base NPC sell values (`prices:`), `custom-prices:`, and `default-price` fallback used by Automated Shipping hoppers. | Manual YAML edits |
| `recipes.yml` | `plugins/MinionX/` | Super Compactor 3000 rules for vanilla and custom-tagged RPG items (`compression-recipes:`). | Manual YAML edits |
| `messages.yml` | `plugins/MinionX/` | Chat prefix, action feedback, security alerts, Hex color formatting, and archetype dialogues (`dialogues:`). | Manual YAML edits |
| `minion_heads.yml` | *Bundled in JAR* | Built-in 12-tier skull texture families (`1–12`) used automatically and available for one-click family copy in Minion Studio. | Shipped defaults |

---

## 3. Storage Backends, Backups, Migration & Claim Protection

### Choosing the Right Database (`YAML`, `SQLite`, or `MySQL`)

{% tabs %}
{% tab title="Which Backend Should I Pick?" %}
| Backend | Best For | Key Advantages & Notes |
|---|---|---|
| **`YAML`** *(Default)* | Small servers / quick testing | Zero setup; stores placed minions cleanly inside readable files (`plugins/MinionX/minions_data.yml`). |
| **`SQLITE`** *(Recommended Single-Server)* | Survival, SMP, SkyBlock single servers | High-speed local file database (`minions.db`) with fast crash-safe writes, concurrent read performance, and live online backups via `/minion backup`. No external database host required. |
| **`MYSQL`** | Large servers with existing MySQL / MariaDB | Pooled SQL connections (`maximum-pool-size`, `minimum-idle`, `connection-timeout-ms`). **Important:** Give each Minecraft server its own separate database—sharing one MySQL database across multiple live servers simultaneously is not supported. |
{% endtab %}

{% tab title="What MinionX Saves & When" %}
**What is stored in your database / storage files:**
- Every placed minion's location, tier, active fuel timer, upgrades, skin, internal inventory, stored XP, and accumulated hopper coins.
- Linked external Minion Storage chest locations and stored chest items.
- Unclaimed `/minion claim` escrow items & crash-recovery tickets.
- Anti-dupe deletion locks (so picked-up or broken minions never reappear if a chunk or server rolls back) and persistent player bonus slot limits (`/minion limit add`).

**When MinionX saves automatically:**
- Periodically in the background (`settings.auto-save-interval`, every `5` minutes by default—skipping idle unchanged minions).
- Immediately in the background whenever a player closes a Minion GUI or a chunk unloads, plus a full barrier save when the server stops cleanly.
{% endtab %}

{% tab title="Config, Live Backup & Migration" %}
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
    use-ssl: false
    maximum-pool-size: 10
    minimum-idle: 2
    connection-timeout-ms: 5000
```

**Switching backends safely without losing any minions:**
1. Run **`/minion backup`** *(saves an online snapshot for `YAML` or `SQLITE`; for `MYSQL`, take a `mysqldump` snapshot externally)*.
2. Configure the target credentials in `config.yml` (if switching to `MYSQL`) and change `storage.type` to your new backend.
3. Run **`/minion migrate <yaml|sqlite|mysql> confirm`** in-game or from console to copy all placed minions, pending `/minion claim` items, anti-dupe locks, and player bonus limits cleanly.
{% endtab %}
{% endtabs %}

### Land & SkyBlock 9-Point Perimeter Protection
Supported hooks: **WorldGuard**, **GriefPrevention**, **Towny**, **Lands**, **SuperiorSkyblock2**, and **BentoBox**.

- **Why 9-Point Validation Matters:** When placing a minion (or equipping `Minion Expander` upgrades up to `7×7` or `9×9`), MinionX validates build permissions across all **9 boundary points** (center + 4 corners + 4 edge midpoints), stopping edge-placement exploits into neighbor claims or wilderness.
- **Per-Plugin Access Rules:** WorldGuard region flags, GriefPrevention build + container trust, Towny plot residency, Lands role checks (`canBuild` / `canAccess`), and SuperiorSkyblock2 / BentoBox island membership + native island collection progress are honored automatically.
- **Economy & Bedrock Defaults:** **Vault** / **RoyaleEconomy** powers Slot `28` hopper payouts cleanly without losing coins if offline; **`GeyserMC` & `Floodgate`** enable touch-friendly pagination when `settings.geyser-touch-friendly: true`.

---

## 4. Placeholders Quick Link

All **PlaceholderAPI (`%minionx_...%`)** tokens, **collection command tokens (`{amount * 2.5}`)**, and **GUI/nametag/message placeholders** have been moved to their own scannable reference page:

- **[Commands, Permissions & Placeholders](commands-permissions-and-placeholders.md)**


---

## 5. Compatibility Matrix & Protection Edge-Cases

| Plugin Hook | Verified Behavior & Edge-Case Notes |
|---|---|
| **BentoBox / AOneBlock / BSkyBlock** | Checks island membership and wilderness protections across all 9 boundary points (`5×5`, `7×7`, `9×9`). Wilderness placement outside an island claim is denied unless the player holds `minionx.bypass.protection`. Note: on **AOneBlock** islands, give MinionX a `5×5` solid block platform away from the active magic center phase block so expanding platforms never collide with phase resets. |
| **SuperiorSkyblock2** | Validates island trust automatically and forwards collected resource stacks into island collections when players claim drops (zero extra `collection-commands` needed). |
| **WorldGuard / GriefPrevention / Towny / Lands** | Checks build trust across all 9 perimeter points before placement or `Minion Expander` growth; GriefPrevention & Lands additionally verify container/access trust when opening GUIs or linked external chests. |
| **Vault & Economy Plugins** *(EssentialsX, CMI, CoinsEngine, RoyaleEconomy)* | MinionX connects strictly through **Vault**. When EssentialsX, CMI, RoyaleEconomy, or another economy plugin registers with Vault on Paper, Automated Shipping payouts (`Slot 28`) deposit directly into player balances. Vault must be installed alongside your economy plugin; if missing, earned coins remain safely preserved inside the minion. |
| **GeyserMC & Floodgate** | Automatically adapts catalog/editor pagination for Bedrock touch screens when `settings.geyser-touch-friendly: true` in `config.yml`. |
