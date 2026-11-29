---
description: "How to create custom multi-behavior upgrades, Super Compactor recipes (recipes.yml), and custom fuels (fuels.yml), plus built-in items and live FULL auto-resume."
icon: bolt
---

# Upgrades, Compression Recipes & Fuels

Every minion has **two general Upgrade Sockets (`Slots 37 & 46`)** plus a **Fuel Socket (`Slot 19`)** to combine smelting, compression, bonus item spreading, area expansion, and speed scaling.

![MinionX Upgrades Catalog GUI](.gitbook/assets/upgrades-catalog-gui.png)

---

## 1. How to Create Custom Functional Upgrades (`upgrades.yml`)

Instead of limiting you to single-effect upgrades, MinionX lets any custom upgrade combine multiple behaviors at once (such as **Super Compactor + +15% Speed + Custom Bonus Gem Spreading**) using **Upgrade Studio** or `upgrades.yml`.

{% tabs %}
{% tab title="In-Game Studio (/minion create upgrade)" %}
1. Run **`/minion create upgrade`** *(or **`/minionx`** → **Upgrade Studio**, Smithing Table in **Slot 25**).*
2. **Pick Item Icon & Model (`Slots 4, 6, 7, 8`):**
   - Click **Slot 4** with your target item (or press `1–9` / `F` offhand) to set material, display name, and lore.
   - Tune `CustomModelData` at **Slot 6** (`±1 / +100 / Reset`), toggle glint at **Slot 7**, or load/clone an existing upgrade preset from **Slot 8**.
3. **Combine Upgrade Behaviors (`Slots 10–14`):**
   - **Slot 10:** Toggle **Auto-Smelter** (`AUTO_SMELTER`).
   - **Slot 11:** Cycle **Compactor Mode** (`NONE -> COMPACTOR -> SUPER_COMPACTOR`).
   - **Slot 12:** Tune passive **Speed Buff** (`SPEED_BUFF`, `±5%`).
   - **Slot 13:** Expand working radius (`EXPANDER`, `+1` to `+2` blocks up to the `9×9` server cap).
   - **Slot 14:** Only use for **Slot 28** Automated Shipping hoppers (`AUTO_SELLER` automatically clears general utility behaviors).
4. **Configure Multi-Drop Spreading (`Slots 18–26` Paginated Shelf):**
   - Hold any bonus item *(vanilla ore, custom `CustomModelData` gem, or plugin item)* on your cursor and drop it onto the **Spreading Shelf** to add `ITEM_SPREADING`.
   - Adjust drop chances (`Left/Right ±5%`), adjust quantities (`Shift-click ±1`), or press **`[Q]` Drop** to remove entries.
5. **Save & Test (`Slot 49`):** Click **Save (`Slot 49`)** to append straight to `upgrades.yml`, then run `/minion give <player> arcane_core` to test it inside Slot `37` or `46`.
{% endtab %}

{% tab title="YAML Configuration (upgrades.yml)" %}
Use `type: <BEHAVIOR>` for single-function items, or `behaviors: [...]` to combine any general behaviors in `plugins/MinionX/upgrades.yml` (if both exist, `behaviors:` wins; run `/minion reload` after editing):

```yaml
# plugins/MinionX/upgrades.yml
upgrades:
  arcane_core:
    display-name: "&dArcane Harvester Core"
    material: AMETHYST_CLUSTER
    custom-model-data: 3020
    behaviors:
      - SUPER_COMPACTOR      # Compresses items via recipes.yml
      - SPEED_BUFF           # Applies speed-buff multiplier
      - EXPANDER             # Expands working area (+1 radius -> 7x7)
      - ITEM_SPREADING       # Rolls bonus custom drops below
    speed-buff: 0.15         # +15% passive speed
    area-expansion: 1        # +1 radius (max effective 9x9)
    glow: true
    spreading-items:
      - material: DIAMOND
        amount: 1
        chance: 0.10         # 10% chance per harvest
      - material: AMETHYST_SHARD
        amount: 1
        chance: 0.05
        display-name: "&dArcane Essence"
        pdc-key: "minionx:drop"
        pdc-value: "arcane_essence"
    lore:
      - "&7Compacts drops, expands area to &e7x7&7,"
      - "&7boosts speed by &a+15%&7, and finds &dGems&7!"
```

