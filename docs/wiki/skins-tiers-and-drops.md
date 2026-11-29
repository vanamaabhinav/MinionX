---
description: "How to create custom cosmetic skins (skins.yml), custom tiers & multi-item costs (tiers.yml), and custom RPG multi-drop tables (minions.yml), plus built-in defaults."
icon: palette
---

# Cosmetic Skins, Custom Tiers & Multi-Drops

MinionX keeps **cosmetic looks** (`skins.yml` & `tier-styles`), **tier scaling** (`tiers.yml` & per-minion `tiers:`), and **multi-drop loot tables** (`minions.yml`) modular so buyers can craft server-unique cosmetics, progression curves, and drops without touching built-in defaults.

---

## 1. How to Create Custom Cosmetic Skins (`skins.yml`) & Built-In `55` Skins

Cosmetic skins equip in **Slot 10** of the Minion Dashboard to change a minion's head texture, chestplate/leggings/boots material, leather dye color, and held tool—without affecting cooldown delays or loot.

{% tabs %}
{% tab title="In-Game Studio (/minion create skin)" %}
1. Run **`/minion create skin`** *(or **`/minionx`** → **Custom Skin Creator**, Leather Tunic in **Slot 22**).*
2. **Set Skull Head (`Slot 10`):** Click **Slot 10** while holding any custom Player Head on your cursor to copy its Base64 skin value immediately—or click with an empty hand to enter a Base64 texture or player name in chat.
3. **Pick Armor Material (`Slot 12`):** Cycle `LEATHER -> CHAINMAIL -> IRON -> GOLD -> DIAMOND -> NETHERITE`.
4. **Apply Hex/RGB Dye (`Slot 14`):** Cycle popular dye colors or enter any Hex (`#FFAA00`) or RGB (`255,170,0`) tint for leather armor.
5. **Select Held Weapon/Tool (`Slot 16`):** Set any pickaxe, sword, axe, hoe, or custom item icon to display in the minion's hand.
6. **Save & Test (`Slot 49`):** Click **Save (`Slot 49`)** to append straight into `plugins/MinionX/skins.yml`, then give a copy with `/minion give <player> skin <id> 1`.
{% endtab %}

{% tab title="YAML Configuration (skins.yml & tier-styles)" %}
Add your skin under `skins:` in `plugins/MinionX/skins.yml`, or define per-tier progressive looks directly inside any minion under `tier-styles:` in `minions.yml`:

```yaml
# plugins/MinionX/skins.yml
skins:
  astronaut_suit:
    display-name: "&bAstronaut Minion Skin"
    skull-texture: "eyJ0aW1lc3RhbXAiOi..."   # Base64 texture or player name (e.g. MHF_Chest)
    armor-color: "#E2E8F0"                    # Hex (#RRGGBB), RGB (226,232,240), or color name
    armor-material: LEATHER                   # LEATHER, CHAINMAIL, IRON, GOLD, DIAMOND, NETHERITE
    hand-item: IRON_PICKAXE                   # Optional held tool/weapon override
    description:
      - "&7Equips a lunar suit cosmetic overlay."
```

```yaml
# plugins/MinionX/minions.yml (inside custom-minions.<id>)
tier-styles:
  1:
    skull-texture: "eyJ0aW1lc3RhbXAiOi..."
  6:
    skull-texture: "eyJ0aW1lc3RhbXAiOi..."
    armor-material: IRON_CHESTPLATE
```
{% endtab %}
{% endtabs %}

### Included Cosmetic Skins & Priority Behavior
- **55 Built-In Skins (`skins.yml`):** Ready-to-use seasonal, mob, gemstone, and themed skins *(including `snowman`, `santa`, `grinch`, `ghost`, `killer`, `sand_castle`, `beach_ball`, and dozens more)* accessible anytime via `/minionx` → **Skins Catalog (Slot 14)**.
- **Temporary Skin Priority:** Equipping a skin in **Slot 10** cleanly overrides `tier-styles`; clicking with an empty cursor safely returns the skin token and restores the minion's configured tier armor and head.

![Minion Skins Catalog GUI](.gitbook/assets/skins-showcase.png)

---

## 2. How to Create Custom Tiers, Level Caps & Multi-Item Costs (`tiers.yml`)

Create new global tier milestones above Tier XII, override delays/storage on any specific minion, cap `max-tier` per minion, or require multi-item RPG recipes to upgrade.

{% tabs %}
{% tab title="In-Game Tier Studio (/minion tier)" %}
1. Run **`/minion tier`** for global defaults *(or **`/minion tier <minion_id>`** / **`/minionx`** → **Tier Studio**, Nether Star in **Slot 21**).*
2. **Browse & Select Tier:** Step across paginated tiers (`I–LIV`, `45` per page).
3. **Tune Tier Delay, Storage & Cost:**
   - **Slot 10 (`Action Delay`):** `±0.5s` *(Shift `±0.1s`)*.
   - **Slot 12 (`Storage Slots`):** `±1` *(Shift `±3`, `1–15` internal dashboard slots)*.
   - **Slot 14 (`Single Upgrade Cost`):** `±64` *(Shift `±512`)*.
   - **Slot 16 (`Multi-Item Requirements`):** Open the ingredient builder to add multiple distinct vanilla/custom items per upgrade tier while watching live **`X/36 inv slots`** inventory fit checks!
