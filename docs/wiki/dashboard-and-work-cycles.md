---
description: "Complete step-by-step guide to creating brand-new custom minions in-game (/minion create) and via minions.yml across all 4 archetypes, then using the 54-slot dashboard."
icon: gauge
---

# Creating Custom Minions & Interactive Dashboard

Every minion acts as an autonomous armor-stand worker with tier-scaled visuals, floating status holograms, and a **54-slot interactive dashboard**. You can build brand-new minions from scratch—for custom ores, crops, trees, livestock, vanilla mobs, or **MythicMobs** bosses—either visually inside Minecraft or directly inside `minions.yml`.

![Minion Dashboard GUI](.gitbook/assets/dashboard-gui.png)

---

## 1. How to Create a Custom Minion (Step-by-Step)

{% tabs %}
{% tab title="In-Game Studio (/minion create)" %}
Design, equip, balance, and register a brand-new minion without editing YAML by hand:

1. **Open the Studio:** Run **`/minion create`** *(or **`/minionx`** → **Minion Creator Studio**, Anvil in **Slot 19**).*
2. **Set ID & Display Name (`Slot 2` — Name Tag):**
   - Enter a unique lowercase ID *(e.g. `void_crystal`)* used in commands like `/minion give` and config sections.
   - Enter a colored display name *(supports `&` codes and `#RRGGBB` Hex, e.g. `&5Void Crystal`)*. Note: `"Minion"` is appended automatically where appropriate—never type `"Minion Minion"`.
3. **Select Archetype (`Slot 6`):** Click to cycle between all 4 behaviors:
   - **`MINER`:** Places blocks/ores inside its floor grid and mines them.
   - **`FARMING`:** Tills farmland & grows crops, **or** spawns/harvests livestock.
   - **`FORAGING`:** Plants saplings, grows trees, and fells wood logs.
   - **`COMBAT`:** Spawns vanilla mobs or **MythicMobs** inside its pen and slays them.
4. **Assign Working Target (`Slot 10`):**
   - **Block / Crop / Wood Minion:** Hold your target block, crop, or log/sapling on your cursor *(or press hotbar `1–9` / `F` offhand)* and click **Slot 10**.
   - **Combat or Livestock Minion:** Left-click **Slot 10** to cycle preset mobs, Right-click to type any Vanilla Entity or **MythicMobs** internal ID in chat, Shift-click to pick from the Mob Browser, or click **Slot 10** while holding any Spawn Egg.
5. **Configure Harvest Drops & Hand Weapon (`Slots 12, 13, 24`):**
   - **Primary Drop (`Slot 12`):** Hold any vanilla block/item—or custom RPG item from **ItemsAdder**, **MMOItems**, **Oraxen**, **EcoItems**, or **Nexo**—on your cursor (or hotbar `1–9` / `F`) and click **Slot 12** to clone exact material, display name, lore, `CustomModelData`, enchantments, and NBT tags.
   - **Secondary Bonus Drop (`Slot 13`):** Drop an optional rare item onto **Slot 13**; Left-click toggles chance (`5%, 10%, 25%, 50%, 100%`), Right-click clears.
   - **Hand Weapon / Tool (`Slot 24`):** Drop any pickaxe, sword, axe, hoe, or custom RPG tool onto **Slot 24** *(empty hand cycles defaults)*.
6. **Style Head & Armor (`Slots 15, 16, 25, 33`):**
   - **Skull Texture (`Slot 15`):** Click with a Player Head to copy its skin, click empty-handed to cycle/enter Base64 or player names, or **Shift-click Slot 15** to copy a complete `1–12` progressive head family in one click.
   - **Chestplate Armor & Dye Color (`Slot 16`):** Choose armor tier (`LEATHER_CHESTPLATE` through `NETHERITE_CHESTPLATE`) and Hex/RGB leather tint.
   - **Per-Tier Evolution (`Slots 25 & 33`):** Enable Multi-Tier Style Mode (`Slot 25`), then step along **Slot 33 (`Tier Carousel`)** to assign distinct heads, armor, and tools per tier.
7. **Tune Delay, XP, Storage & Level Cap (`Slots 19, 21, 22, 31, 34`):**
   - **Slot 19:** Base Tier 1 cooldown delay *(Left/Right `±1.0s`, Shift `±0.1s`)*.
   - **Slot 21:** `xp-per-harvest` value (`±1`, Shift `+5`).
   - **Slot 22:** Base internal storage slots (`1–15`).
   - **Slot 31:** Jump directly into **Per-Minion Tier Studio** to customize delays, storage, and multi-item upgrade costs per tier.
   - **Slot 34:** Set individual `max-tier` cap (`1–54`).
