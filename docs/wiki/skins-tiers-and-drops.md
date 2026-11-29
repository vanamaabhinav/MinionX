---
description: "Deep guide to 55 cosmetic skins (skins.yml), per-tier armor & head styles (tier-styles), custom max-tier progression, multi-item costs, RPG multi-drops, and Skin/Tier/Minion Studios."
icon: palette
---

# Cosmetic Skins, Custom Tiers & Multi-Drops

MinionX keeps **cosmetic appearance** (`skins.yml` & `tier-styles`), **tier scaling** (`tiers.yml` & per-minion `tiers:`), and **multi-drop loot tables** (`minions.yml`) modular so every minion can progress visually and economically to match your server.

---

## 1. Cosmetic Skins & Per-Tier Visual Progression (`skins.yml` & `minions.yml`)

### Cosmetic Skins (`55` Built-In)
Placing any skin token into **Slot 10** of the Minion Dashboard transforms the minion's skull texture, chestplate/leggings/boots material, leather dye tint, and held tool—without changing tier delays or loot. Clicking an equipped skin with an empty cursor safely returns the skin item and restores the minion's tier visual style.

![Minion Skins Catalog GUI](.gitbook/assets/skins-showcase.png)

```yaml
# plugins/MinionX/skins.yml
skins:
  snowman:
    display-name: "Snowman Minion Skin"
    skull-texture: "ewogICJ0aW1lc3RhbXAiIDogMTY2OTY3MjEzODA2MCw..." # Base64 texture or player name
    armor-color: "#F0F8FF"       # Hex (#RRGGBB), RGB (255,85,85), or color name
    armor-material: LEATHER      # LEATHER, CHAINMAIL, IRON, GOLD, DIAMOND, NETHERITE
    hand-item: DIAMOND_SWORD     # Optional weapon or tool override
    description:
      - "&7Cosmetic skin for your Minion."
```

### Per-Tier Visual Styles (`tier-styles:` in `minions.yml`)
Even without cosmetic skins, minions automatically evolve visually as players upgrade them (`Tier 1` wooden/leather look up to `Tier 12` elite armor & animated custom heads):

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

- **Priority Rule:** Any cosmetic skin inserted into **Slot 10** temporarily overrides `tier-styles`; removing the skin restores the tier's configured style immediately.

---

## 2. Global Tiers, Overrides & Multi-Item Cost Compression (`tiers.yml`)

Global defaults live in `tiers.yml` (`1–12+`), and any individual minion can override specific tiers, cap `max-tier` (for example, Tier V or Tier VII), or require multiple custom items per upgrade.

### Precedence & Automatic Inventory Compression Rules
1. **Tier Resolution Order:** Minion-specific `tiers.<tier>` entries take priority over `tiers.yml`. Un-overridden tiers inherit global values automatically.
2. **Multi-Item Cost Precedence (`upgrade-requirements`):** When `upgrade-requirements:` is configured on a tier, it strictly replaces the single-item fallback `upgrade-cost:`.
3. **Auto-Enchanted Compression for High Tiers:** If only single-item `upgrade-cost` is used and a tier's requirement exceeds `2,000` items (or reaches Tier `5+`), MinionX converts the cost automatically into matching **Enchanted** items from `recipes.yml` so players can carry it inside 36 inventory slots.
4. **Live Inventory Capacity Checks:** Both the **Next Tier button (`Slot 5`)** and **Tier Studio (`Slot 16`)** compute exact stack counts (`X/36 inv slots`) and warn admins if a custom recipe cannot fit inside a player inventory.
5. **Max-Tier UI Cleanliness:** Once a minion reaches its individual `max-tier`, **Slot 50 (`Quick-Upgrade`)** switches to Bedrock (`Max Tier Reached`) and unreachable storage slots display neutral borders instead of misleading lock messages.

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

---

## 3. Multi-Drop Engine & Custom RPG Items (`minions.yml`)

Each harvest rolls every configured drop independently (`1.0` = `100%`, `0.10` = `10%`), supporting vanilla materials, custom display names/lore/glints/`CustomModelData`/NBT PDC tags, and third-party items from **ItemsAdder**, **MMOItems**, **Oraxen**, **EcoItems**, and **Nexo**.

![Dark Oak Foraging Minion Showcase](.gitbook/assets/foraging-dark-oak.png)

```yaml
# plugins/MinionX/minions.yml (verified ruby_minion multi-drop + multi-item example)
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
        chance: 1.0                # Guaranteed primary drop (100%)
      - material: REDSTONE_BLOCK
        amount: 1
        chance: 0.1                # Rare bonus custom drop (10%)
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
**Metadata Isolation Safety:** Vanilla compaction recipes in `recipes.yml` strictly ignore drops that carry custom names, lore, `CustomModelData`, or tags unless an explicit matching custom compression recipe is configured.
{% endhint %}

---

## 4. Configure via In-Game Studios or YAML

{% tabs %}
{% tab title="In-Game Studios (Skin, Tier & Minion)" %}
- **Custom Skin Creator (`/minion create skin` or `/minionx` → Slot 22):**
  - Click **Slot 10** with a Player Head on cursor to copy textures (or chat-enter Base64/player names), **Slot 12** to cycle `LEATHER → NETHERITE`, **Slot 14** to cycle/type Hex/RGB leather tint, and **Slot 16** for held tools/weapons. Save via **Slot 49**.
- **Tier Studio (`/minion tier [id]` or `/minionx` → Slot 21):**
  - Browse paginated tiers (`I–LIV`, `45`/page); edit any tier's Delay (`Slot 10`: `±0.5s` / Shift `±0.1s`), Storage (`Slot 12`: `±1` / Shift `±3`), single Cost (`Slot 14`: `±64` / Shift `±512`), or open **Multi-Item Requirements (`Slot 16`)** with live `X/36 inv slots` validation.
  - Adjust per-minion `max-tier` directly via **Slot 49 (`Smithing Template`)** or create global tiers above XII via **Slot 49 (`Anvil`)**.
- **Minion Creator Studio (`/minion create` or `/minionx` → Slot 19):**
  - Drop exact RPG items from your cursor onto **Slots 12–13** (Drops) or **Slot 24** (Hand Weapon/Tool); toggle **Multi-Tier Style Mode (`Slot 25`)** and step through **Slot 33 (`Tier Carousel`)**; Shift-click **Slot 15** to copy 12-tier head families in one click!
{% endtab %}

{% tab title="YAML Tips (minions.yml)" %}
- `max-tier`: Caps progression per minion (omitting falls back cleanly to `tiers.yml`).
- `upgrade-requirements`: Always overrides single-item `upgrade-cost`; supports mixing vanilla items and custom PDC/model/plugin items.
- `tier-styles`: Keys (`1`, `2`, ..., `12`) customize `skull-texture`, `armor-material`, `armor-color`, and `held-tool` tier by tier.
{% endtab %}
{% endtabs %}