4. **Custom Caps & Tiers Above XII:** Use **Slot 49 (`Smithing Template`)** inside a minion's Tier Studio to set its individual `max-tier`, or **Slot 49 (`Anvil`)** in Global Tier Studio to create Tier `13`, `14`, `15+` globally.
{% endtab %}

{% tab title="YAML Configuration (tiers.yml & minions.yml)" %}
```yaml
# plugins/MinionX/tiers.yml (Global defaults 1-12+ or higher)
tiers:
  1:
    action-delay: 14.0
    storage-slots: 1
    upgrade-cost: 80
  12:
    action-delay: 5.0
    storage-slots: 15
    upgrade-cost: 81920
```

Add `max-tier:` and per-tier `tiers:` directly under any minion in `minions.yml` to override global tiers cleanly:

```yaml
# plugins/MinionX/minions.yml (inside custom-minions.<id>)
max-tier: 7
tiers:
  5:
    action-delay: 16.0
    storage-slots: 6
    upgrade-requirements:    # Overrides upgrade-cost completely
      - item: REDSTONE_BLOCK
        amount: 8
        display-name: "&aEnchanted Redstone"
        pdc-key: "minionx:compressed"
        pdc-value: "redstone"
      - item: DIAMOND
        amount: 16
```
{% endtab %}
{% endtabs %}

### Included Global Tiers & Automatic Upgrade Rules
1. **Built-In Global Tiers (`1–12`):** `tiers.yml` scales delays smoothly down to fast endgame tiers while unlocking up to `15` internal dashboard storage slots.
2. **Precedence Order:** Per-minion `tiers.<tier>` overrides `tiers.yml`; missing tiers inherit global defaults automatically. When `upgrade-requirements:` exists on a tier, it strictly replaces `upgrade-cost:`.
3. **Auto-Enchanted Compression for High Tiers:** Single-item `upgrade-cost` values exceeding `2,000` (or Tier `5+`) automatically convert into matching **Enchanted** items from `recipes.yml` so players can carry costs within 36 inventory slots.
4. **Live Capacity & `FULL` Wake on Upgrade:** Upgrading via **Quick-Upgrade (Slot 50)** checks player inventory fit, turns the button to Bedrock at `max-tier` with neutral borders on unreachable storage slots, and automatically wakes a `FULL` sleeping minion whenever the new tier unlocks extra storage slots!

![In-World Farming, Foraging & Combat Minions](.gitbook/assets/farming-wheat.png)

---

## 3. How to Build Custom Multi-Drop Loot Tables (`minions.yml`) & Built-In Showcase

Every harvest rolls each entry in `drops:` independently (`1.0` = `100%`, `0.10` = `10%`). You can mix vanilla items, custom model data, custom NBT item tags, and external RPG items (**ItemsAdder**, **MMOItems**, **Oraxen**, **EcoItems**, **Nexo**).

{% tabs %}
{% tab title="Drop via Cursor (/minion create)" %}
1. Open **`/minion create`** (`Slot 19` in `/minionx`).
2. Hold any already-customized item from another plugin *(e.g. a server crate gem, MMOItems shard, or tagged item)* on your cursor.
3. Click **Slot 12** *(Primary Drop)* or **Slot 13** *(Secondary/Rare Drop)* to clone its material, display name, lore, `CustomModelData`, enchantments, and NBT tags automatically.
4. Set exact drop chance & quantity and click **Save (`Slot 49`)**.
{% endtab %}

{% tab title="YAML Schema (Included ruby_minion Example)" %}
```yaml
# plugins/MinionX/minions.yml (built-in ruby_minion multi-drop + multi-item showcase)
custom-minions:
  ruby_minion:
    display-name: "&cRuby Minion"
    archetype: MINER
    target-block: REDSTONE_BLOCK
    hand-item: IRON_PICKAXE
    max-tier: 7
    drops:
      - material: REDSTONE
        amount: 2
        chance: 1.0                # 100% guaranteed primary drop
      - material: REDSTONE_BLOCK
        amount: 1
        chance: 0.1                # 10% custom rare drop
        display-name: "&cCompressed Ruby"
        glow: true
```

**Built-In Reference Examples Included in `minions.yml`:**
- **`ruby_minion` (`max-tier: 7`):** Multi-drop mining setup + mixed custom-item `upgrade-requirements`.
- **`amethyst` (`MINER`):** Amethyst shards plus tagged essence showcase matching custom `prices.yml` entries.
- **`spider_example` (`COMBAT`):** Multi-drop combat loot *(String + Spider Eye)* demonstration.
{% endtab %}
{% endtabs %}

![Dark Oak Foraging Minion Showcase](.gitbook/assets/foraging-dark-oak.png)

{% hint style="success" %}
**Metadata Isolation Safety:** Vanilla compaction recipes in `recipes.yml` strictly ignore custom drops carrying custom display names, lore, `CustomModelData`, or custom item tags unless you add an explicit custom compression rule matching them.
{% endhint %}
