---
description: "How to create custom storage chests (storages.yml), custom shipping hoppers, and custom sell prices (prices.yml), then use built-in storage tiers, locks, and live FULL auto-resume."
icon: coins
---

# Automated Shipping & External Storage Chests

When internal inventory slots fill up, players expand capacity physically with **adjacent linked Minion Storage chests** and convert overflow drops into coins automatically with **Automated Shipping hoppers (`Slot 28`)**.

![Minion Storages Catalog GUI](.gitbook/assets/storages-catalog-gui.png)

---

## 1. How to Create Custom Storage Chests (`storages.yml`)

Create new chest tiers using any vanilla container block (`CHEST`, `BARREL`, `TRAPPED_CHEST`, `ENDER_CHEST`) and any capacity from `1` to `27` slots—either via **Storage Creator Studio** or `storages.yml`.

{% tabs %}
{% tab title="In-Game Studio (/minion create storage)" %}
1. Run **`/minion create storage`** *(or **`/minionx`** → **Storage Studio**, Ender Chest in **Slot 30**).*
2. **Set Identity (`Slot 2`):** Enter a unique storage ID *(e.g. `void_vault`)* and colored display name *(e.g. `&5Void Storage Vault`)*.
3. **Pick Block Type (`Slot 4`):** Click to cycle `CHEST -> BARREL -> ENDER_CHEST -> TRAPPED_CHEST`.
4. **Tune Slot Capacity (`Slots 19, 20, 24, 25`):** Use `-5`, `-1`, `+1`, `+5` to set any unlocked capacity between `1` and `27`. Watch the live symmetrical green/gray container preview update across **Slots 27–53** in real time.
5. **Preview Live Layout (`Slot 6`):** Open an interactive test container matching what players will see when opening the placed block.
6. **Save & Test (`Slot 8`):** Click **Save (`Slot 8`)** to write straight to `storages.yml`, then run `/minion give <player> storage <id> [amount]` to give yourself the item and place it beside a minion.
{% endtab %}

{% tab title="YAML Configuration (storages.yml & config.yml)" %}
Add your custom chest under `storages:` in `plugins/MinionX/storages.yml` and reload with **`/minion reload`**:

```yaml
# plugins/MinionX/storages.yml
storages:
  void_vault:
    display-name: "&5Void Storage Vault"
    capacity: 21           # Any integer from 1 to 27
    material: BARREL       # Supports: CHEST, BARREL, TRAPPED_CHEST, ENDER_CHEST
    lore:
      - "&7Places beside a minion to expand"
      - "&7overflow storage by &e21 slots&7."
      - "&7"
      - "&ePlace North/South/East/West of minion!"
```

### Custom Storage Chest Slot Layouts (`storages.yml`)

Every linked chest opens a **27-slot GUI (`0–26`)** centered on **Slot `13`**:

```text
Row 1:  0   1   2   3   4   5   6   7   8
Row 2:  9  10  11  12 [13] 14  15  16  17   (13 = exact center)
Row 3: 18  19  20  21  22  23  24  25  26
```

By default (`use-custom-layouts: false`), MinionX calculates symmetrical slots outward from Slot `13` automatically. To customize exact slot positions for any capacity size in `plugins/MinionX/storages.yml`, set `use-custom-layouts: true` and list exact `0–26` indices under `layouts:` matching your chest's `capacity` *(the list length must equal the capacity, or MinionX safely uses the default layout)*:

```yaml
# plugins/MinionX/storages.yml (Paired Example: 5-slot cross storage + custom layout)
storages:
  emerald_vault:
    display-name: "&2Emerald Cross Vault"
    capacity: 5
    material: BARREL
    lore:
      - "&7Stores &e5 slots &7in a custom cross pattern."

storage-layouts:
  use-custom-layouts: true
  layouts:
    5: [4, 10, 13, 16, 22]                # 5 slots arranged in a "+" cross around Slot 13
    9: [10, 11, 12, 13, 14, 15, 16, 19, 20]
```

