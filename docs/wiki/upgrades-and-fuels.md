---
description: "Deep guide to multi-behavior upgrades (upgrades.yml), Super Compactor 3000 strict isolation (recipes.yml), fuel speed math (fuels.yml), and Upgrade/Fuel Studios."
icon: bolt
---

# Upgrades, Compression & Fuels

Every minion has **two general Upgrade Sockets (`Slots 37 & 46`)** plus a **Fuel Socket (`Slot 19`)**, multiplying yield speed, working area, and inventory longevity dramatically.

![MinionX Upgrades Catalog GUI](.gitbook/assets/upgrades-catalog-gui.png)

---

## 1. Functional Upgrades & Processing Pipeline (`upgrades.yml`)

When a harvest cycle completes with two upgrades equipped, MinionX processes drops in a predictable order:
1. **Auto-Smelter (`AUTO_SMELTER`):** Converts raw mined/chopped drops first (`Cobblestone → Stone`, `Raw Iron → Iron Ingot`, `Oak Log → Charcoal`, `Sand → Glass`).
2. **Compactor (`COMPACTOR`):** Condenses `9` raw ingots/gems/items into `3×3` vanilla storage blocks (`9 Iron Ingots → 1 Iron Block`).
3. **Super Compactor 3000 (`SUPER_COMPACTOR`):** Batches items matching `recipes.yml` into high-tier Enchanted equivalents (`160 Cobblestone → 1 Enchanted Cobblestone`), ignoring custom-tagged RPG items unless explicitly matched.
4. **Item Spreading (`ITEM_SPREADING`):** Independently rolls bonus items from `spreading-items:` alongside every harvest (such as Diamond Spreading's `10%` Diamond chance or Bountiful Potato's multi-item drops).
5. **Speed & Area Modifiers (`SPEED_BUFF` & `EXPANDER`):** Reduce effective delay and expand reach (`5×5 → 7×7 → 9×9` max).

### Built-In Upgrades (`upgrades.yml`)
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

### Super Compactor 3000 Recipes & Anti-Swallowing Protection (`recipes.yml`)
- **Single-Behavior vs. Multi-Behavior Upgrades:** Simple upgrades use `type: <BEHAVIOR>`, whereas custom combo upgrades declare a `behaviors: [...]` list (if both are defined, `behaviors:` takes precedence; note that `AUTO_SELLER` is standalone for Slot `28`).
- **Strict Metadata Isolation:** Vanilla compression rules require **unmodified** items—items with custom names, lore, `CustomModelData`, or PDC keys are never accidentally swallowed unless you define an explicit custom item rule in `recipes.yml`.

```yaml
# plugins/MinionX/upgrades.yml & recipes.yml examples
upgrades:
  bountiful_potato:
    display-name: "&6Bountiful Potato"
    material: GOLDEN_CARROT
    behaviors:
      - ITEM_SPREADING
    spreading-items:
      - material: POTATO
        amount: 1
        chance: 0.25
      - material: BAKED_POTATO
        amount: 2
        chance: 0.05
    glow: true

compression-recipes:
  cobblestone:
    input: COBBLESTONE
    input-amount: 160
    output:
      material: COBBLESTONE
      display-name: "&aEnchanted Cobblestone"
      glow: true
```

---

## 2. Fuel System & Speed Formula (`fuels.yml`)

Placing fuel in **Slot 19** accelerates every minion action using the speed divider formula:

`effective_delay = base_action_delay / (1.0 + sum_of_speed_buffs)`

*Example:* A minion with a `10.0s` delay running a `+25%` (`0.25`) permanent fuel acts every `10.0 / 1.25 = 8.0 seconds`!

### Built-In Fuels
| Fuel ID | Speed Buff | Duration | Type & Notes |
|---|---|---|---|
| `coal` / `charcoal` | `+5%` (`0.05`) | `30m` | Temporary; stacking adds duration linearly (`4× = 2h`) |
| `enchanted_bread` | `+5%` (`0.05`) | `12h` | Temporary; protected from being eaten |
| `enchanted_charcoal` | `+20%` (`0.20`) | `1d` | Temporary |
| `solar_panel` | `+25%` (`0.25`) | `permanent` | Boosts during daytime cycles |
| `enchanted_lava_bucket` | `+25%` (`0.25`) | `permanent` | Never burns out; bucket placement blocked |
| `magma_bucket` | `+30%` (`0.30`) | `permanent` | Never burns out; bucket placement blocked |
| `plasma_bucket` | `+35%` (`0.35`) | `permanent` | Never burns out; bucket placement blocked |

{% hint style="warning" %}
`settings.destroy-temporary-fuel-on-removal` in `config.yml` (`true` by default) determines whether an active burning temporary fuel is consumed upon early removal. Permanent fuels can always be removed safely, and you cannot stack another permanent fuel over an active permanent one.
{% endhint %}

---

## 3. Configure via In-Game Studio or YAML (`fuels.yml`)

{% tabs %}
{% tab title="In-Game Studios (Upgrade & Fuel)" %}
- **Upgrade Studio (`/minion create upgrade` or `/minionx` → Slot 25):**
  - Click **Slot 4** (or press `1–9` hotbar / `F` offhand) to pick an icon, tune `CustomModelData` at **Slot 6** (`±1 / +100 / Reset`), toggle glow (`Slot 7`), or clone presets (`Slot 8`).
  - Toggle `Auto-Smelter` (`10`), cycle `Compactor Mode` (`11`), tune `Speed` (`12`), expand radius (`13`, max `+2`), or manage multi-drop bonus items in the paginated **Spreading Shelf (`Slots 18–26`: Left/Right `±5%`, Shift `±1` amount, `[Q]` delete)**. Save via **Slot 49**.
- **Fuel Studio (`/minion create fuel` or `/minionx` → Slot 23):**
  - Adjust speed via **Slots 19, 20, 24, 25** (`-10%`, `-5%`, `+5%`, `+10%`) while checking live formula math at **Slot 22**.
  - Cycle burn presets at **Slot 29** (`30m → 1h → 2h → 6h → 12h → 1d → 3d → 7d`), toggle **Permanent vs Temporary (`Slot 31`)**, toggle glint (`Slot 33`), click **Slot 53** to grab a test copy, or **Slot 49** to save straight into `fuels.yml`.
{% endtab %}

{% tab title="YAML Configuration (fuels.yml)" %}
```yaml
# plugins/MinionX/fuels.yml
fuels:
  enchanted_charcoal:
    display-name: "&aEnchanted Charcoal"
    material: CHARCOAL
    speed-buff: 0.20
    duration: "1d"            # Supports 30m, 1h, 12h, 1d, 7d, or "permanent"
    glow: true
    lore:
      - "&7Increases minion speed by &a+20%&7."
      - "&7Duration: &e1 day"
```

**Key Explanation:**
- `speed-buff`: Decimal fraction (`0.20` = `+20%`, `0.35` = `+35%`).
- `duration`: Quoted duration string (`"30m"`, `"12h"`, `"1d"`, `"7d"`, or `"permanent"`).
{% endtab %}
{% endtabs %}
