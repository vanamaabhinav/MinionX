---
description: "Tour the /minionx Operator Hub and all 6 In-Game Creator Studios for building minions, tiers, skins, fuels, upgrades, and chests."
icon: wand-magic-sparkles
layout:
  width: wide
---

# In-Game Creator Studios & Operator Hub (`/minionx`)

MinionX gives server owners **6 interactive Creator Studios** plus browsable item catalogs inside one unified control panel, so almost every customization works in-game without hand-editing YAML.

![MinionX 6 In-Game Creator Studios Overview](.gitbook/assets/studios-overview.png)

![MinionX Operator Hub](.gitbook/assets/studio-hub.png)

---

## 1. Opening the Operator Control Center

Run **`/minionx`** (aliases: `/minion op`, `/minionsx`, `/mxop`) with permission `minionx.admin`:

- **Slot 4 — Server Overview Card:** Displays active placed minions, registered counts (Minions, Skins, Fuels, Upgrades, Storages), and current Quarantine state.
- **Row 1 Catalogs (`Slots 10, 11, 13, 15, 16`):** Instant access to test or obtain any registered **Minion (`10`)**, **Fuel (`11`)**, **Upgrade (`13`)**, **Storage (`15`)**, or **Skin (`16`)**.
- **Row 3 Admin Starter Kits (`Slot 32`):** Pre-packaged minion setups for instant server testing.
- **Row 5 Admin Controls (`Slots 45, 47, 49, 53`):**
  - **Slot 45 (Barrier):** Close menu.
  - **Slot 47 (Repeater):** Hot-reload configs, item registries, quarantine state, and loaded minion visuals.
  - **Slot 49 (Emerald/Redstone Block):** Live Quarantine Mode toggle.
  - **Slot 53 (TNT — Shift-Click Only):** Purge all active minions and holograms safely without accidental clicks.

---

## 2. All 6 In-Game Creator Studios

| Studio Name | Hub Slot & Command | Saves To | What You Configure In-Game |
|---|---|---|---|
| **Minion Creator Studio** | Slot 19 (`Anvil`) / `/minion create` | `minions.yml` | Create `MINER`, `FARMING`, `FORAGING`, or `COMBAT` minions; drop Spawn Eggs or MythicMobs IDs in Slot 10; clone custom drops into Slots 12–13; assign held tools (Slot 24); copy 12-tier head families (Shift-click Slot 15); set `max-tier` (Slot 34). |
| **Tier Studio (Tiers Editor)** | Slot 21 (`Beacon`) / `/minion tier [id]` | `tiers.yml` / `minions.yml` | Browse paginated tiers (`I–LIV`), tune `action-delay` and `storage-slots`, and set single or multi-item `upgrade-requirements` with live 36-slot inventory space validation. |
| **Custom Skin Creator** | Slot 22 (`Armor Stand`) / `/minion create skin` | `skins.yml` | Configure skull textures (Base64 or player username), armor material (`LEATHER`–`NETHERITE`), custom Hex/RGB leather tint, and main-hand items. |
| **Fuel Studio** | Slot 23 (`Blast Furnace`) / `/minion create fuel` | `fuels.yml` | Build custom fuels with material presets, speed boost percentage, enchantment glint, and burn duration (`30m`–`7d` or `permanent`). |
| **Upgrade Studio** | Slot 25 (`Smithing Table`) / `/minion create upgrade` | `upgrades.yml` | Build standalone Shipping Hoppers (`AUTO_SELLER`) or combined multi-behavior upgrades (`AUTO_SMELTER`, `COMPACTOR`, `SUPER_COMPACTOR`, `SPEED_BUFF`, `EXPANDER`, paginated `ITEM_SPREADING`) with `CustomModelData`. |
| **Storage Creator Studio** | Slot 30 (`Ender Chest`) / `/minion create storage` | `storages.yml` | Design custom external minion chests (`CHEST`, `BARREL`, `TRAPPED_CHEST`, `ENDER_CHEST`) with any capacity from `1` to `27` slots and custom lore. |

---

## 3. Recommended Studio Workflow

{% stepper %}
{% step %}
### Open `/minionx` and Pick a Studio
Start inside any `/minionx` Studio (or click an existing preset in Upgrade/Fuel Studio to clone it).
{% endstep %}

{% step %}
### Test Immediately In-Game
Grab the newly created minion, fuel, upgrade, skin, or storage chest from the **Row 1 Catalogs** and test it on a flat `5×5` area.
{% endstep %}

{% step %}
### Fine-Tune or Sync Across Servers
Once saved, entries persist cleanly inside `plugins/MinionX/*.yml` so you can copy them across staging and production servers without edits.
{% endstep %}
{% endstepper %}
