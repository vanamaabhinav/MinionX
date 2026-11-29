---
description: "Deep dive into the 54-slot Minion Dashboard, all 4 minion archetypes (Mining, Farming, Foraging, Combat), 5x5 to 9x9 area caps, config.yml slots, and Minion Creator Studio."
icon: gauge
---

# Interactive Dashboard & Work Cycles

Every placed minion acts as an autonomous armor-stand worker with tier-scaled equipment, floating status feedback, and a **54-slot interactive dashboard** accessible by right-clicking the minion.

![Minion Dashboard GUI](.gitbook/assets/dashboard-gui.png)

---

## 1. Interactive 54-Slot Dashboard Layout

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

### Slot-by-Slot Player Controls
- **Top Row (Status & Progression):**
  - **Slot 3 (Ideal Layout Guide):** Previews the required flat platform footprint (`5×5` base, `7×7` with 1 Expander, `9×9` with 2 Expanders) and highlights blocked/unready tiles.
  - **Slot 4 (Minion Status Head):** Displays live tier (`I–XII+`), effective action cooldown (`seconds`), internal storage usage (`stored / capacity`), total lifetime items harvested, and status (`Working`, `Full`, `Partially Obstructed`, `No Mobs in Range`).
  - **Slot 5 (Next Tier Preview):** Shows exact material amounts or multi-item ingredients required for the next upgrade. Once at `max-tier`, switches cleanly to show maximum level reached.
- **Left Column (Sockets & Automation — Column 2):**
  - **Slot 10 — Cosmetic Skin:** Insert or retrieve cosmetic skin items (`skins.yml`).
  - **Slot 19 — Fuel Socket:** Equip temporary burn fuels or permanent speed fuels (`fuels.yml`). Stacking matching temporary fuels adds burn time linearly; retrieving active temporary fuel obeys `settings.destroy-temporary-fuel-on-removal`.
  - **Slot 28 — Automated Shipping:** Equip Budget (`50%`) or Enchanted (`90%`) Hoppers (`prices.yml`). Left-click collects stored overflow coins; Shift-click retrieves the hopper + coins safely.
  - **Slots 37 & 46 — Upgrade Slots 1 & 2:** Socket functional upgrades (`upgrades.yml`) such as Super Compactor 3000, Auto-Smelter, Diamond Spreading, Minion Expander, or Flycatcher.
- **Center Storage Grid (`Slots 21–25`, `30–34`, `39–43` — 15 Slots):**
  - Slots unlock progressively according to `storage-slots` in `tiers.yml` (or per-minion overrides). Locked slots indicate the next unlock tier; unreachable slots beyond a custom `max-tier` stay blank neutral borders.
- **Bottom Action Row:**
  - **Slot 48 (`Collect All`):** Moves all stored stacks from internal storage **and** any adjacent linked storage chest into your inventory, credits RPG Skill XP & Collections, and claims accumulated shipping hopper coins in one click.
  - **Slot 50 (`Quick-Upgrade`):** Checks your inventory for required tier items and upgrades the minion immediately (turns to Bedrock at `max-tier`).
  - **Slot 53 (`Pickup Minion`):** Safely collects the minion token, skin, fuel, upgrades, shipping hopper, coins, and items. Anything overflowing your inventory goes into your `/minion claim` escrow queue.

---

## 2. Archetypes & Two-Phase Work Cycles

Every minion alternates deterministically between **Generation** and **Harvest** inside its working boundary:

```mermaid
flowchart LR
    G["Generation Phase (Block, Crop, Tree, or Mob)"] --> C{"Target Ready Inside Bounds?"}
    C -- No --> P["Pause & Show Range Status"]
    C -- Yes --> H["Harvest Target & Apply Auto-Smelter / Spreading"]
    H --> K["Compactor / Super Compactor 3000"]
    K --> S["Route to Storage, Linked Chest, or Hopper"]
```

