---
description: "Set up adjacent linked storage chests (storages.yml), Automated Shipping hoppers (prices.yml), and Storage/Upgrade Studios."
icon: coins
---

# Automated Shipping & External Storage Chests

MinionX gives players two ways to keep minions running smoothly once internal storage fills up: **external linked storage chests** and **automated shipping hoppers**.

![Minion Storages Catalog GUI](.gitbook/assets/storages-catalog-gui.png)

---

## 1. External Minion Storage Chests

Placing any Minion Storage chest directly adjacent (North, South, East, or West) to a placed minion links it automatically with particle and sound feedback.

```text
       [CHEST]  <-- Placed directly beside minion
         [M]    <-- Automatically links & collects into chest overflow!
```

### Built-In Storage Tiers (`storages.yml`)
Unlocked slots radiate symmetrically from the center of a 27-slot chest menu:

| Storage ID | Display Name | Added Capacity | GUI Grid Layout |
|---|---|---|---|
| `small_storage` | Small Minion Storage | **3 slots** | `1×3` centered row |
| `medium_storage` | Medium Minion Storage | **9 slots** | `3×3` / full center row |
| `large_storage` | Large Minion Storage | **15 slots** | `3×5` centered grid |
| `max_storage` | Max Minion Storage | **27 slots** | Full `3×9` chest |

### Chest Security & Protection Rules
- **Owner Verification:** Only the minion owner or server admins can open or remove a linked storage chest.
- **Co-op Team Rules:** Teammates cannot break another player's linked chest unless `security.allow-team-break-storage: true` is enabled in `config.yml`.
- **Withdrawal-Only & Anti-Siphon:** Players cannot insert external items into minion storage chests, and vanilla hoppers, droppers, and hopper minecarts are blocked from pulling or pushing items.
- **Safe Retrieval:** Shift-right-clicking or breaking a linked chest safely drops stored items and the storage chest item.

### Config Snippet & Syntax (`storages.yml` & `config.yml`)

```yaml
# plugins/MinionX/storages.yml
storages:
  small_storage:
    display-name: "&aSmall Minion Storage"
    capacity: 3
    material: CHEST
    lore:
      - "&7Places next to a minion to expand"
      - "&7storage by &e3 slots&7."
      - "&7"
      - "&ePlace adjacent to minion to link!"
```

Optional custom chest slot layout override in `config.yml`:

```yaml
# plugins/MinionX/config.yml
storage-layouts:
  use-custom-layouts: false
  # Example if set to true:
  # layouts:
  #   9: [10, 11, 12, 13, 14, 15, 16, 19, 20]
  #   15: [1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16, 19]
```

**Key Explanation:**
- `capacity`: Number of usable inventory slots (`1`–`27`).
- `material`: Chest container type (`CHEST`, `TRAPPED_CHEST`, `BARREL`, `ENDER_CHEST`).
- `storage-layouts.use-custom-layouts`: Leave `false` for automatic centered radiation layouts, or enable `true` to assign exact GUI slot numbers (`0`–`26`) per capacity size.

---

## 2. Automated Shipping & Economy (`prices.yml`)

When **both** internal inventory and any linked external chest are 100% full, an Automated Shipping hopper equipped in **Slot 28** sells overflow items automatically instead of halting production.

### How Overflow Selling Works
1. Harvested items fill internal minion slots first, then linked chest slots.
2. Excess items are valued via `prices.yml`:
   `coins_earned = base_item_price × sell-ratio × item_amount`
3. Coins accumulate inside **Slot 28**:
   - **Left-click Slot 28** (or click **Collect All** in **Slot 48**) to deposit coins directly via **Vault** (or **RoyaleEconomy**).
   - **Shift-click Slot 28** with an empty hand to retrieve the hopper and claim accumulated coins together.
4. If Vault is temporarily unavailable, earned coins stay safely inside the hopper rather than failing silently.

```mermaid
flowchart TD
    D["Harvested Drop"] --> I{"Internal Slots (1-15) Have Space?"}
    I -- Yes --> SI["Store in Minion GUI"]
    I -- No --> L{"Adjacent Linked Chest Has Space?"}
    L -- Yes --> SL["Overflow Into Linked Chest"]
    L -- No --> H{"Slot 28 Shipping Hopper Equipped?"}
    H -- No --> F["Pause Cleanly at FULL State"]
    H -- Yes --> P{"prices.yml Price > 0.0?"}
    P -- No --> F
    P -- Yes --> C["Sell at prices.yml x sell-ratio & Hold in Slot 28"]
```

| Built-In Hopper | ID | Sell Ratio | Behavior |
|---|---|---|---|
| **Budget Hopper** | `budget_hopper` | `0.50` (**50%**) | Sells overflow at 50% of `prices.yml` value. |
| **Enchanted Hopper** | `enchanted_hopper` | `0.90` (**90%**) | Sells overflow at 90% of `prices.yml` value. |

{% hint style="info" %}
Items missing from `prices.yml` fall back to `default-price` (`1.0`). Items explicitly set to `0.0` are **never sold or discarded**—the minion pauses cleanly until space opens.
{% endhint %}

### Configure via In-Game Studio or YAML (`prices.yml` & `upgrades.yml`)

{% tabs %}
{% tab title="In-Game Studios" %}
Server owners can create custom storage chests and custom hoppers directly in-game:

- **Storage Creator Studio (`/minion create storage` or `/minionx` → Slot 30 `Ender Chest`):**
  - Pick an ID, display name, material (`CHEST`, `BARREL`, `TRAPPED_CHEST`, `ENDER_CHEST`), lore, and slot capacity (`1`–`27`), then save directly to `storages.yml`.
- **Upgrade Studio (`/minion create upgrade` or `/minionx` → Slot 25 `Smithing Table`):**
  - Create custom `AUTO_SELLER` hoppers with any material, `CustomModelData`, custom `sell-ratio` (e.g., `0.75` or `1.00`), and lore saved into `upgrades.yml`.
{% endtab %}

{% tab title="YAML Configuration (prices.yml & upgrades.yml)" %}
```yaml
# plugins/MinionX/prices.yml
default-price: 1.0

prices:
  COBBLESTONE: 1.0
  COAL: 2.0
  IRON_INGOT: 3.0
  DIAMOND: 8.0
  OBSIDIAN: 12.0
```

```yaml
# plugins/MinionX/upgrades.yml (Slot 28 Automated Shipping items)
upgrades:
  budget_hopper:
    display-name: "&eBudget Hopper"
    material: HOPPER
    type: AUTO_SELLER
    sell-ratio: 0.50
    glow: true
    lore:
      - "&7Automatically sells overflow items at &e50%&7"
      - "&7value when storage is completely full."
```

**Key Explanation:**
- `type: AUTO_SELLER`: Marks an upgrade as an Automated Shipping hopper (**strictly standalone**—it occupies Slot 28 and cannot be combined with Compactor/Smelter/Speed behaviors).
- `sell-ratio`: Decimal multiplier applied to base NPC prices (`0.50` = 50%, `0.90` = 90%).
- `prices.<MATERIAL>` & `custom-prices`: Set base coin values per vanilla material or custom RPG item (display name, CustomModelData, NBT/PDC, ItemsAdder, MMOItems, EcoItems).
- Super Compactor enchanted outputs inherit `input-amount × base_input_material_price` dynamically unless overridden in `prices.yml`.
{% endtab %}
{% endtabs %}
