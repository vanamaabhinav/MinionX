---
description: "Complete slot-by-slot walkthrough of the /minionx Operator Hub and all 6 In-Game Creator Studios (Minion, Tier, Skin, Fuel, Upgrade, and Storage)."
icon: wand-magic-sparkles
layout:
  width: wide
---

# In-Game Creator Studios & Operator Hub (`/minionx`)

Almost everything in MinionX can be designed, cloned, tested, and saved straight from interactive 54-slot menus inside Minecraft—no manual YAML indentation required unless you want to batch-edit files later.


---

## 1. The 54-Slot Operator Hub (`/minionx`)

Open the hub with **`/minionx`** (aliases: `/minion op`, `/minionsx`, `/mxop`; requires `minionx.admin`):

![MinionX Operator Hub](.gitbook/assets/studio-hub.png)

### Slot-by-Slot Operator Hub Breakdown
- **Slot 4 (Nether Star — Server Overview):** Live dashboard displaying active placed minions, registered Minion/Skin/Fuel/Upgrade/Storage counts, and current Quarantine state (`NORMAL` vs `LOCKDOWN`).
- **Row 1 Catalogs (`Slots 10, 11, 13, 15, 16`):**
  - **Slot 10 (`Diamond Pickaxe`):** Minions Catalog (browse and spawn all `37` defaults + custom minions at any tier).
  - **Slot 11 (`Lava Bucket`):** Fuel Supplies Catalog.
  - **Slot 13 (`Experience Bottle`):** Upgrades & Accessories Catalog (Compactors, Smelters, Hoppers, Expanders).
  - **Slot 15 (`Barrel`):** Minion Storages Catalog (`Small`, `Medium`, `Large`, `Max`, plus custom chests).
  - **Slot 16 (`Leather Chestplate`):** Minion Skins Catalog (`55` built-in skins + custom skins).
- **Row 2 Creator Studios (`Slots 19, 21, 22, 23, 25`):**
  - **Slot 19 (`Anvil`):** Minion Creator Studio (`/minion create`)
  - **Slot 21 (`Beacon`):** Global Tier Studio (`/minion tier`)
  - **Slot 22 (`Armor Stand`):** Custom Skin Creator (`/minion create skin`)
  - **Slot 23 (`Blast Furnace`):** Fuel Studio (`/minion create fuel`)
  - **Slot 25 (`Smithing Table`):** Upgrade Studio (`/minion create upgrade`)
- **Row 3 Tools (`Slots 30, 32`):**
  - **Slot 30 (`Ender Chest`):** Storage Creator Studio (`/minion create storage`)
  - **Slot 32 (`Chest`):** Admin Starter Kits (pre-built minion combos for instant testing).
- **Row 5 Server Controls (`Slots 45, 47, 49, 53`):**
  - **Slot 45 (`Barrier`):** Close hub.
  - **Slot 47 (`Repeater`):** Hot-reload configs, registries, quarantine settings, and loaded minion visuals.
  - **Slot 49 (`Emerald / Redstone Block`):** One-click Emergency Quarantine toggle.
  - **Slot 53 (`TNT`):** Purge all active minions and holograms (**requires Shift-Click** to prevent accidental clicks).

---

## 2. Deep Guide to All 6 In-Game Creator Studios

{% tabs %}
{% tab title="Minion Studio" %}
**Command:** `/minion create` (or `/minionx` → **Slot 19**) · **Saves to:** `minions.yml`

| Slot | Control | Exact Action & Tip |
|---|---|---|
| **2** | Identity (`Name Tag`) | Click to set internal config ID and colored Display Name via chat. |
| **4** | Preview Head | Live miniature preview of head texture, armor, and current tier style. |
| **6** | Archetype (`Pickaxe/Sword/Axe/Hoe`) | Cycle `MINER`, `COMBAT`, `FORAGING`, and `FARMING`. |
| **10** | Target Resource / Mob | **Miner/Foraging:** drop solid block/log on cursor or click to cycle. **Combat/Farming:** Left-click cycles presets, Right-click types a Vanilla Mob or MythicMobs ID, Shift-click browses all mobs, or drop any Spawn Egg directly. |
| **12** | Primary Drop | Click with **any custom RPG item** on cursor to clone exact display name, lore, enchants, custom NBT tags, `CustomModelData`, or skull texture. |
| **13** | Secondary Drop | Optional bonus drop: cursor-drop any item, Left-click cycles probability (`5%, 10%, 25%, 50%, 100%`), Right-click clears. |
| **15** | Skull Texture | Left-click types Base64/username, Right-click cycles presets, **Shift-click** opens Grouped 12-Tier Head Families, or click with a Player Head on cursor. |
| **16 & 24** | Armor & Hand Tool | Equip custom armor sets/tints (`16`) or drop any custom weapon/tool onto Slot `24` (empty hand cycles defaults). |
| **19, 21, 22** | Base Stats | Delay (`19`: Left/Right `±1.0s`, Shift `±0.1s`), Harvest XP (`21`: `±1` / Shift `+5 XP`), Base Storage (`22`: `1–15` slots). |
| **25 & 33** | Per-Tier Visual Styles | Toggle Multi-Tier Mode (`25`), then step through tiers (`33`) to give each tier its own head, armor, and tool. |
| **31 & 34** | Tiers & Max Cap | Jump straight into Per-Minion Tier Studio (`31`) or tune `max-tier` (`34`, `1`–`54`). |
| **48 & 49** | Reset & Deploy | `48` resets template; `49` saves to `minions.yml`, registers live, and hands you a **Tier I** item. |
{% endtab %}

