---
description: "How to create custom minions in-game and via minions.yml, then explore all 4 archetypes (Mining, Farming, Foraging, Combat), 54-slot dashboard controls, and config.yml slots."
icon: gauge
---

# Interactive Dashboard & Creating Custom Minions

Every placed minion acts as an autonomous armor-stand worker with tier-scaled equipment, floating status feedback, and a **54-slot interactive dashboard** accessible by right-clicking the minion.

![Minion Dashboard GUI](.gitbook/assets/dashboard-gui.png)

---

## 1. How to Create a New Custom Minion

MinionX lets you build brand-new minions—for vanilla ores, crops, trees, livestock, vanilla mobs, or custom **MythicMobs** bosses—either visually inside **Minion Creator Studio** or declaratively in `minions.yml`.

{% tabs %}
{% tab title="In-Game Studio (/minion create)" %}
Build, equip, price, and test a new minion without leaving Minecraft:

1. Run **`/minion create`** *(or **`/minionx`** → **Minion Creator Studio**, Anvil in **Slot 19**).*
2. **Name & ID (`Slot 2` — Name Tag):** Click to set the internal lowercase YAML ID *(e.g. `void_crystal`)* and colored display name *(e.g. `&5Void Crystal`)*.
3. **Choose Archetype (`Slot 6`):** Click to cycle between `MINER`, `FARMING`, `FORAGING`, and `COMBAT`.
4. **Pick Working Target (`Slot 10`):**
   - **`MINER` / `FARMING` Crops / `FORAGING`:** Hold your target block, crop, or sapling/log on your cursor and click **Slot 10** *(for Foraging, pair `target-sapling` and `target-log` in YAML if mixing custom types)*.
   - **`COMBAT` or Animal `FARMING`:** Left-click **Slot 10** to cycle common mobs, Right-click to type any Vanilla Entity or **MythicMobs** internal ID in chat, Shift-click to open the visual Mob Selector, or click with any Spawn Egg on your cursor.
5. **Configure Multi-Drop Loot & Held Tool (`Slots 12, 13, 24`):**
   - Pick up any vanilla item or custom RPG item *(from **ItemsAdder**, **MMOItems**, **Oraxen**, **EcoItems**, or **Nexo**)* on your cursor and click **Slot 12** *(primary drop)* or **Slot 13** *(bonus drop)* to clone its exact metadata, display name, lore, `CustomModelData`, and NBT tags.
   - Click **Slot 24** with a tool or weapon *(such as a Netherite Pickaxe or custom RPG blade)* to set the minion's held hand item.
6. **Set Visuals & Tier Progression (`Slots 15, 16, 25, 33`):**
   - Set armor material & Hex/RGB leather tint at **Slot 16**.
   - Click **Slot 15** with any Player Head to apply a skull texture, or **Shift-click Slot 15** to copy a 12-tier progressive head family in one step.
   - Toggle **Multi-Tier Style Mode (`Slot 25`)** and step across **Slot 33 (`Tier Carousel`)** to assign distinct heads/armor per tier.
7. **Balance Delay, Storage & Tier Cap (`Slots 19, 21, 22, 34`):**
   - **Slot 19:** Adjust Tier 1 base delay *(Left/Right `±1.0s`, Shift `±0.1s`)*.
   - **Slot 21:** Set Harvest XP/skill weight.
   - **Slot 22:** Pick starting storage slots (`1–15`).
   - **Slot 34:** Set individual `max-tier` *(e.g. cap a mid-game minion at Tier `7`)*.
8. **Save & Test (`Slot 49`):** Click **Save & Deploy (`Slot 49`)** to write your new minion straight into `plugins/MinionX/minions.yml`, then run `/minion give <player> minion <id> [tier]` *(or pull it from **Admin Starter Kits** / **Minions Catalog** in `/minionx`)* to place and test immediately.
{% endtab %}

{% tab title="YAML Recipe (minions.yml + config.yml)" %}
Add any new entry under `custom-minions:` in `plugins/MinionX/minions.yml`, then run **`/minion reload`** and test with `/minion give <player> minion void_crystal 1`:

```yaml
# plugins/MinionX/minions.yml
custom-minions:
  void_crystal:
    display-name: "&5Void Crystal"
    archetype: MINING              # MINING, FARMING, FORAGING, or COMBAT
    target-block: AMETHYST_BLOCK   # Mining: target-block | Farming: target-crop or target-mob
                                   # Foraging: target-sapling + target-log | Combat: target-mob
    held-tool: NETHERITE_PICKAXE
    armor-material: LEATHER        # LEATHER, CHAINMAIL, IRON, GOLD, DIAMOND, NETHERITE
    armor-color: "#7C3AED"         # Hex (#RRGGBB) or RGB (124,58,237) for LEATHER
    max-tier: 7                    # Optional cap overriding global tiers.yml max
    drops:
      - material: AMETHYST_SHARD
        amount: 2
        chance: 1.0                # 100% primary drop
      - material: ECHO_SHARD
        amount: 1
        chance: 0.15               # 15% rare custom drop
        display-name: "&dCharged Void Shard"
        custom-model-data: 4001
        glow: true
        pdc-key: "minionx:drop"
        pdc-value: "void_shard"
```

