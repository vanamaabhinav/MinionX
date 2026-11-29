---
description: "Deep guide to adjacent linked minion chests (storages.yml), symmetrical chest layouts, double-chest lock protections, Automated Shipping hoppers (prices.yml), and Storage/Upgrade Studios."
icon: coins
---

# Automated Shipping & External Storage Chests

When internal inventory slots alone are not enough, players can expand capacity physically with **adjacent linked Minion Storage chests** and automate overflow income with **Automated Shipping hoppers**.

![Minion Storages Catalog GUI](.gitbook/assets/storages-catalog-gui.png)

---

## 1. External Minion Storage Chests (`storages.yml`)

Placing a custom Minion Storage chest directly adjacent (North, South, East, or West) to a placed minion automatically binds the chest to that minion with visual particles and sound feedback.

```text
       [CHEST]  <-- Placed directly beside minion (N / S / E / W)
         [M]    <-- Automatically links & catches overflow items!
```

### Built-In Chest Tiers & Symmetrical UI Grids
All linked chests open as a clean 27-slot container where unlocked slots radiate symmetrically from center **Slot 13**:

| Storage ID | Display Name | Capacity | Unlocked GUI Layout |
|---|---|---|---|
| `small_storage` | Small Minion Storage | **3 slots** | Centered `1×3` row (`12, 13, 14`) |
| `medium_storage` | Medium Minion Storage | **9 slots** | Centered row / `3×3` grid |
| `large_storage` | Large Minion Storage | **15 slots** | Centered `3×5` grid |
| `max_storage` | Max Minion Storage | **27 slots** | Full `3×9` chest (`0–26`) |

### Container Security & Anti-Bypass Rules
- **Owner & Co-op Locks:** Only the minion owner or operators (`minionx.admin`) can break linked storage chests unless `security.allow-team-break-storage: true` is configured in `config.yml`. Requires `minionx.storage` (`true` by default) to place or open.
- **Anti-Double-Chest & Anti-Hopper Lock:** Players cannot place regular or trapped chests beside a Minion Storage (or place Minion Storage beside another chest), preventing double-chest merging and hopper extraction bypasses. Vanilla hoppers, droppers, and hopper minecarts cannot siphon items out.
- **Withdrawal-Only Mode:** Players can freely take items out (or claim everything via **Collect All** in **Slot 48** of the Minion Dashboard), while dragging external items into minion storage is blocked cleanly.
- **Safe Dismantling:** Breaking or shift-right-clicking the chest drops all stored items and returns the custom chest item intact.

### Config Snippet & Custom Chest Layouts (`storages.yml` & `config.yml`)

```yaml
# plugins/MinionX/storages.yml
storages:
  small_storage:
    display-name: "&aSmall Minion Storage"
    capacity: 3
    material: CHEST        # Supports: CHEST, BARREL, ENDER_CHEST, TRAPPED_CHEST
    lore:
      - "&7Places next to a minion to expand"
      - "&7storage by &e3 slots&7."
      - "&7"
      - "&ePlace adjacent to minion to link!"
```

Optional per-capacity slot pattern override in `config.yml`:

```yaml
# plugins/MinionX/config.yml
storage-layouts:
  use-custom-layouts: false
  # Set true to define exact 0-26 GUI slot numbers per capacity size:
  # layouts:
  #   9: [10, 11, 12, 13, 14, 15, 16, 19, 20]
  #   15: [1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16, 19]
```

---

## 2. Automated Shipping Hoppers (`prices.yml` & Vault)

When **both** internal storage and any adjacent linked chest are completely saturated, an Automated Shipping hopper equipped in **Slot 28** keeps production moving by selling excess harvests automatically.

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

### Overflow Payout Mechanics
1. **Priority Routing:** Drops fill internal minion slots first, overflow into linked external chest slots second, and trigger shipping only once both are 100% full.
2. **Exact Payout Formula:** `coins_earned = base_item_price × sell-ratio × item_amount`.
   - **Budget Hopper (`budget_hopper`):** `sell-ratio: 0.50` (**50%** of NPC value).
   - **Enchanted Hopper (`enchanted_hopper`):** `sell-ratio: 0.90` (**90%** of NPC value).
3. **Dynamic Enchanted Item Valuation:** Compressed enchanted items (created by Super Compactor 3000) automatically calculate their price as `input-amount × base_input_material_price` unless explicitly overridden in `prices.yml`.
4. **Claiming & Economy Safety:** Earned coins accumulate inside **Slot 28**. Left-clicking **Slot 28** or clicking **Collect All (Slot 48)** deposits coins directly via **Vault** (or **RoyaleEconomy**). Shift-clicking Slot 28 retrieves the hopper and pays out remaining coins cleanly. If Vault is temporarily unavailable, coins stay safely inside the hopper rather than failing or vanishing.

{% hint style="info" %}
Items omitted from `prices.yml` use `default-price` (`1.0`). Items explicitly set to **`0.0`** are **never sold or discarded**—instead, the minion pauses cleanly at `FULL` until the player empties storage.
{% endhint %}

### Configure via In-Game Studio or YAML (`prices.yml` & `upgrades.yml`)

{% tabs %}
{% tab title="In-Game Studios" %}
Create custom expandable chests and custom sell-ratio hoppers directly inside `/minionx`:

- **Storage Creator Studio (`/minion create storage` or `/minionx` → Slot 30 `Ender Chest`):**
  - Click **Slot 2** for ID/Display Name, **Slot 4** to cycle `CHEST -> BARREL -> ENDER_CHEST -> TRAPPED_CHEST`, **Slots 19/20/24/25** (`-5 / -1 / +1 / +5`) to tune `1–27` slots while watching the live 27-slot green/gray symmetry grid (`Slots 27–53`), click **Slot 6** for a live chest test preview, and click **Save (Slot 8)** to write straight into `storages.yml`.
- **Upgrade Studio Hopper Mode (`/minion create upgrade` or `/minionx` → Slot 25 `Smithing Table`):**
  - Choose an item icon (`Slot 4`: hotbar `1–9`, `F` offhand, or cursor drop) and optional `CustomModelData` (`Slot 6`), then adjust **Slot 14 (`Auto-Seller Ratio`)** (`Left +5%` / `Right -5%`). Enabling `AUTO_SELLER` automatically clears competing utility behaviors because hoppers operate standalone inside Slot `28`. Click **Slot 49** to save into `upgrades.yml`.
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
- `type: AUTO_SELLER`: Declares a standalone Shipping Hopper for Slot `28` (cannot combine with Compactor/Smelter/Speed buffs).
- `custom-prices`: Add entries under `custom-prices` in `prices.yml` to value custom RPG drops matched by display name, `CustomModelData`, NBT/PDC tags, or ItemsAdder/MMOItems/EcoItems hooks.
{% endtab %}
{% endtabs %}
