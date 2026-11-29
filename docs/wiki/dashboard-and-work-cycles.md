---
description: "Explore the 54-slot Minion Dashboard, two-phase work cycles, radius expansion, gui YAML slots, and Minion Creator Studio."
icon: gauge
---

# Interactive Dashboard & Work Cycles

When a player places a minion, it spawns with armor, tools, and a floating status nametag, then begins running predictable two-phase cycles inside its working area.

---

## 1. Interactive 54-Slot Dashboard

Right-clicking a placed minion opens its management GUI:

![Minion Dashboard GUI](.gitbook/assets/dashboard-gui.png)

```text
+----+----+----+----+----+----+----+----+----+
| -- | -- | -- |TORC|HEAD|GOLD| -- | -- | -- |  Row 1: Layout Guide, Status, Next Tier
+----+----+----+----+----+----+----+----+----+
| -- |SKIN| -- | -- | -- | -- | -- | -- | -- |  Row 2: Cosmetic Skin Slot (Slot 10)
+----+----+----+----+----+----+----+----+----+
| -- |FUEL| -- | [1]  [2]  [3]  [4]  [5] | -- |  Row 3: Fuel Socket (Slot 19) + Storage
+----+----+----+----+----+----+----+----+----+
| -- |HOPR| -- | [6]  [7]  [8]  [9] [10] | -- |  Row 4: Shipping Slot (Slot 28) + Storage
+----+----+----+----+----+----+----+----+----+
| -- |UPG1| -- |[11] [12] [13] [14] [15] | -- |  Row 5: Upgrade Slot 1 (Slot 37) + Storage
+----+----+----+----+----+----+----+----+----+
| -- |UPG2| -- |COLT| -- |QUCK| -- | -- |BEDR|  Row 6: Upgrade Slot 2 (46) + Actions
+----+----+----+----+----+----+----+----+----+
```

### Dashboard Slot Breakdown
- **Row 1 — Information & Tier Status:**
  - **Slot 3 (Ideal Layout):** Visual guide showing the required platform around the minion (`5x5` base, `7x7` with 1 Expander, `9x9` with 2 Expanders).
  - **Slot 4 (Minion Status Head):** Displays tier (`I–XII+`), action delay, storage capacity, items stored, total lifetime harvests, and status.
  - **Slot 5 (Next Tier Preview):** Shows the exact materials/items needed for the next upgrade (switches to Bedrock once at `max-tier`).
- **Column 2 — Modifiers & Automation:**
  - **Slot 10 — Skin:** Cosmetic skin overrides (`skins.yml`).
  - **Slot 19 — Fuel:** Temporary or permanent speed fuel (`fuels.yml`).
  - **Slot 28 — Automated Shipping:** Budget or Enchanted Hopper (`upgrades.yml` / `prices.yml`).
  - **Slots 37 & 46 — Upgrade Slots 1 & 2:** Compactors, Auto-Smelter, Item Spreading, Minion Expander, Flycatcher (`upgrades.yml`).
- **Center Grid (`21–25`, `30–34`, `39–43`) — Internal Storage:**
  - Holds up to **15** stacks unlocked progressively as the minion levels up (`storage-slots` in `tiers.yml`).
  - Un-unlockable slots above a custom minion's `max-tier` appear as neutral border panes rather than locked tier prompts.
- **Row 6 — Quick Actions:**
  - **Slot 48 (Collect All):** Withdraws all items from internal storage and any adjacent linked chest, and claims accumulated shipping coins.
  - **Slot 50 (Quick-Upgrade):** Consumes required upgrade items from your inventory to advance one tier.
  - **Slot 53 (Pickup Minion):** Safely returns the minion item, active fuel/upgrades/skin, and stored drops (or queues overflow in `/minion claim` if your inventory fills).

---

## 2. Two-Phase Work Cycles & Radius

1. **Generation Phase:** Places ore/block (`MINER`), tills & plants crops (`FARMING`), grows saplings/logs (`FORAGING`), or spawns mobs (`COMBAT`).
2. **Harvest Phase:** Harvests ready targets and deposits drops (after applying Auto-Smelter, Compactor/Super Compactor, and Item Spreading modifiers) into internal storage, linked chests, or shipping overflow.

```mermaid
flowchart LR
    G["Generation Phase (Block, Crop, Tree, or Mob)"] --> C{"Target Ready Inside Bounds?"}
    C -- No --> P["Pause & Show Range Status"]
    C -- Yes --> H["Harvest Target & Apply Auto-Smelter / Spreading"]
    H --> K["Compactor / Super Compactor 3000"]
    K --> S["Route to Storage, Linked Chest, or Hopper"]
```

### Area & Mob Protections
- **Working Area Cap:** Base radius is `2` (`5x5`). Each Minion Expander adds `+1` radius up to `settings.max-working-radius: 4` (`9x9` max), keeping farmland hydrated and avoiding unloaded chunk spillover.
- **Undead Daylight Protection:** Minion-spawned undead mobs (`ZOMBIE`, `SKELETON`, etc.) are protected from sunlight burning without helmets.
- **Target Scanning & Manual Gathering:** If mobs wander out of range, the minion pauses safely (`No Mobs in Range!`) while keeping those entities tracked. Players who kill minion mobs or mine minion blocks manually still receive normal drops and XP.
- **Pickup Safety:** Picking up a minion leaves placed blocks and living entities in the world safely.

---

## 3. Configure via In-Game Studio or YAML (`config.yml`)

{% tabs %}
{% tab title="In-Game Studio" %}
To create new minion archetypes, change target blocks/mobs, or preview layout rules live in-game:

1. Run **`/minionx`** (or **`/minion create`**) to open the **MinionX Operator Hub**.
2. Click the **Minion Creator Studio** icon (**Anvil, Slot 19**).
3. Choose an archetype (`MINER`, `FARMING`, `FORAGING`, or `COMBAT`), assign its target block/crop/sapling or mob (**Slot 10** accepts Spawn Eggs or chat-entered MythicMobs IDs), drop in tools and loot items, and save directly into `minions.yml`.
{% endtab %}

{% tab title="YAML Configuration (config.yml)" %}
Server owners can adjust timing, player limits, working radius, combat AI, and every GUI slot index in `config.yml`:

```yaml
settings:
  tick-interval: 1             # AI scheduler check cadence in ticks (1 = 20 checks/sec)
  auto-save-interval: 6000     # Periodic save interval in ticks (6000 = 5 minutes)
  max-minions-per-player: 5    # Default placement cap (-1 = unlimited)
  max-working-radius: 4        # Max radius: 2 (5x5 base), 3 (7x7), 4 (9x9)
  enable-animations: true      # Arm swings and placement/harvest animations
  enable-sounds: true          # Placement and interaction sound effects
  enable-particles: true       # Action and chest-link particle effects

  combat:
    max-mobs-per-minion: 5     # Alive mob cap per combat minion inside its pen
    disable-mob-wandering: false # Set true to freeze mob AI wandering for lower entity lag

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
- `settings.max-working-radius`: Caps minion reach to `4` blocks (`9x9`). Keeping `4` preserves vanilla 4-block water hydration for crop farms and prevents harvesting outside claimed chunks.
- `settings.combat.disable-mob-wandering`: Turning this `true` disables pathfinding AI on spawned mobs so high-density mob farms consume minimal CPU.
- `gui.minion-menu.slots`: Maps each control button (`0`–`53`) in the 6-row dashboard inventory. Keep `storage` slots outside modifier slots if you customize positions.
{% endtab %}
{% endtabs %}
