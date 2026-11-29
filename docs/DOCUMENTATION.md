# MinionX Administrator Manual & Server Owner Documentation

> **MinionX** - Autonomous Minions Plugin for **Paper / Purpur / Pufferfish 1.20.4 – 1.21+**  
> **Author:** AbhinavVanama  
> **Plugin Version:** `v1.0.4` (Release)  
> **Source Repository:** [https://github.com/vanamaabhinav/MinionX](https://github.com/vanamaabhinav/MinionX)

---

## Table of Contents
1. [System Requirements & Installation](#1-system-requirements--installation)
2. [Quick Start Deployment](#2-quick-start-deployment)
3. [Minion Work Cycles & Mechanics](#3-minion-work-cycles--mechanics)
4. [Modular Configuration Architecture](#4-modular-configuration-architecture)
5. [In-Game Creator Studios](#5-in-game-creator-studios)
   * [Minion Creator Studio (`/minion create`)](#minion-creator-studio)
   * [Upgrade & Hopper Creator Studio (`/minion create upgrade`)](#upgrade--hopper-creator-studio)
   * [Fuel Creator Studio (`/minion create fuel`)](#fuel-creator-studio)
   * [Tier Creator & Editor Studio (`/minion tier`)](#tier-creator--editor-studio)
   * [Skin Creator Studio (`/minion create skin`)](#skin-creator-studio)
   * [Storage Creator Studio (`/minion create storage`)](#storage-creator-studio)
6. [Per-Minion Tier Customization & Per-Tier Visual Styles](#6-per-minion-tier-customization--per-tier-visual-styles)
7. [Super Compactor 3000 & Unified Custom Items Support](#7-super-compactor-3000--unified-custom-items-support)
8. [Multi-Drop Engine with Chance Percentages](#8-multi-drop-engine-with-chance-percentages)
9. [Operator Control Center (`/minionx`)](#9-operator-control-center-minionx)
10. [Anti-Theft Security & Emergency Quarantine Mode](#10-anti-theft-security--emergency-quarantine-mode)
11. [Plugin Integrations & Protection Hooks](#11-plugin-integrations--protection-hooks)
12. [Complete Commands & Permissions Reference](#12-complete-commands--permissions-reference)
13. [Administrator FAQ & Troubleshooting](#13-administrator-faq--troubleshooting)
14. [Developer API & Events Guide](#14-developer-api--events-guide)

---

## 1. System Requirements & Installation

MinionX is engineered for production Minecraft servers with bounded-budget tick scheduling, non-ticking display entities, and deterministic offline downtime simulation.

### Requirements:
* **Server Software:** Paper, Purpur, or Pufferfish (1.20.4 – 1.21.x). *(Spigot and CraftBukkit are not supported due to modern display entities and asynchronous tick requirements)*.
* **Java Version:** Java 17 LTS or newer *(Java 21 required for Minecraft 1.20.5+)*
* **Network:** Optional connection for asynchronous GitHub update checks, anonymous bStats metrics, and Paper `plugin.yml` `libraries:` resolution (`HikariCP:5.1.0`, `mysql-connector-j:8.4.0`).

### Step-by-Step Installation:
1. Download the latest `MinionX-1.0.4.jar` build.
2. Drop the jar file into your server's `plugins/` folder.
3. Start or restart your server.
4. MinionX will automatically generate its configuration folder: `plugins/MinionX/`.

---

## 2. Quick Start Deployment

Giving and placing minions in MinionX requires zero complex commands:

### Giving a Minion:
```bash
/minion give <player> <type> [tier]
```
*Example:* `/minion give Steve diamond 11` (Gives a Tier XI Diamond Minion).

### Deploying the Minion:
1. Place the minion head item on any solid block in the world.
2. The minion spawns with working animations, billboard text display holograms, and commences its cycle:
   * **Generation & Harvest:** Places, plants, or spawns target resources within its working area, then harvests them into inventory.
   * **Full Mechanics:** Detailed in Section 3 below.
3. Right-click the minion at any time to open its 54-slot interactive control GUI.

---

## 3. Minion Work Cycles & Mechanics

All minions in MinionX operate on a predictable, two-phase work cycle within a designated working radius:

1. **Two-Phase Action Cycle**:
   * **Generation Phase:** Depending on minion archetype, the minion places its target block (Mining), plants a crop (Farming), places a sapling/tree (Foraging), or spawns its target mob entity (Combat & Animal Husbandry) within its working area.
   * **Harvest Phase:** The minion harvests fully generated targets (breaking ores, harvesting mature crops, felling logs, or slaying mobs), depositing the resulting items into its internal storage.

2. **Working Radius & Area Boundaries**:
   * Base minions work within a default 5×5 area centered on their placement location.
   * Equipping Minion Expander upgrades increases the working area to 7×7 (+1 expander) or 9×9 (+2 expanders).

3. **Target Scanning & Status Feedback**:
   * Minions actively scan their designated working boundary before executing a harvest.
   * If all spawned mobs or harvestable blocks wander or are placed outside the boundary, the minion pauses and displays a status indicating it is waiting for targets within range.
   * Entities outside the working area remain tracked to prevent accidental over-spawning.

4. **Entity Safety & Environmental Protection**:
   * Mobs spawned by combat minions are protected from daylight fire through event interception, allowing them to remain active in open-air daylight.
   * When players slay minion-spawned mobs or mine minion-placed blocks manually, standard vanilla drops and experience are granted naturally.
   * Picking up a minion safely leaves any active placed blocks or spawned mobs in the world for players to handle.

5. **Storage, Compaction & Overflow**:
   * Collected resources fill internal inventory slots first, then overflow into linked external storage chests.
   * If equipped with a Super Compactor 3000, items are automatically compacted into condensed or enchanted forms.
   * Once all available storage is saturated, the minion enters a `Full` state unless equipped with an automated shipping hopper to sell overflow directly into the server economy.

---

## 4. Modular Configuration Architecture

To keep settings tidy and avoid monolithic configuration files, MinionX splits its settings into dedicated files:

```
plugins/MinionX/
├── config.yml        # General server settings, feature toggles, metrics & hooks
├── tiers.yml         # Global action delays, storage slots & upgrade costs per tier
├── minions.yml       # All 37 built-in defaults + custom minions, caps & multi-drops
├── minion_heads.yml  # Tier-by-tier custom head textures for built-in minion families
├── fuels.yml         # Temporary and permanent fuel items, speed buffs & burn times
├── upgrades.yml      # Accessories, auto-smelters, compactors, spreading & hoppers
├── skins.yml         # Cosmetic minion skins, armor presets/dyes & held tools (55 skins)
├── storages.yml      # External storage chest definitions & capacities
├── prices.yml        # Base NPC item prices & default-price fallback for hoppers
├── recipes.yml       # Compactor and Super Compactor 3000 compression recipes
└── messages.yml      # Broadcasts, action messages, prefix & minion chat dialogues
```

### `config.yml` Core Settings:
```yaml
settings:
  # If true, temporary burning fuel is destroyed upon removal
  destroy-temporary-fuel-on-removal: true
  # Geyser / Bedrock touch-friendly pagination
  geyser-touch-friendly: true
  # Ticking frequency (1 = every tick; bounded 2.0ms generational queue scheduler)
  tick-interval: 1
  # Asynchronous atomic disk save interval in ticks (6000 ticks = 5 minutes)
  auto-save-interval: 6000
  # Default maximum minions placed per player (-1 for unlimited)
  max-minions-per-player: 5
  # Offline simulation cap in hours (168 = 7 days; -1 for unlimited)
  max-offline-hours: 168
  # Max working area expansion radius (4 = 9x9 max)
  max-working-radius: 4
  # Holograms & visuals
  enable-animations: true
  enable-sounds: true
  enable-particles: true

metrics:
  # Official bStats integration (Plugin ID: 35617)
  enabled: true

storage:
  type: YAML # Supported: YAML (default), SQLITE, MYSQL
  # NOTE: MySQL is for persistent relational storage on a single server instance.
  # Multiple servers must use separate, isolated database schemas. Cross-server
  # proxy synchronization is not supported.
  #
  # v1.0.4 SQLite & MySQL Hardening:
  # - SQLite honors storage.sqlite.file (with data/<file> fallback) and applies
  #   PRAGMA journal_mode=WAL, synchronous=NORMAL, and busy_timeout=5000.
  # - HikariCP pooling options: maximum-pool-size, minimum-idle,
  #   connection-timeout-ms, and use-ssl (plus UTF-8 & allowPublicKeyRetrieval).
  # - Schema v4 persists minion_player_limits (auto-importing legacy
  #   data/player_limits.yml if empty) and minion_pending_storage_purges.
```

---

## 5. In-Game Creator Studios

MinionX features full-fledged in-game visual GUIs for designing, customizing, and deploying plugin content without touching YAML files.

### Minion Creator Studio
* **Command:** `/minion create`
* **Features:**
  * Define Minion ID and formatted display name.
  * Select archetype: `MINER`, `FORAGING`, `FARMING`, or `COMBAT`.
  * Set primary block/ore, crop, log, or mob (**Slot 10** — accepts vanilla Spawn Eggs on cursor or MythicMobs IDs via prompt).
  * **Slot 12 (Exact Primary Drop):** Pick up any item onto your cursor to capture an exact clone (preserving custom lore, display name, and CustomModelData).
  * **Slot 13 (Secondary Drop):** Optional second drop with custom probability percentage.
  * **Slot 15 (Skull Texture & Grouped Tier Heads):** Enter Base64/username, drop a head, or Shift-Click to browse grouped families and copy 12 tier skins in one click.
  * **Slot 24 (Hand Tool / Weapon):** Pick up any item onto your cursor to equip it directly into the minion's hand, or click with an empty cursor to cycle through standard tools and weapons.
  * **Slot 34 (Max Tier Cap):** Adjust individual maximum tier limit (`1` to `54`; renders cleanly on `1.21.4+` via `item_model`).
  * **Per-Tier Visual Styles Toggle (Slot 25):** Customize head textures, armor materials, leather dye colors, and held items individually for each tier.
  * Integrate custom MythicMobs internal IDs for combat minions.

### Upgrade & Hopper Creator Studio
* **Command:** `/minion create upgrade` (or click **Slot 25** directly inside `/minionx`)
* **Features:**
  * Configure upgrade ID, display name, CMD tuner (`Slot 6`), and preset cloning (`Slot 8`).
  * Configure composite multi-behavior upgrades (auto-smelter, compactor/super compactor, speed buff, area expander, paginated item spreading) or standalone automated shipping hoppers with mutual-exclusivity validation.
  * Live test item delivery and direct atomic persistence to `upgrades.yml`.

### Fuel Creator Studio
* **Command:** `/minion create fuel` (or click **Slot 23** directly inside `/minionx`)
* **Features:**
  * Configure fuel ID and display name via interactive chat prompt.
  * Select fuel material (Blaze Powder, Lava Bucket, Charcoal, Dragon Breath, etc.).
  * Adjust speed multipliers with 5% and 10% step controls.
  * Toggle **Permanent** (never expires) vs **Temporary** (burns down).
  * Cycle duration presets: `30m`, `1h`, `2h`, `6h`, `12h`, `1d`, `3d`, `7d`.
  * Toggle enchantment glint (`glow: true/false`).
  * Live interactive item preview with instant test copy delivery.
  * Direct atomic persistence to `fuels.yml`.

### Tier Creator & Editor Studio
* **Commands:**
  * `/minion tier` — Opens the **Global Tier Studio** (edits default tiers saved to `tiers.yml`, **Slot 21** in `/minionx`).
  * `/minion tier <minion_id>` — Opens the **Per-Minion Tier Studio** (configures individual tiers, speed, capacity, upgrade cost, multi-item requirements, and max tier for that minion saved to `minions.yml`).
* **Features:**
  * Paginated overview of tiers (`I` to `LIV`, up to 54).
  * **Per-Minion Max Tier Controls:** Interactive + and - buttons to adjust the minion's maximum tier cap in real time.
  * Click any tier to adjust action speed delay (down to 0.1s increments).
  * Adjust internal storage slots (`1` to `15`) with automatic max capacity updates.
  * Configure single-item `upgrade-cost` (`Slot 14`) or open the Multi-Item Requirements Editor (`Slot 16`) with live `X/36 inv slots` overflow warnings.
  * Add arbitrary custom tiers beyond Tier XII on the fly.
  * Dual-mode persistence: Global edits write to `tiers.yml`, while per-minion edits write directly to the minion's `tiers:` map in `minions.yml`.

### Skin Creator Studio
* **Command:** `/minion create skin` (or click **Slot 22** directly inside `/minionx`)
* **Features:**
  * Design custom minion skins using player head textures or Base64 skins.
  * Adjust leather armor RGB color tints, metallic presets, and held weapons.
  * Saves directly to `skins.yml`.

### Storage Creator Studio
* **Command:** `/minion create storage` (or click **Slot 30** directly inside `/minionx`)
* **Features:**
  * Create custom Minion Storage chest expansions from 1 to 27 slots.
  * Visual symmetrical slot preview centered around Slot 13.
  * Saves directly to `storages.yml`.

---

## 6. Per-Minion Tier Customization & Per-Tier Visual Styles

Different minions can have different maximum tier caps, individual speeds, storage capacities, upgrade costs, and visual styles per tier.
* Standard Ore Minions: Progress up to **Tier XII** using global defaults.
* Specialized Resource Minions: Can be capped at **Tier V** or **Tier X**.
* Each tier for a specific minion can override `action-delay`, `storage-slots`, and `upgrade-cost`. Any tier not explicitly overridden automatically falls back to global settings in `tiers.yml`.
* **Per-Tier Visual Styles (`tier-styles:`)**: Give each tier a unique head texture (Base64 or player name), armor material, leather dye color, and held tool or block as the minion levels up.

### Configuration in `minions.yml`:
```yaml
minions:
  spider_example:
    display-name: "&cSpider Hunter Minion"
    archetype: COMBAT
    target-mob: SPIDER
    held-tool: IRON_SWORD
    max-tier: 5  # <-- Minion cannot be upgraded past Tier V!
    drops:
      - material: STRING
        amount: 2
        chance: 1.0
      - material: SPIDER_EYE
        amount: 1
        chance: 0.5
        display-name: "&cFresh Spider Eye"
        custom-model-data: 1001
        glow: true
        pdc-key: "minionx:drop"
        pdc-value: "fresh_spider_eye"
    tiers:
      1:
        action-delay: 26.0
        storage-slots: 2
        upgrade-cost: 64
        upgrade-requirements:
          - item: STRING
            amount: 64
          - item: SPIDER_EYE
            amount: 8
      2:
        action-delay: 23.0
        storage-slots: 3
        upgrade-cost: 128
        upgrade-requirements:
          - item: STRING
            amount: 128
          - item: SPIDER_EYE
            amount: 16
```

When a minion reaches its individual `max-tier`, the Upgrade button inside its GUI dynamically transforms into Bedrock titled `&cMax Tier Reached`.

---

## 7. Super Compactor 3000 & Unified Custom Items Support

Both `minions.yml` (drops) and `recipes.yml` (compression input/output) share the **identical unified custom item schema**. You can define vanilla items, custom RPG items, or third-party hook items (`itemsadder:`, `mmoitems:`, `oraxen:`, `mythicmobs:`) seamlessly.

### Unified Custom Item Schema:
| Key | Type | Description |
|---|---|---|
| `material` / `item` | String | Bukkit Material or hook syntax (e.g. `itemsadder:ruby`, `mmoitems:SWORD_KATANA`) |
| `amount` / `input-amount` | Integer | Quantity of items |
| `chance` | Double | Drop probability from `0.0` to `1.0` (minion drops only) |
| `display-name` | String | Formatted item title with color codes (`&6`, `&c`, etc.) |
| `custom-model-data` | Integer | CustomModelData integer for Resource Packs |
| `lore` | List<String> | Multiline lore strings |
| `glow` / `enchanted` | Boolean | Adds subtle enchantment glow |
| `pdc-key` | String | PersistentDataContainer namespace key (e.g. `minionx:drop`) |
| `pdc-value` | String | PersistentDataContainer value for strict RPG verification |

### Configuration Example in `recipes.yml`:
```yaml
compression-recipes:
  # Vanilla recipe
  enchanted_diamond:
    input:
      material: DIAMOND
      amount: 160
    output:
      material: DIAMOND
      amount: 1
      display-name: "&9Enchanted Diamond"
      glow: true

  # Custom RPG Item recipe
  enchanted_ruby:
    input:
      material: REDSTONE
      amount: 160
      display-name: "&cRaw Ruby"
      custom-model-data: 1001
      pdc-key: "minionx:item_id"
      pdc-value: "raw_ruby"
    output:
      material: REDSTONE_BLOCK
      amount: 1
      display-name: "&c&lEnchanted Ruby Block"
      custom-model-data: 1002
      glow: true
      pdc-key: "minionx:item_id"
      pdc-value: "enchanted_ruby"
```

### Anti-Swallowing Strict Isolation:
The Super Compactor algorithm verifies custom item properties strictly:
* Vanilla recipes require **unmodified** items. An item with CustomModelData, custom display name, or custom PDC tags will **never** be swallowed by a vanilla recipe.
* Custom recipes require exact matching on configured metadata (CustomModelData, display name, and PDC tags), ensuring zero item loss or accidental conversion.


---

## 8. Multi-Drop Engine with Chance Percentages

Minions can produce multiple distinct drop items simultaneously, each with an independent chance percentage:

```yaml
minions:
  blaze_boss_minion:
    display-name: "&6Inferno Minion"
    archetype: COMBAT
    drops:
      - material: BLAZE_ROD
        amount: 1
        chance: 1.0    # Guaranteed drop (100%)
      - material: MAGMA_CREAM
        amount: 1
        chance: 0.5    # 50% probability
      - material: FIRE_CHARGE
        amount: 2
        chance: 0.15   # Rare 15% bonus drop
```

---

## 9. Operator Control Center (`/minionx`)

The Operator Control Center provides administrators with a symmetric 54-slot control panel:

* **Slot 4 (Server Overview):** Displays live active minion counts, registered definition totals (Minions, Skins, Fuels, Upgrades, Storages), and Quarantine status.
* **Row 1 Catalogs (`Slots 10, 11, 13, 15, 16`):**
  * **Slot 10:** Minions Catalog (browse all 37 defaults + custom minions)
  * **Slot 11:** Fuel Supplies Catalog
  * **Slot 13:** Upgrades & Accessories Catalog
  * **Slot 15:** Minion Storages Catalog
  * **Slot 16:** Minion Skins Catalog (`55` skins)
* **Row 2 Studios (`Slots 19, 21, 22, 23, 25`):**
  * **Slot 19:** Minion Creator Studio (`/minion create`)
  * **Slot 21:** Tier Studio (`/minion tier`)
  * **Slot 22:** Custom Skin Creator Studio (`/minion create skin`)
  * **Slot 23:** Fuel Studio (`/minion create fuel`)
  * **Slot 25:** Upgrade Studio (`/minion create upgrade`)
* **Row 3 Tools (`Slots 30, 32`):**
  * **Slot 30:** Storage Creator Studio (`/minion create storage`)
  * **Slot 32:** Admin Starter Kits
* **Row 5 Admin Controls (`Slots 45, 47, 49, 53`):**
  * **Slot 45:** Close menu
  * **Slot 47:** Reload Plugin (hot-reload configs and registries)
  * **Slot 49:** Emergency Quarantine Mode Toggle
  * **Slot 53:** Purge All Active Minions TNT (**requires Shift-Click** to prevent accidental purges)

---

## 10. Anti-Theft Security & Emergency Quarantine Mode

MinionX implements layered protection against griefing, duplication, entity tampering, and crash exploits:

### Security & Durability Highlights:
* **Piston, Dispenser & Equipment Tamper Locks:** Blocks pistons from shifting minion armor stands (`BlockPistonExtendEvent` / `BlockPistonRetractEvent`), blocks Dispensers from equipping armor/skulls/pumpkins/shields (`BlockDispenseArmorEvent`), blocks direct manual armor-stand equipment swaps (`PlayerArmorStandManipulateEvent`), and applies native Paper `ArmorStand` equipment/movement locks (`setCanMove(false)`).
* **Co-op Anti-Theft Security:** Island team members can open minion menus and collect items, but cannot pick up minions or break linked storage chests owned by other teammates unless `allow-team-break-storage` or `security.allow-team-pickup` is explicitly enabled in `config.yml`.
* **Runtime Auto-Quarantine & Auto-Recovery:** Consecutive storage write failures (`AUTO_QUARANTINE_FAILURE_THRESHOLD = 3`) engage a runtime quarantine circuit breaker without mutating `config.yml`. Optional `settings.quarantine-auto-recovery` periodically pings storage, flushes queued pending mutations, and lifts runtime quarantine automatically once SQL/disk health recovers.
* **Backups & Live Migration:** `/minion backup` runs SQLite `VACUUM INTO` or YAML directory backups (MySQL logs a safety guard warning in favor of `mysqldump`). `/minion migrate <yaml|sqlite|mysql> confirm` migrates placed minions, tombstones, pending storage purges, and player limits across backends.
* **Thread-Safe Data Operations:** All inventory modifications and database flushes are fully synchronized and thread-safe, preventing transaction race conditions and menu click-spamming exploits.
* **Atomic Disk Serialization:** Minion states are written to temporary files and atomically moved to destination paths, guaranteeing zero corrupted or truncated files if a server crashes mid-write.
* **Safe Pickups & Pending Claim Queue (`/minion claim`):**
  * Minion pickups are executed in a safe, multi-phase sequence: minion items, upgrades, fuel, and experience are secured before the minion entity is removed from the world.
  * If a player's inventory fills up during pickup, the uncollected items and experience are held in a pending claim queue. Players can recover them at any time with `/minion claim`.
* **Crash-Proof Ledger & Recovery (`/minion recover`):**
  * If a server restarts or crashes unexpectedly mid-pickup or during an economy payout, the operation is safely recorded and quarantined across reboots to prevent item loss or duplication.
  * Administrators can inspect, deliver, or audit pending operations at any time using `/minion recover`.
* **Automated Shipping Protection:**
  * Payout calculations protect against mathematical overflow, and coin deposits are safely handled without balance corruption.
* **Emergency Quarantine Mode (`/minion quarantine on`):**
  * Immediately freezes all minion item collections, breaking/pickups, and placements across the entire server.
  * Allows administrators to perform maintenance or investigate issues safely without kicking players or stopping the server.
  * Running `/minion quarantine off` instantly restores normal minion operations.

---

## 11. Plugin Integrations & Protection Hooks

MinionX provides native integration with major Minecraft plugins, handling claims, custom items, economy, and progression systems out-of-the-box.

### 1. MythicMobs Integration Guide
MinionX allows combat minions to spawn and harvest custom MythicMobs instead of vanilla mobs:

* **Configuration in `minions.yml`**:
  Set `target-mob` to any valid MythicMobs internal ID:
  ```yaml
  minions:
    skeletal_knight_minion:
      display-name: "&6Skeletal Knight Minion"
      archetype: COMBAT
      target-mob: "SkeletalKnight" # Your MythicMobs internal ID
      skull-texture: "eyJ0ZXh0dXJlcyI6..."
      held-tool: "DIAMOND_SWORD"
      drops:
        - material: "BONE"
          amount: 2
          chance: 1.0
        - item: "mmoitems:SWORD:BONE_DAGGER" # Optional custom item drop
          amount: 1
          chance: 0.15
  ```
* **In-Game Creation (`/minion create`)**:
  1. Open `/minion create` and select the `COMBAT` archetype (Slot 4).
  2. Click **Slot 10** (`Target Mob`) with a Spawn Egg or follow the chat prompt to enter your MythicMob ID (e.g., `SkeletalKnight`).
  3. Pick up any item onto your cursor and place it in Slot 12 (Drop Table) or Slot 24 (Held Tool/Weapon) to set equipment and drops.
* **Mob Management & Spawning**:
  * MinionX automatically checks if MythicMobs is enabled and calls `MythicBukkit.get().getMobManager().spawnMob()`.
  * The spawned entity is tagged with `minion_spawned_mob` and `minion_owner_id` in its PersistentDataContainer, preventing it from despawning (`setRemoveWhenFarAway(false)`).
  * Minions slay mobs within their 5×5 working area and award the configured drops into minion storage.
  * If a player slays a minion-spawned mob manually with weapons, MythicMobs handles player damage and grants standard loot and experience.

### 2. SuperiorSkyblock2 & Island Protection (BentoBox)
MinionX includes dedicated handling for skyblock island networks:

* **Island Claim Protection**:
  * Minions can only be placed within the boundary of an island where the player is a member or has build permission.
  * Verifies island permissions via `SuperiorSkyblockAPI.getPlayer(player).getIsland()` or BentoBox `IslandsManager.getIslandAt(location)`.
* **Automatic Island Collections**:
  * When players collect harvested items from a minion (via "Collect All" or by clicking individual slots), MinionX automatically forwards the progress directly to the island's collection using `island.handleBlockBreak(material, amount)`.
  * No external commands, bridges, or custom scripts are required.
* **Co-op Anti-Theft Protection**:
  * Co-op teammates can open minion dashboards and collect resources by default (`security.access-mode: TEAM_ACCESS`).
  * To prevent co-op griefing, minion pickup is strictly locked to the original owner who placed it (`security.allow-team-pickup: false`).
  * Linked minion storage chests are protected from being broken by team members (`settings.allow-team-break-storage: false`).
* **Island Limits**:
  * Placement caps can be assigned per player or island group using permissions: `minionx.limit.<number>` or `/minion limit set <player> <amount>`.

### 3. Custom Item Plugins (ItemsAdder, MMOItems, Oraxen, EcoItems, Nexo)
MinionX bridges custom RPG items across drop tables, compression recipes, and hand equipment:

* **Item Identifier Formats**:
  * `itemsadder:<namespace>:<id>` or `itemsadder:<id>` (e.g. `itemsadder:ruby`, `itemsadder:custom_crops:tomato`)
  * `mmoitems:<TYPE>:<ID>` (e.g. `mmoitems:SWORD:FIRE_KATANA`)
  * `oraxen:<id>` (e.g. `oraxen:silver_ingot`)
  * `ecoitems:<id>` (e.g. `ecoitems:enchanted_iron`)
  * `nexo:<id>` (e.g. `nexo:mythril_ore`)
  * Vanilla materials (e.g. `DIAMOND`)
* **Direct In-Game Cloning**:
  * In the Creator Studios (`/minion create`), pick up any item onto your cursor and click Slot 12 (Drop) or Slot 24 (Held Tool).
  * MinionX copies all CustomModelData, display names, hex lore, and PersistentDataContainer tags directly without requiring manual YAML entry.
* **Super Compactor Support (`recipes.yml`)**:
  * Define custom compression recipes that turn raw custom items into compacted custom items.
  * Strict metadata isolation ensures vanilla compression recipes never accidentally consume items with custom names or CustomModelData.

### 4. Economy Integrations (Vault & RoyaleEconomy)
* Automated Shipping Hoppers sell overflow items when minion storage fills up.
* **Budget Hopper**: Sells excess items at 50% of base price.
* **Enchanted Hopper**: Sells excess items at 90% of base price.
* Base item prices are configured in `prices.yml`. Earned coins accumulate in the hopper slot and deposit directly into the player's balance via Vault upon collection.

### 5. RPG Skill Integrations (AuraSkills, EcoSkills & mcMMO)
* When players claim resources from a minion, skill experience is awarded directly to their RPG profile.
* Configurable in `config.yml` under `skill-rewards`:
  ```yaml
  skill-rewards:
    cobblestone:
      skill: "mining"
      xp-per-item: 1.0
    wheat:
      skill: "farming"
      xp-per-item: 2.0
    zombie:
      skill: "combat"
      xp-per-item: 3.5
  ```

### 6. Land Protection Integrations (WorldGuard, GriefPrevention, Towny, Lands)
MinionX checks protection rules before allowing players to place or access minions:
* **WorldGuard**: Checks build and block placement permissions.
* **GriefPrevention**: Checks claim ownership and trust level (`allowBuild` for placement, `allowContainers` for GUI access).
* **Towny**: Verifies resident plot build permissions via `TownyAPI`.
* **Lands**: Checks land area flags via `LandsIntegration` (`canBuild` and `canAccess`).

### 7. Bedrock Edition (GeyserMC & Floodgate)
* Automatically detects Bedrock players and adapts menu navigation with symmetrical, touch-friendly slot layouts for mobile and console players.

### 8. Placeholders (PlaceholderAPI & Config Tokens)

#### A. Global PlaceholderAPI Placeholders (`%minionx_...%`)
When **PlaceholderAPI** is installed, MinionX registers the `minionx` expansion for use across external plugins (TAB, scoreboards, chat, DeluxeMenus, holograms):

| Placeholder | Output | Notes |
|---|---|---|
| `%minionx_placed%` | Integer | Minions currently placed by the player |
| `%minionx_limit%` | Integer or `Unlimited` | Effective placement cap (base + bonus, or `Unlimited` with bypass) |
| `%minionx_available%` | Integer or `Unlimited` | Remaining available minion slots |
| `%minionx_bonus%` | Integer | Bonus minion slots assigned to the player |
| `%minionx_quarantine_status%` | `&cQUARANTINED` / `&aNORMAL` | Global Quarantine state (resolves with or without a player) |
| `%minionx_is_quarantined%` | `true` / `false` | Boolean Quarantine state (alias: `%minionx_quarantined%`) |

> **Scope Note:** Internal MinionX placeholders such as `%delay%`, `%harvested%`, `%minion_storage_used%`, or `{amount * 1.5}` are contextual to a specific minion or collection event and are only resolved inside MinionX configuration files (`config.yml` and `messages.yml`), not globally via PlaceholderAPI.

#### B. Internal Config Placeholders (`config.yml` & `messages.yml`)
* **`collection-commands` (`config.yml`)**:
  * **Player & Limits**: `%player%`, `%player_uuid%`, `%minions_placed%` / `%minionx_placed%`, `%minions_limit%` / `%minionx_limit%`, `%minions_available%` / `%minionx_available%`, `%minions_bonus%` / `%minionx_bonus%`
  * **Quarantine**: `%minions_quarantine_status%`, `%minion_is_quarantined%`
  * **Collection & Math**: `%amount%`, `%item%`, `%item_material%`, `{expression}` *(e.g. `{amount * 1.5}`)*, plus external PlaceholderAPI tags
  * **Minion Details & Location**: `%minion_type%`, `%minion_type_id%`, `%tier%`, `%tier_roman%`, `%minion_tier%`, `%minion_tier_roman%`, `%total_harvested%`, `%stored%`, `%max_capacity%`, `%x%`, `%y%`, `%z%`, `%world%`
  * **Linked Storage**: `%minion_has_storage%`, `%minion_storage_name%`, `%minion_storage_used%`, `%minion_storage_capacity%`, `%minion_storage_full%`
* **Hologram & Dialogue (`config.yml` & `messages.yml`)**:
  * `nametags.format`: `%tier%`, `%tier_roman%`, `%minion_name%`, `%status%`, `%total%`
  * `dialogues.format`: `%message%`
* **GUI & Item Lore (`config.yml`)**:
  * `gui.head-lore` *(Slot 4)*: `%tier%`, `%tier_roman%`, `%minion_tier%`, `%minion_tier_roman%`, `%delay%`, `%harvested%`, `%stored%`, `%capacity%`, `%status%`
  * `gui.upgrade-equipped-lore`: `%name%`, `%id%`
  * `gui.shipping-equipped-lore`: `%name%`, `%id%`, `%ratio%`, `%coins%`
  * `item-lore.minion-item`: `%type%`, `%tier%`, `%tier_roman%`, `%delay%`, `%capacity%`, `%slots%`, `%harvested%`
  * `item-lore.storage-item`: `%capacity%`
* **Chat Messages (`messages.yml` / `config.yml`)**:
  * `placed`: `%minion%`
  * `picked-up`: `%minion%`, `%type%`
  * `upgraded`: `%minion%`, `%tier%` *(Roman numeral)*
  * `max-tier`: `%tier%` *(Roman numeral)*
  * `not-enough-items`: `%cost%`, `%material%`, `%tier%` *(Roman numeral)*
  * `collected`: `%amount%`, `%xp%`
  * `fuel-extended`: `%amount%`, `%fuel%`, `%time%`
  * `fuel-burned-out` / `fuel-removed`: `%fuel%`
  * `minion-limit-reached`: `%limit%`
  * `cannot-pickup-coop` / `cannot-break-chest`: `%owner%`

---

## 12. Complete Commands & Permissions Reference

| Command | Permission | Description |
|---|---|---|
| `/minion create [minion\|upgrade\|fuel\|skin\|storage]` | `minionx.admin` | Opens the designated in-game creator studio |
| `/minion tier [id]` | `minionx.admin` | Opens the Global or Per-Minion Tier Studio |
| `/minion give <player> <type> [tier]` | `minionx.admin` | Gives a minion head item (Tiers I–XII) |
| `/minion give <player> <fuel_id>` | `minionx.admin` | Gives a configured fuel item |
| `/minion give <player> <upgrade_id>` | `minionx.admin` | Gives a configured upgrade or hopper item |
| `/minion give <player> skin <skin_id>` | `minionx.admin` | Gives a cosmetic minion skin item |
| `/minion give <player> storage <storage_id>` | `minionx.admin` | Gives a minion storage expansion chest |
| `/minion limit <check\|add\|remove\|set>` | `minionx.admin` | Manages player minion placement limits |
| `/minion quarantine [on\|off\|status]` | `minionx.admin` | Controls emergency server-wide quarantine mode |
| `/minion list` | `minionx.use` | Lists player's placed minions and locations |
| `/minion killall` | `minionx.admin` | Purges all placed minions and holograms |
| `/minionx` | `minionx.admin` | Opens the interactive MinionX Operator Hub (Aliases: `/minion op`, `/minionsx`, `/mxop`) |
| `/minion claim` | `minionx.use` | Safely recovers verified escrow items and stored XP; blocks ambiguous operations |
| `/minion recover list` | `minionx.admin` | Lists all pending, quarantined, or ambiguous operations in the escrow ledger |
| `/minion recover resolve <opId> complete [reason]` | `minionx.admin` | Clears operation from escrow ledger with an audit entry |
| `/minion recover resolve <opId> deliver [reason]` | `minionx.admin` | Delivers verified escrow items and safe XP (strictly rejects ambiguous operations to prevent duplication) |
| `/minion recover resolve <opId> deliver-force-all [reason]` | `minionx.admin` | Force-delivers items from an ambiguous operation (withholding unresolved XP in ledger until audited) |
| `/minion recover resolve <opId> deliver-force-all-with-xp [reason]` | `minionx.admin` | Explicit administrative override to deliver both items and stored XP after manual log verification |
| `/minion reload` | `minionx.admin` | Hot-reloads all YAML configurations, registries, quarantine state, and loaded visuals |
| `/minion backup` | `minionx.admin` | Creates an on-demand SQLite (`VACUUM INTO`) or YAML backup |
| `/minion migrate <yaml|sqlite|mysql> confirm` | `minionx.admin` | Migrates storage snapshots, tombstones, purges, and limits to another backend |

### Permissions Matrix:
* `minionx.admin` — Full administrative control over all MinionX commands, studios, and `/minionx` (Default: `op`).
* `minionx.use` — Standard player access to place, interact with, claim from, and view minion lists (Default: `true`).
* `minionx.place` — Fallback permission allowing placing minions when `minionx.use` is absent (Default: `true`).
* `minionx.storage` — Allows opening and accessing linked minion storage chests (Default: `true`).
* `minionx.bypass.limit` — Bypasses maximum placed minions per player cap (Default: `op`).
* `minionx.limit.<number>` — Sets custom max placed minions limit (e.g., `minionx.limit.10`).
* `minionx.bypass.protection` — Bypasses claim/island protection checks when placing or managing minions (Default: `op`).
* `minionx.offline.unlimited` — Bypasses `settings.max-offline-hours` offline simulation cap (Default: `op`).
* `minionx.admin.bypass` — Allows interacting with and releasing quarantined minion instances (Default: `op`).
* `minionx.quarantine.bypass` — Allows bypassing quarantine protections alongside `minionx.admin` / `minionx.admin.bypass` (Default: `op`).

---

## 13. Administrator FAQ & Troubleshooting

**Q: Can I cap a custom minion at Tier V without affecting other 12-tier minions?**  
A: Yes! Simply add `max-tier: 5` under that minion in `minions.yml`, or adjust Slot 34 inside the In-Game Minion Creator Studio (`/minion create`).

**Q: Do custom fuels persist across server restarts?**  
A: Yes. All fuels designed in the Fuel Creator Studio (`/minion create fuel`) are saved directly to `fuels.yml`.

**Q: Will Super Compactor accidentally destroy rare custom items?**  
A: No. MinionX features strict anti-swallowing isolation. Vanilla recipes will never consume items with custom display names or CustomModelData.

**Q: How does offline production work?**  
A: When a chunk unloads or the server restarts, minion calculations pause. Upon chunk reload or player interaction, MinionX computes elapsed downtime cycle-by-cycle across fuel boundaries, calculates exact item production, executes Super Compaction batches, and updates minion storage without ticking entities.

---

## 14. Developer API & Events Guide

MinionX provides a Java API and Bukkit event pipeline for third-party plugin integration.

### Maven Dependency:
Add `MinionX.jar` as a provided dependency in your build tool:

```xml
<dependency>
    <groupId>com.minionx</groupId>
    <artifactId>MinionX</artifactId>
    <version>1.0.4</version>
    <scope>provided</scope>
</dependency>
```

In your `plugin.yml`:
```yaml
depend: [MinionX]
# or softdepend: [MinionX]
```

### Static API Methods (`MinionXAPI`):
The `com.minionx.api.MinionXAPI` class provides static methods for querying and controlling minions:

```java
import com.minionx.api.MinionXAPI;
import com.minionx.core.Minion;

// Query a placed minion by world location
Minion minion = MinionXAPI.getMinionAt(location);

// Query all active minions owned by a player
List<Minion> playerMinions = MinionXAPI.getMinionsByOwner(player.getUniqueId());

// Query placed minion counts and limits
int placedCount = MinionXAPI.getPlacedCount(player.getUniqueId());
int limit = MinionXAPI.getEffectiveLimit(player);
int availableSlots = MinionXAPI.getAvailableSlots(player);

// Give a minion head item directly to a player
boolean success = MinionXAPI.giveMinion(player, "diamond", 11);

// Register custom definitions dynamically
MinionXAPI.registerCustomMinion(customMinionDef);
MinionXAPI.registerCustomFuel(customFuel);
MinionXAPI.registerCustomUpgrade(customUpgrade);
```

### Bukkit Event Pipeline (`com.minionx.api.event`):
MinionX fires standard Bukkit events that can be listened to or cancelled:

| Event | Cancellable | Description |
|---|---|---|
| `MinionPlaceEvent` | Yes | Fired when a player attempts to place a minion in the world. |
| `MinionPickupEvent` | Yes | Fired when a player attempts to pick up a placed minion. |
| `MinionHarvestEvent` | Yes | Fired when a minion harvests a block, crop, or mob entity. |
| `MinionUpgradeEvent` | Yes | Fired when a minion is upgraded to a higher tier. |
| `MinionStorageLinkEvent` | Yes | Fired when an external minion storage chest is placed and linked. |
| `MinionCollectionEvent` | No | Fired when a player collects resources from minion storage or linked chests. |
| `MinionFuelConsumeEvent` | No | Fired when temporary fuel burns or is consumed. |
| `MinionQuarantineEvent` | No | Fired when emergency quarantine mode is toggled on or off. |

### Example Event Listener:
```java
import com.minionx.api.event.MinionPlaceEvent;
import com.minionx.api.event.MinionHarvestEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class CustomMinionListener implements Listener {

    @EventHandler
    public void onMinionPlace(MinionPlaceEvent event) {
        // Prevent placement in special worlds or regions
        if (event.getLocation().getWorld().getName().equalsIgnoreCase("spawn")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("Minions cannot be placed in the spawn world!");
        }
    }

    @EventHandler
    public void onMinionHarvest(MinionHarvestEvent event) {
        // Custom logging or triggering custom rewards
        Minion minion = event.getMinion();
        // event.getHarvestedItems() contains the items rolled for this cycle
    }
}
```

---
*MinionX — Designed and maintained by AbhinavVanama.*