**Available Behavior Flags:**
- `AUTO_SMELTER` — Smelts raw ores, stone, logs, sand, and food automatically.
- `COMPACTOR` — Condenses `9` matching items into `3×3` storage blocks.
- `SUPER_COMPACTOR` — Compresses bulk drops matching `recipes.yml` (`160 → 1` default).
- `ITEM_SPREADING` — Rolls every entry inside `spreading-items:`.
- `SPEED_BUFF` — Multiplies minion action speed using `speed-buff:`.
- `EXPANDER` — Increases working radius by `area-expansion:` blocks.
- `AUTO_SELLER` — Dedicated to **Slot 28** Automated Shipping Hoppers (`sell-ratio:`).
{% endtab %}
{% endtabs %}

---

## 2. How to Create Custom Compression Recipes (`recipes.yml`)

When a **Super Compactor 3000** (or any custom upgrade containing `SUPER_COMPACTOR`) is equipped, MinionX consults `plugins/MinionX/recipes.yml`. Unmodified vanilla items **never** swallow your custom-named or PDC-tagged RPG drops unless you add an explicit custom rule matching their metadata.

```yaml
# plugins/MinionX/recipes.yml
compression-recipes:
  # 1. Standard Vanilla Recipe
  cobblestone:
    input: COBBLESTONE
    input-amount: 160
    output:
      material: COBBLESTONE
      display-name: "&aEnchanted Cobblestone"
      glow: true

  # 2. Custom RPG / Plugin Item Recipe (Strict Metadata Isolation)
  void_shard_compressed:
    input:
      material: ECHO_SHARD             # Or hook like "itemsadder:custom_ore"
      custom-model-data: 4001
      display-name: "&dCharged Void Shard"
      pdc-key: "minionx:drop"
      pdc-value: "void_shard"
    input-amount: 160
    output:
      material: ECHO_SHARD
      custom-model-data: 4002
      display-name: "&5Enchanted Void Shard"
      lore:
        - "&7Condensed from 160 Charged Void Shards"
      glow: true
      pdc-key: "minionx:compressed"
      pdc-value: "enchanted_void_shard"
```

---

## 3. Built-In Upgrades, Pipeline Order & Live `FULL` Auto-Resume

### Execution Pipeline Order
1. **Auto-Smelter (`AUTO_SMELTER`):** Smelts raw drops first (`Cobblestone → Stone`, `Raw Iron → Iron Ingot`, `Oak Log → Charcoal`).
2. **Compactor (`COMPACTOR`):** Condenses `9` items into `3×3` vanilla blocks (`9 Iron Ingots → 1 Iron Block`).
3. **Super Compactor 3000 (`SUPER_COMPACTOR`):** Batches bulk stacks matching `recipes.yml` into Enchanted items (`160 Cobblestone → 1 Enchanted Cobblestone`).
4. **Item Spreading (`ITEM_SPREADING`):** Independently rolls `spreading-items:` alongside harvests.
5. **Speed & Area Modifiers (`SPEED_BUFF` & `EXPANDER`):** Shorten action delay and expand footprint (`5×5 → 7×7 → 9×9` cap).

### Built-In Included Upgrades (`upgrades.yml`)
| Upgrade ID | Behaviors | Effect |
|---|---|---|
| `auto_smelter` | `AUTO_SMELTER` | Instant smelting on harvest |
| `compactor` | `COMPACTOR` | `9 → 1` block compression |
| `super_compactor` | `SUPER_COMPACTOR` | `160 → 1` enchanted compression (`recipes.yml`) |
| `diamond_spreading` | `ITEM_SPREADING` | `10%` bonus Diamond on harvests |
| `potato_spreading` | `ITEM_SPREADING` | `10%` bonus Potato on harvests |
| `bountiful_potato` | `ITEM_SPREADING` | Multi-roll Potato (`25%`), Poisonous (`10%`), `2x` Baked (`5%`) |
| `minion_expander` | `SPEED_BUFF` + `EXPANDER` | `+5%` speed & `+1` radius (`5×5` → `7×7` → `9×9` max) |
| `flycatcher` | `SPEED_BUFF` | `+20%` passive speed |
| `hyper_catalyst` | `SPEED_BUFF` | `+40%` passive speed |