8. **Save, Give & Test (`Slot 49`):** Click **Save & Deploy (`Slot 49`)** to write your new minion straight into `plugins/MinionX/minions.yml` and receive a **Tier I** item immediately *(or spawn any tier later with `/minion give <player> <id> [tier]`)*.
{% endtab %}

{% tab title="YAML Recipes (All 4 Archetypes)" %}
Define custom minions under `custom-minions:` in `plugins/MinionX/minions.yml`, then run **`/minion reload`** and test with `/minion give <player> void_crystal 1`:

```yaml
# plugins/MinionX/minions.yml
custom-minions:
  # 1. MINER Example (Custom Gem + Tier Evolution + Custom Max Tier)
  void_crystal:
    display-name: "&5Void Crystal"
    archetype: MINER               # Exact options: MINER, FARMING, FORAGING, COMBAT
    target-block: AMETHYST_BLOCK
    hand-item: NETHERITE_PICKAXE
    armor-material: LEATHER_CHESTPLATE
    armor-color: "#7C3AED"         # Supports "#RRGGBB" or { red: 124, green: 58, blue: 237 }
    skull-texture: "eyJ0aW1lc3RhbXAiOi..." # Base64 texture or player name
    action-delay: 16.0             # Default Tier 1 delay (seconds)
    storage-slots: 2               # Default Tier 1 internal dashboard slots (1-15)
    xp-per-harvest: 3
    max-tier: 7                    # Optional cap overriding global tiers.yml max
    drops:
      - material: AMETHYST_SHARD
        amount: 2
        chance: 1.0                # 1.0 = 100% guaranteed
      - material: ECHO_SHARD
        amount: 1
        chance: 0.15               # 0.15 = 15% rare custom drop
        display-name: "&dCharged Void Shard"
        custom-model-data: 4001
        glow: true
        pdc-key: "minionx:drop"
        pdc-value: "void_shard"
    tiers:
      1:
        action-delay: 16.0
        storage-slots: 2
        upgrade-cost: 64
      7:
        action-delay: 8.5
        storage-slots: 8
        upgrade-cost: 0
    tier-styles:
      1:
        armor-material: LEATHER_CHESTPLATE
        hand-item: IRON_PICKAXE
      7:
        armor-material: NETHERITE_CHESTPLATE
        hand-item: NETHERITE_PICKAXE

  # 2. FORAGING Example (Cherry Tree Lumberjack)
  cherry_lumberjack:
    display-name: "&dCherry Blossom"
    archetype: FORAGING
    target-block: CHERRY_LOG       # Pairs cleanly with sapling/log growth
    hand-item: DIAMOND_AXE
    armor-material: LEATHER_CHESTPLATE
    armor-color: "#F472B6"
    drops:
      - material: CHERRY_LOG
        amount: 1
        chance: 1.0
      - material: CHERRY_SAPLING
        amount: 1
        chance: 0.10

  # 3. FARMING Example (Crop OR Livestock)
  crimson_fungus_farmer:
    display-name: "&4Nether Fungus"
    archetype: FARMING
    target-block: NETHER_WART      # For animals use `target-mob: COW` under FARMING instead
    hand-item: GOLDEN_HOE
    armor-material: LEATHER_CHESTPLATE
    armor-color: "#B91C1C"
    drops:
      - material: NETHER_WART
        amount: 3
        chance: 1.0

  # 4. COMBAT Example (MythicMobs Boss + MMOItems Drop)
  skeletal_knight_minion:
    display-name: "&6Skeletal Knight"
    archetype: COMBAT
    target-mob: "SkeletalKnight"   # Exact Vanilla Entity OR MythicMobs internal ID
    hand-item: DIAMOND_SWORD
    armor-material: IRON_CHESTPLATE
    drops:
      - material: BONE
        amount: 2
        chance: 1.0
      - item: "mmoitems:SWORD:BONE_DAGGER"
        amount: 1
        chance: 0.15
```
{% endtab %}

{% tab title="Optional Ecosystem Wiring & Testing" %}
Once your new minion works cleanly, connect its custom drops across the rest of your server economy:

