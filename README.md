<div align="center">

# MinionX
### Autonomous Minions Plugin for Minecraft Paper / Purpur 1.20.4 – 1.21+
**An Autonomous SkyBlock-Inspired Resource Minions Engine**

[![Paper](https://img.shields.io/badge/Platform-Paper%20%7C%20Purpur%20%7C%20Pufferfish-00a8ff?style=for-the-badge&logo=curseforge)](https://papermc.io)
[![Minecraft Version](https://img.shields.io/badge/Minecraft-1.20.4%20%E2%80%93%201.21+-brightgreen?style=for-the-badge&logo=minecraft)](https://www.minecraft.net)
[![Java Version](https://img.shields.io/badge/Java-17%2B%20(17%20%2F%2021%20LTS)-orange?style=for-the-badge&logo=openjdk)](https://adoptium.net)
[![Status](https://img.shields.io/badge/Release-v1.0.5-blueviolet?style=for-the-badge)](https://builtbybit.com/resources/minionx-a-minion-for-every-grind.133285/updates)

[Explore Full Wiki](docs/WIKI.md) • [BuiltByBit Store](https://builtbybit.com/resources/minionx-a-minion-for-every-grind.133285/) • [Discord Support](https://discord.gg/b8VeXPQmSQ)

</div>

---

## About MinionX

Whether you are running a **SkyBlock network**, **Prison server**, **Survival SMP**, or **RPG realm**, automated minions provide passive resource generation for your players. 

Built on **Java 17+** (Java 17 & 21 LTS; Java 21 required for MC 1.20.5+) and designed specifically for **Paper, Purpur, and Pufferfish (1.20.4 – 1.21+)**, MinionX combines interactive graphical dashboards, in-game creator menus, offline catch-up calculations, and support for custom items and economy integrations.

---

## Key Features

| Feature | Description |
|---|---|
| **37 Built-in Minions + 3 Examples** | Mining, Farming, Foraging, and Combat archetypes (`minions.yml` customizable) with animations. |
| **Automated Work Cycles** | Minions place, grow, or spawn targets within their working area, then harvest resources into storage. |
| **Per-Tier Visual Styles & Grouped Heads** | Assign unique custom heads (Base64 texture, URL, or player name) per tier, or copy a built-in 12-tier family progression in one click. |
| **6 In-Game Visual Studios** | Create and edit Minions, Upgrades/Hoppers, Fuels, Tiers, Skins, and Storages visually in-game. |
| **Per-Minion & Multi-Item Tiers** | Configure independent Max Tiers, upgrade speeds, capacities, and multi-item crafting requirements with 36-slot inventory warnings. |
| **Offline Production Simulation** | Calculates offline downtime production cycle-by-cycle without loading or ticking entities. |
| **Custom Item Framework Support** | Works with **ItemsAdder**, **MMOItems**, **Oraxen**, **EcoItems**, **Nexo**, and custom PDC/CustomModelData items. |
| **Item Compaction (Super Compactor)** | Auto-condenses raw items into enchanted tiers (`recipes.yml`, e.g., Ender Pearls at 20:1) with strict metadata protection. |
| **Tamper Locks, Anti-Theft & Quarantine** | Piston movement blocking, Dispenser/stand equipment locks, co-op protections, escrow recovery, and `/minion quarantine`. |
| **55 Cosmetic Minion Skins** | Customize minion appearance with cosmetic skins, RGB armor dyes, metallic presets, and held accessories. |
| **External Storage Expansions** | Link Small (+3), Medium (+9), Large (+15), or custom chests up to 27 slots. |
| **Automated Hoppers & Economy** | Budget and Enchanted Hoppers sell overflow directly to **Vault** economy balances. |
| **Geyser & Bedrock Compatibility** | Symmetrical, touch-friendly UI layouts optimized for mobile and console players. |

---

## Feature Details

### 1. In-Game Visual Creator Studios (No YAML Required)
MinionX allows server owners and administrators to design, customize, and deploy their minion ecosystem through interactive graphical interfaces:

- **Minion Creator Studio (`/minion create`)**: Configure archetypes, display names, target blocks/crops/logs, mob types (drop a Spawn Egg onto Slot 10 or enter MythicMobs IDs), weapons/tools (Slot 24), drops (Slots 12–13), grouped 12-tier skin copying (Shift-Click Slot 15), and Max Tier Caps (Slot 34).
- **Upgrade & Hopper Creator Studio (`/minion create upgrade`)**: Configure composite multi-behavior upgrades (auto-smelters, compactors, speed catalysts, area expanders, paginated item spreading) or standalone shipping hoppers with CustomModelData tuning and preset cloning.
- **Fuel Creator Studio (`/minion create fuel`)**: Visual speed slider, temporary vs permanent burn toggle, duration presets (`30m` to `7d`), and live test item dispenser.
- **Tier Studio (`/minion tier` & `/minion tier <minion_id>`)**: Paginated Tiers (I–LIV), live action delay & capacity editor, multi-item requirements editor with live `X/36` player inventory slot warnings, and per-minion YAML overrides.
- **Skin Creator Studio (`/minion create skin`)**: Design cosmetic visual skins using Base64 player head textures, RGB armor dyes, and held items.
- **Storage Creator Studio (`/minion create storage`)**: Visually design chest models from 3 to 27 expansion slots.

```
       +-------------------------------------------------------------+
       |                  MinionX Creator Studio                     |
       +-------------------------------------------------------------+
       |  [Archetype]     [Target Block]   [Drop Table]   [Max Tier] |
       |     FARMING          WHEAT           WHEAT+SEED     Tier V  |
       +-------------------------------------------------------------+
       |  [Hand Tool]     [Armor Tint]     [Skull Texture]  [SAVE]   |
       |  DIAMOND_HOE      #FF9900 RGB         Base64        CONFIRM |
       +-------------------------------------------------------------+
```

---

### 2. Flexible Per-Minion Tiers & Max Tier Limits
Every server has unique balance requirements. MinionX allows tuning tier progression per minion:

- **Custom Max Tier Caps**: Cap specific minions at Tier V, Tier X, or Tier XII. When a minion hits its cap, the GUI upgrade button turns into Bedrock with an authentic locked banner.
- **Per-Minion Tier Overrides**: Configure custom speeds, storage slots, and upgrade costs per minion.
- **Automatic Fallback**: Any tier not explicitly customized automatically inherits global defaults from `tiers.yml`.
- **In-Game or Config Driven**: Configure in `minions.yml` or use the interactive `+` / `-` buttons in the Per-Minion Tier Studio (`/minion tier <minion_id>`).

---

### 3. Super Compactor 3000 & Custom Item Support
MinionX includes a compression engine that bridges vanilla items and custom RPG items.

- **Unified Custom Item Schema**: Both minion drops and Super Compactor recipes share the identical schema:
  - `material` / `item` (Vanilla or hooks: `itemsadder:ruby`, `mmoitems:SWORD_KATANA`)
  - `amount` / `input-amount`
  - `chance` (0.0 to 1.0 drop probability)
  - `display-name` with HEX / MiniMessage color codes
  - `custom-model-data` for resource pack integration
  - `pdc-key` & `pdc-value` for persistent data tags
  - `glow` / `enchanted` for subtle enchant glints
- **Metadata Protection**: Vanilla compression recipes strictly reject items with CustomModelData, custom names, or PDC tags. Players will not lose expensive custom items to accidental auto-compression.

---

### 4. Performance & Scalability Architecture
MinionX was built from day one to handle high minion counts on active servers:

- **Non-Ticking Display Entities**: Minion models use small armor stands with Paper-native `setCanTick(false)` and `setCanMove(false)` flags (`MinionVisual.java`), so the server entity tick loop skips minion models.
- **Modern Billboard Text Displays**: Nametags and floating holograms use Paper `TextDisplay` entities with `Billboard.CENTER`. They rotate client-side without sending continuous server packets or causing flicker.
- **Optimized Action Scheduling**: Minion actions are scheduled in smart tick batches, ensuring smooth server performance even with large numbers of active minions.
- **Offline Downtime Simulation**: When chunks unload or players disconnect, minions cease all ticking. When chunks reload, MinionX computes elapsed downtime cycle-by-cycle across fuel boundaries without ticking entities.
- **Durable Persistence & Single-Server Isolation**: Flat-file YAML writes atomically via temporary files, while SQLite (WAL mode) and MySQL/MariaDB backends use `HikariCP` connection pooling (`Schema v4`: minions, inventories, tombstones, escrow journal, player bonus limits, and pending chest purges) with `/minion migrate` and `/minion backup`. Each server instance requires an isolated database schema (cross-server proxy synchronization is not supported).

---

### 5. Anti-Theft Security, Durable Escrow & Emergency Quarantine
Economy exploits and griefing are prevented through layered protections:

- **Co-op Anti-Theft & Tamper Protection**: Co-op island members can open minion menus and collect resources, but cannot pick up other players' minions or break linked storage chests unless permitted (`allow-team-break-storage`). Pistons cannot push minion stands, Dispensers cannot equip armor/pumpkins/shields onto them, and native equipment locks prevent manual armor tampering.
- **Synchronized Transaction Locks**: Inventory collections, upgrades, and hopper transfers use internal lock guards to prevent click-spamming and transaction race conditions.
- **Durable Escrow Journaling**: Minion pickups stage items and XP in a durable pending operations journal (`minion_pending_operations`) before deleting world entities, with `/minion claim` and `/minion recover` reconciliation across crashes.
- **Emergency Quarantine Switch (`/minion quarantine on`)**: Suspect a glitch or exploit? Toggle Quarantine Mode to immediately freeze all placed minion actions and GUI interactions network-wide without needing to kick players or take the server offline.
- **Sanity Audits**: Automatic inventory validation prevents negative item counts or invalid slot placements.

---

### 6. Minion Work Lifecycle & Mechanics
All minions operate on a consistent, predictable work cycle tailored to their archetype:

- **Two-Phase Action Cycle**: Minions alternate between a generation phase and a harvest phase based on their configured action delay.
  - *Mining & Foraging*: Places target ores/stones, or plants `1×1` species-styled custom mini-trees across `8 / 12 / 24` layout spots and fells whole trees cleanly (`4` logs per harvest).
  - *Farming*: Tills protected farmland, plants & matures crops (`wheat`, `carrot`, `potato`, `beetroots`, `pumpkin`/`melon` checkerboard, `7`-water/`18`-cane Sugar Cane, Cactus checkerboard, Cocoa Log pillars, all-light Mushrooms, Nether Wart) before entering steady harvest/replant cycles.
  - *Combat & Animals*: Spawns target entities within the working area, then slays them to harvest drops.
- **Working Radius & Area Boundaries**: Minions operate within a default 5×5 area centered on their placement block. The working area can be expanded to 7×7 or 9×9 using Minion Expander upgrades.
- **Target Tracking & Status Displays**: Minions scan their defined area before harvesting. If targets wander out of range or are unavailable, the minion pauses and displays a status indicating it is waiting for targets.
- **Entity Handling & Daylight Protection**: Mobs spawned by combat minions are protected from daylight fire through event interception, allowing them to remain active during the day. When players slay minion-spawned mobs or harvest minion blocks manually, standard vanilla drops and experience are granted. Picking up a minion safely leaves existing placed blocks or mobs in the world.
- **Storage & Overflow**: Harvested items accumulate in internal slots or adjacent linked chests. If capacity is reached, minions enter a Full state unless equipped with an automated shipping hopper to sell overflow.

---

### 7. 55 Cosmetic Minion Skins & Ambient NPC Life
Minions bring life and personality to player islands:

- **55 Bundled Skins (`skins.yml`)**: Santa, Snowman, Robot, Shark, Penguin, Pufferfish, Dragon, Sloth, Bee, Mummy, Cyber Knight, and 44 more.
- **Dedicated GUI Slot 10**: Players can hot-swap cosmetic skins directly from Slot 10 of the minion interface (preserving Gold, Iron, Diamond, Netherite, and Chainmail skin armor sets).
- **Floating Dialogue Bubbles**: Minions periodically chat with their owners using floating speech bubbles when clicked or upon reaching harvest milestones.
- **Sound & Particle FX**: Authentic block breaking, crop reaping, mob slaying sounds, and leveling fanfare.

---

## Operator Hub (`/minionx`)

The **MinionX Operator Hub** provides symmetric 54-slot quick access to every catalog, studio, and server safeguard:

```
+-------------------------------------------------------------------------+
|                     MinionX Operator Hub (54 Slots)                     |
|                        Slot 4: Server Overview                          |
+-------------------------------------------------------------------------+
| Row 1 Catalogs : [Minions 10] [Fuels 11] [Upgrades 13] [Storages 15] [Skins 16] |
| Row 2 Studios  : [Minion 19]  [Tiers 21] [Skin 22]     [Fuel 23]     [Upgrades 25] |
| Row 3 Tools    :              [Storage Studio 30]      [Admin Kits 32]  |
+-------------------------------------------------------------------------+
| Row 5 Controls : [Close 45]   [Reload 47] [Quarantine 49] [Shift-Click Purge 53] |
+-------------------------------------------------------------------------+
```
- **1-Click Minion Delivery**: Left-click to inspect, right-click to receive Tier I, or Shift-click to receive Max Tier.
- **Direct Studio Shortcuts**: Open Minion, Tier, Skin, Fuel, Upgrade, and Storage Creator Studios directly from the main hub.
- **Safe Admin Controls**: View live active minion & registry counts (`Slot 4`), toggle Quarantine Mode (`Slot 49`), hot-reload configs (`Slot 47`), or **Shift-Click** TNT (`Slot 53`) to safely confirm purging active minions.

---

## Supported Integrations

MinionX integrates out-of-the-box with leading Minecraft plugins:

| Category | Supported Plugins |
|---|---|
| **Land & Region Protection** | WorldGuard, GriefPrevention, Towny, Lands, BentoBox, SuperiorSkyblock2 |
| **Economy** | Vault (EssentialsX, CMI, etc.), RoyaleEconomy |
| **Custom Mobs & RPG** | MythicMobs v4 & v5 (Custom combat spawns & drops) |
| **Custom Items & Blocks** | ItemsAdder, MMOItems, Oraxen, EcoItems, Nexo |
| **Skills & Collections** | AuraSkills, EcoSkills, mcMMO, Custom Console Dispatcher (`collection-commands`) with Math Expressions |
| **Placeholders** | PlaceholderAPI (`%minionx_...%`), Internal Config, GUI & Message Tokens |
| **Bedrock Compatibility** | GeyserMC, Floodgate 2.0 |
| **Metrics & Analytics** | Official bStats (`Plugin ID: 35617`, toggleable via `metrics.enabled`) |

For step-by-step setup guides on configuring custom MythicMobs combat minions, island collections with SuperiorSkyblock2 / BentoBox, custom item imports (`ItemsAdder`, `MMOItems`, `Oraxen`, `EcoItems`, `Nexo`), and placeholders, see our [Plugin Integrations & Setup Guide](docs/WIKI.md#17-plugin-integrations--setup-guide) in the Wiki and the [Administrator Manual](docs/DOCUMENTATION.md#11-plugin-integrations--protection-hooks).

---

## Placeholders Reference

### PlaceholderAPI (Scoreboards, TAB, Chat, Menus)
When **PlaceholderAPI** is installed, MinionX registers the `minionx` expansion exposing these 6 global placeholders:

| Placeholder | Output | Notes |
|---|---|---|
| `%minionx_placed%` | Integer | Minions currently placed by the player |
| `%minionx_limit%` | Integer or `Unlimited` | Player's effective limit (base + bonus, or `Unlimited` with bypass) |
| `%minionx_available%` | Integer or `Unlimited` | Remaining minion slots available |
| `%minionx_bonus%` | Integer | Bonus minion slots granted to the player |
| `%minionx_quarantine_status%` | `&cQUARANTINED` / `&aNORMAL` | Global Quarantine state (works without a player) |
| `%minionx_is_quarantined%` | `true` / `false` | Boolean Quarantine state (alias: `%minionx_quarantined%`) |

### MinionX Config Placeholders (`config.yml` & `messages.yml`)
Inside MinionX configuration files, context-specific placeholders are supported per section (for the complete token table see [DOCUMENTATION.md](docs/DOCUMENTATION.md#8-placeholders-placeholderapi--config-tokens)):
- **`collection-commands` (`config.yml`)**: `%player%`, `%player_uuid%`, `%amount%`, `%item%`, `%item_material%`, `%minion_type%`, `%minion_type_id%`, `%tier%`, `%tier_roman%`, `%minion_tier%`, `%minion_tier_roman%`, `%total_harvested%`, `%stored%`, `%max_capacity%`, `%x%`, `%y%`, `%z%`, `%world%`, `%minion_has_storage%`, `%minion_storage_name%`, `%minion_storage_used%`, `%minion_storage_capacity%`, `%minion_storage_full%`, `%minions_placed%`, `%minions_limit%`, `%minions_available%`, `%minions_bonus%`, `{math}` *(e.g., `{amount * 1.5}`)*, plus external PlaceholderAPI tags.
- **Holograms & Dialogues (`nametags.format`, `dialogues.format`)**: `%tier%`, `%tier_roman%`, `%minion_name%`, `%status%`, `%total%`, `%message%`.
- **GUI & Item Lore (`gui.*`, `item-lore.*`)**: `%tier%`, `%tier_roman%`, `%minion_tier%`, `%minion_tier_roman%`, `%delay%`, `%harvested%`, `%stored%`, `%capacity%`, `%status%`, `%name%`, `%id%`, `%ratio%`, `%coins%`, `%type%`, `%slots%`.
- **Messages (`messages.yml` / `config.yml`)**: `%minion%`, `%type%`, `%tier%`, `%cost%`, `%material%`, `%amount%`, `%xp%`, `%fuel%`, `%time%`, `%limit%`, `%owner%`.

---

## Quick Start Guide

1. **Install**: Drop `MinionX-1.0.5.jar` into your server's `plugins/` folder.
2. **Start**: Start your server running Paper / Purpur 1.20.4 or newer (Java 17+ required; Java 21 for MC 1.20.5+; Paper downloads database pool/MySQL libraries on first boot via `plugin.yml`).
3. **Deploy**:
   ```bash
   /minion give <player> diamond 11
   ```
4. **Place**: Place the minion head on any block. Right-click to open its 54-slot interactive dashboard.
5. **Customize**: Type `/minionx` or `/minion create` to explore in-game studios.

---

## Commands & Permissions Reference

| Command | Permission | Description |
|---|---|---|
| `/minion create` | `minionx.admin` | Opens the In-Game Minion Creator Studio |
| `/minion create upgrade` | `minionx.admin` | Opens the In-Game Upgrade & Hopper Creator Studio |
| `/minion create fuel` | `minionx.admin` | Opens the In-Game Fuel Creator Studio |
| `/minion create skin` | `minionx.admin` | Opens the In-Game Skin Creator Studio |
| `/minion create storage` | `minionx.admin` | Opens the In-Game Storage Creator Studio |
| `/minion tier` | `minionx.admin` | Opens the Global Tier Studio |
| `/minion tier <minion_id>` | `minionx.admin` | Opens the Per-Minion Tier Studio |
| `/minion give <player> <type> [tier]` | `minionx.admin` | Gives a minion head item |
| `/minion give <player> <fuel_id>` | `minionx.admin` | Gives a configured fuel item |
| `/minion give <player> <upgrade_id>` | `minionx.admin` | Gives an upgrade or accessory |
| `/minion give <player> skin <skin_id>` | `minionx.admin` | Gives a cosmetic minion skin token |
| `/minion give <player> storage <storage_id>` | `minionx.admin` | Gives a minion storage chest |
| `/minion limit <check\|add\|remove\|set>` | `minionx.admin` | Manages player minion placement limits |
| `/minion quarantine [on\|off\|status]` | `minionx.admin` | Emergency network-wide anti-dupe freeze |
| `/minion list` | `minionx.use` | View your placed minions and coordinates |
| `/minion killall` | `minionx.admin` | Purge placed minions and remove display entities |
| `/minion migrate <yaml\|sqlite\|mysql> confirm` | `minionx.admin` | Migrate minions, limits, tombstones, and escrow data across backends |
| `/minion backup` | `minionx.admin` | Create an online SQLite (`VACUUM INTO`) or YAML backup snapshot |
| `/minionx` | `minionx.admin` | Opens the all-in-one MinionX Operator Panel (Aliases: `/minion op`, `/minionsx`, `/mxop`) |
| `/minion reload` | `minionx.admin` | Instant zero-downtime configuration hot-reload |

### Permissions
- `minionx.use` *(default: true)* — Place, interact with, claim from, and view minions.
- `minionx.place` *(default: true)* — Fallback permission for placing minions.
- `minionx.storage` *(default: true)* — Open linked minion storage chests.
- `minionx.admin` *(default: op)* — Operator Hub, Creator Studios, `/minion give`, limits, quarantine, escrow recovery, and reload.
- `minionx.limit.<number>` — Assign custom per-group/per-player minion cap (or `minionx.bypass.limit` for unlimited).
- `minionx.bypass.protection` *(op)*, `minionx.offline.unlimited` *(op)*, `minionx.admin.bypass` / `minionx.quarantine.bypass` *(op)* — Claim, offline-cap, and quarantine admin bypass nodes.

---

## License & Commercial Support

**Commercial Proprietary Software**  
Copyright © 2026 **AbhinavVanama**. All rights reserved.  
Unauthorized redistribution, decompilation, or reselling of this software is strictly prohibited. For licensing inquiries, commercial deployment, or enterprise support, please refer to the project repository.
