---
description: "Unified custom item schema, Super Compactor 3000 strict metadata isolation, and multi-drop chance tables."
icon: boxes-stacked
---

# Super Compactor 3000, Unified Custom Items & Multi-Drops

Both `minions.yml` (harvest drops) and `recipes.yml` (compression inputs and outputs) share the same **unified custom item schema** so vanilla materials, custom RPG items, and third-party item plugin hooks interoperate safely.

---

## 1. Unified Custom Item Schema

| Key | Type | Description |
|---|---|---|
| `material` / `item` | `String` | Bukkit Material or plugin hook (`itemsadder:ruby`, `mmoitems:SWORD:KATANA`, `oraxen:id`, `ecoitems:id`, `nexo:id`) |
| `amount` / `input-amount` | `Integer` | Item stack quantity |
| `chance` | `Double` | Drop roll probability from `0.0` to `1.0` (`minions.yml` drops) |
| `display-name` | `String` | Formatted item name (`&` color codes or `#RRGGBB` hex) |
| `custom-model-data` | `Integer` | Resource pack `CustomModelData` ID |
| `lore` | `List<String>` | Multi-line lore entries |
| `glow` / `enchanted` | `Boolean` | Applies enchantment glint |
| `pdc-key` / `pdc-value` | `String` | `PersistentDataContainer` namespace/value pair for strict RPG item matching |

---

## 2. Super Compactor 3000 Recipes & Strict Isolation (`recipes.yml`)

```yaml
compression-recipes:
  # Standard vanilla compression recipe
  cobblestone:
    input: COBBLESTONE
    input-amount: 160
    output:
      material: COBBLESTONE
      display-name: "&aEnchanted Cobblestone"
      glow: true

  # Custom RPG item compression recipe
  enchanted_ruby:
    input:
      material: REDSTONE
      custom-model-data: 1001
      display-name: "&cRaw Ruby"
      pdc-key: "minionx:item_id"
      pdc-value: "raw_ruby"
    input-amount: 160
    output:
      material: REDSTONE_BLOCK
      display-name: "&c&lEnchanted Ruby Block"
      custom-model-data: 1002
      glow: true
      pdc-key: "minionx:item_id"
      pdc-value: "enchanted_ruby"
```

### Anti-Swallowing Isolation Guarantee
- **Vanilla compression recipes require unmodified items:** Items carrying custom display names, `CustomModelData`, or custom PDC keys are never swallowed by vanilla compaction rules.
- **Custom compression recipes enforce metadata matching:** Ensures rare RPG drops are compressed only by explicit matching rules in `recipes.yml`.
- **Upgrades & Economy Integration:** Super Compactor outputs automatically supply Tier 5+ upgrade conversions when raw costs exceed inventory capacity, and compute dynamic overflow sell prices (`input-amount × base_input_material_price`) unless overridden in `prices.yml`.

---

## 3. Multi-Drop Engine with Probabilities (`minions.yml`)

Each minion can roll multiple independent primary and bonus drops per harvest cycle:

```yaml
custom-minions:
  blaze_boss_minion:
    display-name: "&6Inferno Minion"
    archetype: COMBAT
    target-mob: BLAZE
    drops:
      - material: BLAZE_ROD
        amount: 1
        chance: 1.0    # 100% guaranteed drop
      - material: MAGMA_CREAM
        amount: 1
        chance: 0.5    # 50% probability
      - material: FIRE_CHARGE
        amount: 2
        chance: 0.15   # 15% rare bonus drop
```
