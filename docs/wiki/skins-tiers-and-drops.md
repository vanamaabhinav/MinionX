---
description: "Customize 55 minion skins, per-tier armor/heads (tier-styles), custom tier caps, multi-drop tables, and RPG items."
icon: palette
---

# Cosmetic Skins, Custom Tiers & Multi-Drops

MinionX separates **visual identity** (`skins.yml` & `tier-styles`), **tier progression** (`tiers.yml` & per-minion `tiers`), and **multi-drop loot tables** (`minions.yml`) so server owners can build unique minions cleanly in YAML or in-game.

---

## 1. Cosmetic Skins & Per-Tier Visuals (`skins.yml` & `minions.yml`)

### Cosmetic Skins (`55` Built-In)
Equipping a skin into **Slot 10** overrides a minion's head, armor set, leather dye, and held item while leaving tier speeds untouched. Clicking an equipped skin with an empty cursor retrieves it safely.

![Minion Skins Catalog GUI](.gitbook/assets/skins-showcase.png)

```yaml
# plugins/MinionX/skins.yml
skins:
  snowman:
    display-name: "Snowman Minion Skin"
    skull-texture: "ewogICJ0aW1lc3RhbXAiOi..." # Base64 texture or player name
    armor-color: "#F0F8FF"                    # Hex (#RRGGBB), RGB, or color name
    armor-material: LEATHER                   # LEATHER, IRON, GOLD, DIAMOND, NETHERITE
    hand-item: DIAMOND_SWORD                  # Optional held tool/weapon
    description:
      - "&7Cosmetic skin for your Minion."
```

### Per-Tier Visual Styles (`tier-styles:` in `minions.yml`)
Without requiring a cosmetic skin item, each minion can automatically swap heads, armor, leather dyes, and held tools at every tier level (`1`–`12+`):

![In-World Farming, Foraging & Combat Minions](.gitbook/assets/farming-wheat.png)

```yaml
# plugins/MinionX/minions.yml (snippet under custom-minions.<id>)
tier-styles:
  1:
    skull-texture: "eyJ0aW1lc3RhbXAiOi..."
  6:
    skull-texture: "eyJ0aW1lc3RhbXAiOi..."
    armor-material: IRON_CHESTPLATE
```

---

## 2. Global Tiers vs. Per-Minion Overrides (`tiers.yml` & `minions.yml`)

Global defaults live in `tiers.yml` (`1`–`12`), while individual minions can override `max-tier`, speeds, storage slots, and **multi-item upgrade recipes**:

```yaml
# plugins/MinionX/tiers.yml (global default example)
tiers:
  1:
    action-delay: 14.0
    storage-slots: 1
    upgrade-cost: 80
  5:
    action-delay: 11.0
    storage-slots: 6
    upgrade-cost: 1024
```

**Key Explanation:**
- `action-delay`: Seconds between actions (lower = faster).
- `storage-slots`: Internal GUI storage slots unlocked (`1`–`15`).
- `upgrade-requirements`: When set on a tier, overrides single-item `upgrade-cost` with multiple custom or vanilla ingredients (automatically checked against the player's 36 inventory slots in both Slot 5 and Tier Studio).
- When a minion hits its `max-tier`, Slot 50 switches to Bedrock and unreachable storage grid slots hide locked prompts cleanly.

---

## 3. Multi-Drop Engine & Custom RPG Items (`minions.yml`)

A single minion can drop primary and rare secondary items on every harvest with decimal probabilities, `CustomModelData`, enchantment glints, NBT/PDC tags, or items from **ItemsAdder**, **MMOItems**, **Oraxen**, **EcoItems**, and **Nexo**.

![Dark Oak & Combat Minion Showcases](.gitbook/assets/foraging-dark-oak.png)

```yaml
# plugins/MinionX/minions.yml (verified ruby_minion example)
custom-minions:
  ruby_minion:
    display-name: "&cRuby Minion"
    archetype: MINING
    target-block: REDSTONE_BLOCK
    held-tool: IRON_PICKAXE
    max-tier: 7
    drops:
      - material: REDSTONE
        amount: 2
        chance: 1.0                # 100% primary drop
      - material: REDSTONE_BLOCK
        amount: 1
        chance: 0.1                # 10% rare custom drop
        display-name: "&cCompressed Ruby"
        glow: true
    tiers:
      5:
        action-delay: 16.0
        storage-slots: 6
        upgrade-requirements:
          - item: REDSTONE_BLOCK
            amount: 8
            display-name: "&aEnchanted Redstone"
            pdc-key: "minionx:compressed"
            pdc-value: "redstone"
          - item: DIAMOND
            amount: 16
```

![Zombie Combat Minion Showcase](.gitbook/assets/combat-zombie.png)

{% hint style="success" %}
**Metadata Isolation Safety:** Vanilla compaction recipes in `recipes.yml` strictly ignore drops that carry custom names, lore, `CustomModelData`, or tags unless an explicit custom compression recipe matches them.
{% endhint %}

---

## 4. Configure via In-Game Studios or YAML

{% tabs %}
{% tab title="In-Game Studios" %}
- **Custom Skin Creator (`/minion create skin` or `/minionx` → Slot 22 `Armor Stand`):** Set Base64 skull textures or player heads, armor material (`LEATHER`–`NETHERITE`), Hex/RGB armor colors, and held weapons live in-game.
- **Tier Studio (`/minion tier [id]` or `/minionx` → Slot 21 `Beacon`):** Inspect and edit paginated tiers (`I–LIV`), delays, storage counts, and multi-item `upgrade-requirements` with real-time 36-slot inventory feasibility warnings.
- **Minion Creator Studio (`/minion create` or `/minionx` → Slot 19 `Anvil`):** Clone exact custom RPG items straight from your cursor into **Slots 12–13** (Drops) or **Slot 24** (Held Tool/Weapon), copy 12-tier heads in 1 Shift-click on **Slot 15**, and set `max-tier` (**Slot 34**).
{% endtab %}

{% tab title="YAML Tips (minions.yml)" %}
- `max-tier`: Optional cap per minion (falls back cleanly to `tiers.yml` up to Tier `12` when omitted).
- `upgrade-requirements`: Always takes priority over single-item `upgrade-cost` and validates against all `36` player inventory slots.
- `tier-styles`: Lets each tier (`1`, `2`, ..., `12`) override skull texture, armor piece, leather RGB dye, or held tool individually.
{% endtab %}
{% endtabs %}