{% tab title="Tier Studio" %}
**Command:** `/minion tier` *(global)* or `/minion tier <id>` *(per-minion)* · **Saves to:** `tiers.yml` / `minions.yml`

- **Overview Grid (45 tiers/page, paginated `I–LIV`):**
  - Left-click any tier block (`Slots 0–44`) to open its 27-slot Tier Editor.
  - **Global Mode (`Slot 49 Anvil`):** Click `[+] Create Tier` to extend tiers past Tier XII; Shift-Right-Click custom tiers (`>12`) to remove them.
  - **Per-Minion Mode (`Slot 49 Smithing Template`):** Left/Right-click to raise or lower that specific minion's `max-tier` cap live.
- **27-Slot Individual Tier Editor Controls:**
  - **Slot 10 (Clock — Action Delay):** Left/Right-Click `±0.5s`, Shift-Left/Right `±0.1s`.
  - **Slot 12 (Chest — Storage Slots):** Left/Right-Click `±1 slot`, Shift-Left/Right `±3 slots` (`1–15` slots).
  - **Slot 14 (Emerald — Upgrade Cost):** Fallback single-material cost (`±64` / `Shift ±512`).
  - **Slot 16 (Multi-Item Requirements Editor):** Configure multi-ingredient custom recipes (`upgrade-requirements`). Displays a live `X/36 inv slots` count and warns before exceeding a player's 36-slot inventory.
{% endtab %}

{% tab title="Upgrade & Hopper Studio" %}
**Command:** `/minion create upgrade` (or `/minionx` → **Slot 25**) · **Saves to:** `upgrades.yml`

- **Identity & Item Look (`Row 0`):**
  - **Slot 2:** Set ID and Display Name via chat.
  - **Slot 4 (Icon Material):** Hover and press hotbar `1–9`, press `F` for offhand, click any inventory item, drag-and-drop onto Slot `4`, or Left-click to cycle presets.
  - **Slot 6 (CustomModelData):** Left/Right `±1`, Shift-Left `+100`, Shift-Right resets to `0`.
  - **Slot 7 (Glow)** & **Slot 8 (Customize Preset):** Toggle enchantment glint or clone an existing built-in upgrade/hopper.
- **Behavior Matrix (`Row 1`):**
  - **Slot 10:** Toggle `AUTO_SMELTER` (`Raw Ore -> Ingot`, `Cobble -> Stone`, `Log -> Charcoal`).
  - **Slot 11:** Cycle Compaction (`NONE -> COMPACTOR (3x3) -> SUPER_COMPACTOR (Enchanted)`).
  - **Slot 12:** Speed Buff (`Left +5%` / `Right -5%`).
  - **Slot 13:** Area Expansion (`Left +1` / `Right -1`, max `+2` = `9×9`).
  - **Slot 14:** `AUTO_SELLER` Sell Ratio (`Left +5%` / `Right -5%`). Enabling `AUTO_SELLER` automatically clears utility behaviors since Shipping Hoppers occupy Slot 28 standalone.
  - **Slot 16:** Live preview of the resulting upgrade item.
- **Paginated Multi-Item Spreading Shelf (`Slots 18–26`):**
  - **Slot 25 (`Lime Dye`):** Click (or drop an item on cursor) to add bonus harvest drops (`5` drops per page, paginate via Slots `18`/`26`).
  - **Slots 20–24:** Left/Right adjusts chance `±5%`, Shift-Left/Right adjusts amount `±1`, clicking with a cursor item updates material, and pressing `[Q]` (drop key) removes that drop.