### Smart Capacity Wake on `FULL` Minions
- **Installing Built-In or Custom Compactors / Smelters (`COMPACTOR`, `SUPER_COMPACTOR`, `AUTO_SMELTER`):** Inserting a compressing upgrade into **Slot 37** or **Slot 46** on a `FULL` sleeping minion immediately runs compression across existing inventory first—if slots open up (or an equipped shipping hopper can sell the compressed output), `(Full)` clears right away and the minion wakes cleanly.
- **Equipping Pure Speed/Area Upgrades (`SPEED_BUFF`, `EXPANDER`, `ITEM_SPREADING`) While Still Full:** If the minion remains genuinely full with no free chest slots and no active shipping hopper, MinionX keeps its `FULL` status intact cleanly instead of flickering `Working -> Full`.

---

## 4. How to Create Custom Fuels (`fuels.yml`) & Built-In Fuels

Fuel equipped in **Slot 19** accelerates every minion action using the additive speed divider formula:

`effective_delay = base_action_delay / (1.0 + sum_of_speed_buffs)`

*Example:* A `10.0s` delay minion equipped with a `+25%` (`0.25`) fuel acts every `10.0 / 1.25 = 8.0 seconds`.

{% tabs %}
{% tab title="In-Game Fuel Studio (/minion create fuel)" %}
1. Run **`/minion create fuel`** *(or **`/minionx`** → **Fuel Studio**, Blaze Powder in **Slot 23**).*
2. Set ID, Display Name, Material icon, and `CustomModelData`.
3. **Adjust Speed Buff (`Slots 19, 20, 24, 25`):** Click `-10%`, `-5%`, `+5%`, or `+10%` while previewing the calculated delay math live in **Slot 22**.
4. **Choose Duration or Permanent (`Slots 29 & 31`):** Cycle burn duration presets (`30m → 1h → 2h → 6h → 12h → 1d → 3d → 7d`) at **Slot 29**, or toggle **Permanent vs Temporary** at **Slot 31**.
5. **Save & Test (`Slots 49 & 53`):** Click **Slot 53** to spawn a live test item into your inventory, or **Slot 49** to write directly into `plugins/MinionX/fuels.yml` *(give anytime with `/minion give <player> plasma_cell`)*.
{% endtab %}

{% tab title="YAML Configuration (fuels.yml)" %}
```yaml
# plugins/MinionX/fuels.yml
fuels:
  plasma_cell:
    display-name: "&bPlasma Fuel Cell"
    material: NETHER_STAR
    speed-buff: 0.45          # +45% speed multiplier
    duration: "3d"            # Supports "30m", "1h", "12h", "1d", "7d", or "permanent"
    glow: true
    lore:
      - "&7Boosts minion action speed by &a+45%&7."
      - "&7Duration: &e3 days"
```
{% endtab %}
{% endtabs %}

### Built-In Included Fuels (`fuels.yml`)
| Fuel ID | Speed Buff | Duration | Type & Notes |
|---|---|---|---|
| `coal` / `charcoal` | `+5%` (`0.05`) | `30m` | Temporary; stacking matching fuel adds burn time linearly (`4× = 2h`) |
| `enchanted_bread` | `+5%` (`0.05`) | `12h` | Temporary; protected from being eaten |
| `enchanted_charcoal` | `+20%` (`0.20`) | `1d` | Temporary |
| `solar_panel` | `+25%` (`0.25`) | `permanent` | Boosts during daytime cycles |
| `enchanted_lava_bucket` | `+25%` (`0.25`) | `permanent` | Never burns out; liquid placement blocked |
| `magma_bucket` | `+30%` (`0.30`) | `permanent` | Never burns out; liquid placement blocked |
| `plasma_bucket` | `+35%` (`0.35`) | `permanent` | Never burns out; liquid placement blocked |

{% hint style="warning" %}
`settings.destroy-temporary-fuel-on-removal` in `config.yml` (`true` by default) determines whether removing an active burning temporary fuel destroys it cleanly or drops it back. Permanent fuels are always safe to swap or remove.
{% endhint %}