### How Each of the 4 Archetypes Works
- **`MINER` (`target-block`):** Places ore or stone blocks on open floor tiles inside its zone, then mines mature tiles into drops.
- **`FARMING` (Crops & Animal Husbandry):** Tills farmland, maintains crop growth (Wheat, Carrot, Potato, Pumpkin, Melon, Sugar Cane, Cactus, Nether Wart, Mushrooms), **or** spawns/harvests livestock (`COW`, `PIG`, `SHEEP`, `CHICKEN`, `RABBIT`) when `target-mob` is set.
- **`FORAGING` (`target-sapling` & `target-log`):** Plants saplings across its floor grid, grows trees, and fells wood logs cleanly from root to canopy.
- **`COMBAT` (`target-mob`):** Spawns vanilla mobs or **MythicMobs** inside its pen up to `settings.combat.max-mobs-per-minion` (`5` default), slays them with its held weapon, and harvests multi-drop loot tables.

### Working Area Rules & Edge-Case Protections
- **Radius Limits (`5×5` → `7×7` → `9×9`):** Default base area is `5×5` (radius `2`). One Minion Expander grows it to `7×7` (radius `3`), and two Expanders reach the hard cap of `9×9` (`settings.max-working-radius: 4`). Capping at `4` keeps vanilla water hydration working for `FARMING` crops and prevents crossing chunk/claim lines.
- **Daylight Fire Immunity:** Combat-spawned undead mobs (`ZOMBIE`, `SKELETON`, etc.) are protected from sunlight combustion via event interception without needing helmets.
- **Range & Obstruction Feedback:** If spawned mobs are knocked outside the working area, the minion avoids over-spawning and pauses cleanly with `No Mobs in Range!` while continuing to track those living mobs; if floor tiles are blocked, it shows `Partially Obstructed`.
- **Manual Player Gathering & Dismantling:** Players who kill minion mobs or break minion blocks manually receive normal drops and XP; picking up a minion never deletes already-placed blocks or surviving mobs.

---

## 3. Configure via In-Game Studio or YAML (`config.yml`)

{% tabs %}
{% tab title="In-Game Studio (Minion Creator)" %}
Design or customize archetypes, tools, drops, and base delays without editing YAML:

1. Run **`/minionx`** (or **`/minion create`**) and click **Minion Creator Studio (Anvil, Slot 19)**.
2. **Identity & Archetype:** Click **Slot 2** (`Name Tag`) to set ID & colored Display Name; click **Slot 6** to cycle `MINER`, `COMBAT`, `FORAGING`, and `FARMING`.
3. **Target (`Slot 10`):** Drop any block/log/crop on cursor—or for Combat/Husbandry, Left-click to cycle, Right-click to type a Vanilla/MythicMob ID, Shift-click to browse all mobs, or click with any Spawn Egg.
4. **Loot & Equipment (`Slots 12, 13, 15, 16, 24`):** Cursor-click custom items onto Slots `12`/`13` (drops) and `24` (hand tool), set armor/RGB (`16`), and head textures (`15` — Shift-click for 12-tier families).
5. **Base Stats & Caps (`Slots 19, 21, 22, 34`):** Set action delay (`19`: Left/Right `±1.0s`, Shift `±0.1s`), Harvest XP (`21`), Storage (`22`: `1–15`), and `max-tier` (`34`), then click **Save & Deploy (Slot 49)** to persist straight into `minions.yml`.
{% endtab %}

{% tab title="YAML Configuration (config.yml)" %}
```yaml
# plugins/MinionX/config.yml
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
  head-lore:
    - "&7Current Tier: &e%tier_roman%"
    - "&7Time Between Actions: &a%delay%s"
    - "&7Max Storage: &e%capacity% items"
    - "&7Total Harvested: &e%harvested%"
    - "&7Items Stored: &f%stored% &7/ &e%capacity%"
    - "&7Status: %status%"
  minion-menu:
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

**Key Explanation:**
- `settings.combat.disable-mob-wandering`: Setting `true` stops pathfinding AI on spawned mobs, significantly cutting CPU tick usage in crowded grinding areas.
- `gui.minion-menu.slots`: Every control button index (`0–53`) is remappable; keep storage slots (`21–25`, `30–34`, `39–43`) clear of button overrides.
{% endtab %}
{% endtabs %}
