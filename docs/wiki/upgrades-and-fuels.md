---
description: "Configure Super Compactor 3000, multi-behavior upgrades (upgrades.yml), temporary & permanent fuels (fuels.yml), and Upgrade/Fuel Studios."
icon: bolt
---

# Upgrades, Compression & Fuels

Minions become faster and smarter through **Upgrades** (equipped in **Slots 37 & 46**) and **Fuels** (equipped in **Slot 19**).

![MinionX Upgrades Catalog GUI](.gitbook/assets/upgrades-catalog-gui.png)

---

## 1. Functional Upgrades (`upgrades.yml` & `recipes.yml`)

Upgrades placed into **Slot 37** and **Slot 46** modify how a minion processes, compresses, expands, or speeds up harvests.

### Built-In Upgrades
- **Super Compactor 3000 (`super_compactor`):** Condenses raw drops into enchanted items from `recipes.yml` (such as `160` Cobblestone → `1` Enchanted Cobblestone) while protecting custom-named RPG items.
- **Compactor (`compactor`):** Compacts `9` raw items into `3×3` vanilla blocks (such as `9` Iron Ingots → `1` Iron Block).
- **Auto-Smelter (`auto_smelter`):** Smelts harvested ores/materials immediately (Cobblestone → Stone, Raw Iron → Iron Ingot, Logs → Charcoal, Sand → Glass).
- **Diamond / Bonus Item Spreading (`diamond_spreading`, `potato_spreading`, `bountiful_potato`):** Rolls extra bonus items on harvests (for example, `10%` Diamond or multi-item potato drops).
- **Minion Expander (`minion_expander`):** Combines `EXPANDER` (`+1` block radius: `5×5` → `7×7` → `9×9` max) with `SPEED_BUFF` (`+5%` speed).
- **Flycatcher (`flycatcher`) & Hyper Catalyst (`hyper_catalyst`):** Pure passive speed boosters (`+20%` and `+40%`).

### Config Snippet & Syntax (`upgrades.yml` & `recipes.yml`)

An upgrade can use either `type: <BEHAVIOR>` (single role) or `behaviors: [...]` (combined functions in one item):

```yaml
# plugins/MinionX/upgrades.yml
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

  minion_expander:
    display-name: "&aMinion Expander"
    material: PISTON
    behaviors:
      - SPEED_BUFF
      - EXPANDER
    speed-buff: 0.05
    area-expansion: 1
    glow: true
```

```yaml
# plugins/MinionX/recipes.yml (used by Super Compactor 3000)
compression-recipes:
  cobblestone:
    input: COBBLESTONE
    input-amount: 160
    output:
      material: COBBLESTONE
      display-name: "&aEnchanted Cobblestone"
      glow: true
```

**Key Explanation:**
- `behaviors`: Supported enums are `AUTO_SMELTER`, `COMPACTOR`, `SUPER_COMPACTOR`, `ITEM_SPREADING`, `SPEED_BUFF`, `EXPANDER`, and standalone `AUTO_SELLER` (Slot 28).
- `spreading-items`: Accepts multiple bonus drop rules per upgrade, each with `material`, `amount`, and `chance` (`0.0`–`1.0`).
- `compression-recipes.<id>`: Custom items can also match by `custom-model-data`, `display-name`, `pdc-key`/`pdc-value`, or external plugin hook (`item:`).

---

## 2. Fuels (`fuels.yml`)

Placing fuel into **Slot 19** reduces a minion's action delay using the formula:
`effective_delay = base_action_delay / (1.0 + speed_buff)`

For example, a minion with a `10.0s` delay and a `+25%` (`0.25`) fuel acts every `8.0` seconds.

### Built-In Fuels
- **Temporary Fuels** *(stacking multiple adds duration linearly; e.g., `4× Coal` = `2 hours`)*:
  - **Coal (`coal`) / Charcoal (`charcoal`):** `+5%` speed for `30m`.
  - **Enchanted Bread (`enchanted_bread`):** `+5%` speed for `12h`.
  - **Enchanted Charcoal (`enchanted_charcoal`):** `+20%` speed for `1d`.
- **Permanent Fuels** *(never expire; safely retrievable anytime)*:
  - **Solar Panel (`solar_panel`):** `+25%` speed during daytime (`permanent`).
  - **Enchanted Lava Bucket (`enchanted_lava_bucket`):** `+25%` speed (`permanent`).
  - **Magma Bucket (`magma_bucket`):** `+30%` speed (`permanent`).
  - **Plasma Bucket (`plasma_bucket`):** `+35%` speed (`permanent`).

{% hint style="warning" %}
`settings.destroy-temporary-fuel-on-removal` in `config.yml` (`true` by default) determines whether actively burning temporary fuel burns out or returns when manually removed. Permanent fuels always return safely, and fuel items cannot be eaten, placed, or crafted.
{% endhint %}

### Configure via In-Game Studio or YAML (`fuels.yml`)

{% tabs %}
{% tab title="In-Game Studios" %}
- **Upgrade Studio (`/minion create upgrade` or `/minionx` → Slot 25 `Smithing Table`):** Clone presets or build custom upgrades combining multiple behaviors (`SPEED_BUFF`, `EXPANDER`, `ITEM_SPREADING`, `COMPACTOR`, `AUTO_SMELTER`), paginate multi-drop spreading items, and adjust `CustomModelData` live.
- **Fuel Studio (`/minion create fuel` or `/minionx` → Slot 23 `Blast Furnace`):** Set material, display name, glint, `speed-buff`, and duration (`30m`–`7d` or `permanent`) without restarting your server.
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
- `speed-buff`: Fractional speed increase (`0.20` = `+20%`, reducing action interval via `base_delay / (1.0 + speed_buff)`).
- `duration`: Accepts `"30m"`, `"1h"`, `"12h"`, `"1d"`, `"7d"`, or `"permanent"`.
{% endtab %}
{% endtabs %}