**Test In-Game:** Run `/minion give <player> storage void_vault 1` and place it directly adjacent (`North`, `South`, `East`, or `West`) to any minion.
{% endtab %}
{% endtabs %}

---

## 2. Built-In Storage Chests, Symmetrical Grids & Live `FULL` Auto-Resume

```text
       [CHEST]  <-- Placed directly beside minion (N / S / E / W)
         [M]    <-- Links automatically, expands storage, and wakes FULL minions!
```

### Built-In Storage Tiers
| Storage ID | Display Name | Capacity | Default Symmetrical Layout (`27`-Slot UI) |
|---|---|---|---|
| `small_storage` | Small Minion Storage | **3 slots** | Centered `1×3` row (`Slots 12, 13, 14`) |
| `medium_storage` | Medium Minion Storage | **9 slots** | Centered `3×3` grid |
| `large_storage` | Large Minion Storage | **15 slots** | Centered `3×5` grid |
| `max_storage` | Max Minion Storage | **27 slots** | Full `3×9` chest (`Slots 0–26`) |

### Live `FULL` Minion Wake & Resume Rules
When a minion's internal storage hits `100%` capacity, its hologram displays `Full` and it pauses work cleanly to save server CPU:
- **Linking an Adjacent Chest:** Placing any Minion Storage block next to a sleeping `FULL` minion automatically links it, checks that the chest has room, clears `(Full)` on the hologram, switches state back to **Working**, and resumes harvesting on the very next work cycle.
- **Taking Items Directly Out of a Linked Chest:** Closing a linked Minion Storage chest after removing items immediately re-evaluates capacity and wakes a `FULL` minion cleanly—no need to open the minion GUI or click Collect All.

### Container Security & Anti-Bypass Protections
- **Owner & Co-op Locks:** Requires `minionx.storage` (`true` by default). Only the minion owner or operators (`minionx.admin`) can break linked storage chests unless `security.allow-team-break-storage: true` is set in `config.yml`.
- **Anti-Double-Chest & Anti-Hopper Lock:** Adjacent vanilla/trapped chest placement is blocked to prevent double-chest merging, and vanilla hoppers, droppers, or hopper minecarts cannot siphon items out.
- **Withdrawal-Only Mode:** Players can remove items directly (or sweep everything at once via **Collect All, Slot 48**), while inserting unrelated external items is blocked cleanly.
- **Safe Dismantling:** Breaking or Shift-Right-Clicking a linked chest drops all stored items and returns the custom storage item intact.

---

## 3. How to Create Custom Shipping Hoppers & Custom Prices (`upgrades.yml` & `prices.yml`)

Automated Shipping hoppers operate in **Slot 28** of the Minion Dashboard. Whenever you add a custom minion drop (such as an amethyst shard, RPG boss token, or plugin item), you can create custom-ratio hoppers and register exact NPC sell prices for those items.

{% tabs %}
{% tab title="In-Game Hopper Studio & YAML (upgrades.yml)" %}
1. Run **`/minion create upgrade`** *(or **`/minionx`** → **Upgrade Studio**, Smithing Table in **Slot 25**).*
2. Choose an icon item via **Slot 4** *(hotbar `1–9`, `F` offhand, or cursor drop)* and optional `CustomModelData` at **Slot 6**.
3. Click **Slot 14 (`Auto-Seller Ratio`)** (`Left +5%` / `Right -5%`) to set your custom payout percentage *(for example, `0.75` for `75%`, or `1.20` for an VIP `120%` hopper)*. Note: `AUTO_SELLER` runs standalone inside **Slot 28**, so enabling it clears competing utility upgrade behaviors automatically.
4. Click **Save (`Slot 49`)** to persist into `upgrades.yml`, then test with `/minion give <player> elite_hopper`.

**YAML Alternative (`plugins/MinionX/upgrades.yml`):**