1. **Super Compactor Recipes (`plugins/MinionX/recipes.yml`):** Add a custom entry matching `material` / `display-name` / `custom-model-data` / `pdc-key` so Super Compactor 3000 turns `160` shards into an Enchanted variant automatically *(see **Upgrades & Fuels**)*.
2. **Auto-Seller Hopper Prices (`plugins/MinionX/prices.yml`):** Add your minion's drops under `custom-prices:` so Budget (`50%`) and Enchanted (`90%`) Hoppers pay accurate coin values when storage fills *(see **Economy & Storage Chests**)*.
3. **RPG Skill XP & Quest Commands (`plugins/MinionX/config.yml`):** Register `skill-rewards.types.<minion_id>` for **AuraSkills / EcoSkills / mcMMO** and `collection-commands.types.<minion_id>` for server quests or leaderboards *(see **Offline Catch-Up & Skills**)*.
4. **Live Verification Commands:**
   - Run `/minion reload` after manual YAML edits.
   - Spawn & place any tier with `/minion give <player> <type|custom_id> [tier]`.
   - Or browse and spawn from **`/minionx` → Minions Catalog (`Slot 10`)**.
{% endtab %}
{% endtabs %}

---

## 2. Included Archetypes & Two-Phase Work Cycles

Out of the box, MinionX ships **`37` built-in minions** plus **`3` multi-item showcases** (`amethyst`, `spider_example`, `ruby_minion`) across all 4 archetypes. Every minion alternates deterministically between **Generation** and **Harvest** inside its working boundary:

```mermaid
flowchart LR
    G["Generation Phase (Block, Crop, Tree, or Mob)"] --> C{"Target Ready Inside Bounds?"}
    C -- No --> P["Pause & Show Range Status"]
    C -- Yes --> H["Harvest Target & Apply Auto-Smelter / Spreading"]
    H --> K["Compactor / Super Compactor 3000"]
    K --> S["Route to Storage, Linked Chest, or Hopper"]
```

### How Each Included Archetype Operates
- **`MINER` (`17` Mining Defaults + Showcases):** Places ore or stone blocks on open floor tiles inside its zone, then mines mature tiles into drops (`cobblestone`, `coal`, `iron`, `gold`, `diamond`, `emerald`, `lapis`, `redstone`, `quartz`, `obsidian`, `glowstone`, `gravel`, `ice`, `sand`, `end_stone`, `netherite`, `clay`, plus multi-drop `amethyst` and `ruby_minion`).
- **`FARMING` (`10` Crop & Animal Defaults):** Tills farmland and harvests crops (`wheat`, `carrot`, `potato`, `pumpkin`, `melon`, `sugar_cane`, `cactus`, `nether_wart`, `mushroom`), **or** spawns/harvests livestock (`cow`, `pig`, `sheep`, `chicken`, `rabbit`).
- **`FORAGING` (`6` Tree Defaults):** Plants saplings across its floor grid, grows trees cleanly, and fells wood logs from root to canopy (`oak`, `birch`, `spruce`, `jungle`, `acacia`, `dark_oak`).
- **`COMBAT` (`7` Mob Defaults + Showcase):** Spawns vanilla mobs or MythicMobs inside its pen up to `settings.combat.max-mobs-per-minion` (`5` default), slays them with its held weapon, and harvests multi-drop loot tables (`zombie`, `skeleton`, `spider`, `creeper`, `enderman`, `blaze`, `slime`, plus `spider_example`).

### Working Area Rules & Edge-Case Protections
- **Radius Limits (`5×5` → `7×7` → `9×9`):** Default base area is `5×5` (`radius: 2`). One Minion Expander expands it to `7×7` (`radius: 3`), and two Expanders hit the hard cap of `9×9` (`settings.max-working-radius: 4`), preserving vanilla water hydration and preventing spillover across claim borders.
- **Daylight Fire Immunity:** Combat-spawned undead mobs (`ZOMBIE`, `SKELETON`, etc.) never burn in sunlight.
- **Range & Obstruction Statuses:** If spawned mobs leave the working area, the minion avoids over-spawning and pauses cleanly with `No Mobs in Range!`; blocked floor tiles show `Partially Obstructed`.
- **Automatic Resume from `FULL`:** Attaching a linked storage chest, installing a working compression upgrade or Automated Shipping hopper, upgrading the minion's tier to unlock more slots, or removing items from a linked chest clears `(Full)` immediately and resumes work.

---

## 3. Interactive 54-Slot Dashboard & `config.yml` Slot Map