```yaml
# plugins/MinionX/config.yml (Global dashboard & work cycle settings)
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

**Archetype Target Keys Cheat Sheet:**
- **`MINING`:** `target-block: <MATERIAL>` *(e.g., `ANCIENT_DEBRIS`, `AMETHYST_CLUSTER`, `OBSIDIAN`)*
- **`FARMING` Crops:** `target-crop: <MATERIAL>` *(e.g., `WHEAT`, `CARROTS`, `POTATOES`, `PUMPKIN`, `MELON`, `SUGAR_CANE`, `CACTUS`, `NETHER_WART`, `RED_MUSHROOM`, `BROWN_MUSHROOM`)*
- **`FARMING` Livestock:** `target-mob: <COW|PIG|SHEEP|CHICKEN|RABBIT>`
- **`FORAGING`:** `target-sapling: <MATERIAL>` + `target-log: <MATERIAL>` *(e.g., `CHERRY_SAPLING` + `CHERRY_LOG`)*
- **`COMBAT`:** `target-mob: <VANILLA_ENTITY_OR_MYTHICMOBS_ID>` *(e.g., `BLAZE`, `WARDEN`, or `"SkeletalKnight"`)*
{% endtab %}
{% endtabs %}

---

## 2. Included Archetypes & Two-Phase Work Cycles

Out of the box, MinionX ships **`37` classic minions** plus **`3` multi-item showcases** (`amethyst`, `spider_example`, `ruby_minion`) across all 4 archetypes. Every minion alternates deterministically between **Generation** and **Harvest** inside its working boundary:

```mermaid
flowchart LR
    G["Generation Phase (Block, Crop, Tree, or Mob)"] --> C{"Target Ready Inside Bounds?"}
    C -- No --> P["Pause & Show Range Status"]
    C -- Yes --> H["Harvest Target & Apply Auto-Smelter / Spreading"]
    H --> K["Compactor / Super Compactor 3000"]
    K --> S["Route to Storage, Linked Chest, or Hopper"]
```

### How Each Built-In Archetype Operates
- **`MINER` (`17` Mining Defaults + Examples):** Places ore or stone blocks on open floor tiles inside its zone, then mines mature tiles into drops (`cobblestone`, `coal`, `iron`, `gold`, `diamond`, `emerald`, `lapis`, `redstone`, `quartz`, `obsidian`, `glowstone`, `gravel`, `ice`, `sand`, `end_stone`, `netherite`, `clay`, plus multi-drop `amethyst` and `ruby_minion`).
- **`FARMING` (`10` Crop & Animal Defaults):** Tills farmland and harvests crops (`wheat`, `carrot`, `potato`, `pumpkin`, `melon`, `sugar_cane`, `cactus`, `nether_wart`, `mushroom`), **or** spawns/harvests livestock (`cow`, `pig`, `sheep`, `chicken`, `rabbit`).
- **`FORAGING` (`6` Tree Defaults):** Plants saplings across its floor grid, grows trees cleanly, and fells wood logs from root to canopy (`oak`, `birch`, `spruce`, `jungle`, `acacia`, `dark_oak`).
- **`COMBAT` (`7` Mob Defaults + Showcase):** Spawns vanilla mobs or MythicMobs inside its pen up to `settings.combat.max-mobs-per-minion` (`5` default), slays them with its held weapon, and harvests multi-drop loot tables (`zombie`, `skeleton`, `spider`, `creeper`, `enderman`, `blaze`, `slime`, plus `spider_example`).

### Working Area Rules & Edge-Case Protections
- **Radius Limits (`5×5` → `7×7` → `9×9`):** Default base area is `5×5` (`radius: 2`). One Minion Expander expands it to `7×7` (`radius: 3`), and two Expanders hit the hard cap of `9×9` (`settings.max-working-radius: 4`). Capping at `4` preserves vanilla crop water hydration and prevents spilling across claim borders.
- **Daylight Fire Immunity:** Combat-spawned undead mobs (`ZOMBIE`, `SKELETON`, etc.) never burn in daylight.
- **Range & Obstruction Statuses:** If spawned mobs are knocked outside the working area, the minion avoids over-spawning and pauses cleanly with `No Mobs in Range!`; blocked tiles display `Partially Obstructed`.
- **Automatic Resume from `FULL`:** Adding linked storage, installing a valid compression upgrade or Automated Shipping hopper, upgrading the minion's tier to unlock more slots, or taking items out of a linked chest immediately clears `FULL` and resumes the work cycle automatically.

---

## 3. Interactive 54-Slot Dashboard Reference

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
- **Bottom Action Row (`48, 50, 53`):** **Slot 48 (`Collect All`)** drains internal slots and any linked external chest, grants Skill XP & Collections, and pays out accumulated hopper coins; **Slot 50 (`Quick-Upgrade`)** consumes tier requirements (or locks cleanly to Bedrock at `max-tier`); **Slot 53 (`Pickup Minion`)** returns the minion and all gear/loot with automatic overflow protection via `/minion claim`.