```yaml
upgrades:
  elite_hopper:
    display-name: "&dElite Shipping Hopper"
    material: HOPPER
    type: AUTO_SELLER      # Marks item for Slot 28 (Automated Shipping)
    sell-ratio: 1.00       # 100% of prices.yml value
    glow: true
    lore:
      - "&7Automatically sells overflow items at &d100%&7"
      - "&7NPC value when minion & chest storage are full."
```
{% endtab %}

{% tab title="Custom Item Sell Prices (prices.yml)" %}
Define base sell prices for vanilla materials under `prices:` and custom drops (matched by display name, `CustomModelData`, custom NBT item tags, or **ItemsAdder / MMOItems / EcoItems** IDs) under `custom-prices:` in `plugins/MinionX/prices.yml`:

```yaml
# plugins/MinionX/prices.yml
default-price: 1.0         # Fallback if an item is unlisted (set 0.0 to pause instead of selling)

prices:
  COBBLESTONE: 1.0
  IRON_INGOT: 3.0
  DIAMOND: 8.0
  OBSIDIAN: 12.0

custom-prices:
  void_shard_price:
    material: ECHO_SHARD
    display-name: "&dCharged Void Shard"
    custom-model-data: 4001
    pdc-key: "minionx:drop"
    pdc-value: "void_shard"
    price: 45.0
  mmoitems_mithril:
    item: "mmoitems:MATERIAL.MITHRIL_INGOT"
    price: 120.0
  ecoitems_void_core:
    item: "ecoitems:void_core"
    price: 500.0
```
{% endtab %}
{% endtabs %}

---

## 4. Built-In Shipping Hoppers & Overflow Mechanics

### Built-In Hoppers (`upgrades.yml`)
| Upgrade ID | Display Name | Sell Ratio | Slot Target |
|---|---|---|---|
| `budget_hopper` | **Budget Hopper** | **`0.50` (`50%`)** | Slot `28` (`AUTO_SELLER`) |
| `enchanted_hopper` | **Enchanted Hopper** | **`0.90` (`90%`)** | Slot `28` (`AUTO_SELLER`) |

### Routing & Payout Pipeline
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

1. **Exact Payout Formula:** `coins_earned = base_item_price × sell-ratio × item_amount`.
2. **Dynamic Enchanted Pricing:** Compressed Enchanted drops created by Super Compactor 3000 automatically compute `input-amount × base_input_material_price` unless you define an explicit override under `custom-prices:`.
3. **Waking `FULL` Minions Immediately:** Dropping any built-in or custom `AUTO_SELLER` hopper into **Slot 28** on an already-`FULL` sleeping minion checks whether its active drop can be sold (`price > 0.0`), immediately clears `FULL`, and resumes production.
4. **Safe Coin Holding & Vault Linking:** Earned coins accumulate safely in **Slot 28** and pay out through **Vault** on Left-click, **Collect All (Slot 48)**, or Shift-click retrieval. Any economy plugin that hooks into Vault (**EssentialsX**, **CMI**, **CoinsEngine**, **RoyaleEconomy**) receives deposits automatically—Vault must be installed on your server alongside your economy plugin.

{% hint style="info" %}
Items explicitly configured at **`0.0`** in `prices.yml` are **never sold or deleted**—even with an Enchanted Hopper equipped, the minion holds them safely and pauses cleanly at `FULL`.
{% endhint %}


---

## 5. Saving Minion & Chest Data (`YAML`, `SQLite`, or `MySQL`)

- **`YAML` *(Default)*:** Stores placed minions locally in `minions_data.yml` with zero extra setup—great for small and medium servers.
- **`SQLite` *(Recommended Single-Server)*:** Saves data into a fast local `minions.db` file with safe live backups via `/minion backup`.
- **`MySQL` *(Dedicated Database)*:** Connects to a MySQL/MariaDB server via `config.yml`. Always use **one isolated database per Minecraft server** (cross-server live minion sync is not supported).

*Need exact MySQL URL flags or SQLite database specs? See **[Developer API & Technical Reference](developer-api.md)**.*