```text
+----+----+----+----+----+----+----+----+----+
| -- | -- | -- |TORC|HEAD|GOLD| -- | -- | -- |  Row 1: Layout Guide (3), Status (4), Next Tier (5)
+----+----+----+----+----+----+----+----+----+
| -- |SKIN| -- | -- | -- | -- | -- | -- | -- |  Row 2: Cosmetic Skin Slot (10)
+----+----+----+----+----+----+----+----+----+
| -- |FUEL| -- | [1]  [2]  [3]  [4]  [5] | -- |  Row 3: Fuel Socket (19) + Storage Grid
+----+----+----+----+----+----+----+----+----+
| -- |HOPR| -- | [6]  [7]  [8]  [9] [10] | -- |  Row 4: Automated Shipping (28) + Storage Grid
+----+----+----+----+----+----+----+----+----+
| -- |UPG1| -- |[11] [12] [13] [14] [15] | -- |  Row 5: Upgrade Slot 1 (37) + Storage Grid
+----+----+----+----+----+----+----+----+----+
| -- |UPG2| -- |COLT| -- |QUCK| -- | -- |BEDR|  Row 6: Upgrade Slot 2 (46) + Actions (48, 50, 53)
+----+----+----+----+----+----+----+----+----+
```

- **Top Row (`3, 4, 5`):** **Slot 3** previews the `5×5` / `7×7` / `9×9` platform footprint; **Slot 4** shows tier (`I–XII+`), effective delay (`seconds`), storage fill (`stored / capacity`), lifetime total, and live state (`Working`, `Full`, `Partially Obstructed`, `No Mobs in Range!`); **Slot 5** previews exact materials or multi-item ingredients required for the next tier.
- **Left Socket Column (`10, 19, 28, 37, 46`):** Equip a Cosmetic Skin (`10`), Temporary or Permanent Fuel (`19`), an Automated Shipping Hopper (`28`), and up to two Functional Upgrades (`37 & 46`).
- **Center Storage Grid (`Slots 21–25, 30–34, 39–43` — `15` Max Slots):** Unlocks progressively according to tier `storage-slots`; unreachable slots above a minion's custom `max-tier` show clean neutral borders.
- **Bottom Action Row (`48, 50, 53`):** **Slot 48 (`Collect All`)** drains internal slots and any linked external chest, credits Skill XP & Collections, and pays out accumulated hopper coins; **Slot 50 (`Quick-Upgrade`)** consumes tier requirements (or switches cleanly to Bedrock at `max-tier`); **Slot 53 (`Pickup Minion`)** returns the minion and all gear/loot with automatic overflow protection via `/minion claim`.

```yaml
# plugins/MinionX/config.yml (Global dashboard & work cycle defaults)
settings:
  tick-interval: 1             # Scheduler check frequency in ticks (1 = 20 checks/sec)
  auto-save-interval: 6000     # Periodic save cadence in ticks (6000 = 5 minutes)
  max-minions-per-player: 5    # Default placement limit (-1 = unlimited)
  max-working-radius: 4        # Max working radius: 2 (5x5), 3 (7x7), 4 (9x9)
  enable-animations: true      # Minion arm swings & animations
  enable-sounds: true          # Placement & GUI feedback sounds
  enable-particles: true       # Harvest & linked chest particles
  combat:
    max-mobs-per-minion: 5     # Alive spawned mob cap inside minion pen
    disable-mob-wandering: false # true disables wandering AI for dense mob farms

gui:
  minion-menu:                 # Remap 54-slot dashboard buttons (keep 21-25, 30-34, 39-43 clear)
    slots:
      ideal-layout: 3
      head: 4
      next-tier: 5
      skin: 10
      fuel: 19
      automated-shipping: 28
      upgrade-1: 37
      upgrade-2: 46
      collect-all: 48
      upgrade-tier: 50
      pickup: 53
```


---

## 4. Advanced: Engine & Scheduler Internals

- **Bounded Generational Priority Queue (`2.0ms` Budget):** Instead of looping blindly over every idle/sleeping minion on every tick, active loaded minions are ordered by next-due cycle inside a bounded tick queue capped at a **`2.0ms` dispatch budget per tick**. Heavily loaded islands smoothly defer excess dispatches to the next tick rather than spiking MSPT.
- **Chunk Lifecycle Auto-Pause:** Minions active only inside loaded chunks run live work cycles; unloaded chunks automatically switch over to time-segmented **offline catch-up** when a player returns.
- **Non-Ticking Entity Optimization:** Minion armor stands disable entity AI ticking and physics movement locks (`setCanMove(false)` + native equipment locks across all slots) to keep entity tick cost near zero.