- **Slot 49 (`Emerald Block`):** Saves atomically to `upgrades.yml`, registers live, and gives you a test copy.
{% endtab %}

{% tab title="Fuel Studio" %}
**Command:** `/minion create fuel` (or `/minionx` → **Slot 23**) · **Saves to:** `fuels.yml`

- **Slot 2:** ID & Display Name via chat.
- **Slot 4:** Icon Material (`1–9` hotbar, `F` offhand, inventory click, cursor drag/drop, or Left-click cycle).
- **Slot 6:** `CustomModelData` tuner (`±1` / `+100` / reset).
- **Slot 8:** Preset Selector (clone Coal, Enchanted Bread, Solar Panel, Plasma Bucket, etc.).
- **Slots 19, 20, 22, 24, 25:** Speed Multiplier buttons (`-10%`, `-5%`, center formula preview `T = T_base / (1 + sum Buffs)`, `+5%`, `+10%`).
- **Slot 29:** Cycle temporary burn duration presets: `30m → 1h → 2h → 6h → 12h → 1d → 3d → 7d`.
- **Slot 31:** Toggle **Permanent** *(never burns out)* vs **Temporary**.
- **Slot 33:** Toggle enchantment glint (`glow: true/false`).
- **Slot 49 (`Save & Register`):** Writes `fuels.yml` and gives 1× fuel item; **Slot 53 (`Give Test Copy`)** lets you grab a copy without closing the studio.
{% endtab %}

{% tab title="Skin Studio" %}
**Command:** `/minion create skin` (or `/minionx` → **Slot 22**) · **Saves to:** `skins.yml`

- **Slot 2 & Slot 4:** ID / Display Name and live preview head.
- **Slot 10 (Head Texture):** Click with any Player Head on your cursor to copy its texture instantly, or click with empty cursor to enter a Base64 value / player username in chat.
- **Slot 12 (Armor Material):** Cycles full armor sets (`LEATHER → CHAINMAIL → IRON → GOLD → DIAMOND → NETHERITE`).
- **Slot 14 (Leather RGB Tint):** Left-click cycles curated RGB color presets, or **Right-click** to type exact custom RGB values in chat.
- **Slot 16 (Held Weapon/Tool):** Drop any tool/weapon on cursor or click to cycle defaults.
- **Slot 49 (`Emerald Block`):** Saves to `skins.yml` and registers across all servers/catalogs immediately.
{% endtab %}

{% tab title="Storage Studio" %}
**Command:** `/minion create storage` (or `/minionx` → **Slot 30**) · **Saves to:** `storages.yml`

- **Slot 2:** ID & Display Name via chat.
- **Slot 4 (Chest Block Material):** Cycles `CHEST → BARREL → ENDER_CHEST → TRAPPED_CHEST`.
- **Slot 6 (Test GUI Preview):** Opens a live interactive test chest window using your exact slot count so you can preview how players see it before saving.
- **Slots 19, 20, 22, 24, 25:** Adjust capacity between `1` and `27` slots (`-5`, `-1`, center counter, `+1`, `+5`).
- **Slots 27–53:** Live 27-slot mini visualizer updating lime (`UNLOCKED`) and gray (`LOCKED`) panes around center Slot `13` symmetry as you adjust capacity.
- **Slot 8 (`Emerald Block`):** Saves directly to `storages.yml` and registers globally.

{% hint style="warning" %}
**Save Button Exception:** **Storage Studio (`Slot 8`)** places its Save button in the top row because **Slots 27–53** are dedicated to the live 27-slot chest visualizer. All other 5 Creator Studios (Minion, Tier, Upgrade, Fuel, Skin) place Save in **Slot 49**.
{% endhint %}
{% endtab %}
{% endtabs %}

---

## 3. Recommended Studio Workflow

{% stepper %}
{% step %}
### Create or Clone in `/minionx`
Open any Studio inside `/minionx` (or click **Customize Existing Preset** at Slot 8 in Fuel/Upgrade Studio to clone a working template instead of starting from scratch).
{% endstep %}

{% step %}
### Test Immediately In-World
Grab your saved minion, fuel, upgrade, skin, or storage chest straight from the **Row 1 Catalogs** (or Studio test button) and test on a flat `5×5` platform with a Storage Chest beside it.
{% endstep %}

{% step %}
### Replicate Across Servers Cleanly
Because every Studio writes directly to its matching `plugins/MinionX/*.yml` file, you can copy your finalized YAML files straight to production and run `/minion reload`.
{% endstep %}
{% endstepper %}
