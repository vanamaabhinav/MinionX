---
description: "In-Game Creator Studio internals, persistence targets, per-minion max-tier overrides, and multi-item upgrade requirements."
icon: wrench
---

# In-Game Studios & Tier Customization

MinionX embeds 6 visual GUI studios inside `/minionx` for live creation and atomic YAML persistence, alongside per-minion tier caps, multi-item upgrade requirements, and per-tier visual styles.

![MinionX 6 In-Game Creator Studios Overview](.gitbook/assets/studios-overview.png)

![MinionX Operator Hub](.gitbook/assets/studio-hub.png)

---

## 1. All 6 In-Game Creator & Editor Studios

### Minion Creator Studio (`/minion create` or `/minionx` Slot 19)
- Define internal ID and formatted display name, then select archetype (`MINER`, `FORAGING`, `FARMING`, or `COMBAT`).
- **Slot 10 (Target):** Accepts placed blocks, crops, saplings, vanilla Spawn Eggs on cursor, or MythicMobs IDs via chat prompt.
- **Slot 12 & Slot 13 (Drops):** Click any cursor item to clone exact metadata (display name, lore, `CustomModelData`, PDC tags) for primary/secondary drops with percentage weights.
- **Slot 15 (Skull & Grouped Families):** Set Base64/username skull texture or Shift-click to copy 12-tier head progression families in one action.
- **Slot 24 (Held Tool/Weapon):** Equip a cursor item directly into the minion's hand or cycle standard tools.
- **Slot 34 (`max-tier`) & Slot 25 (`tier-styles`):** Adjust individual max tier caps (`1`–`54`, rendering cleanly on `1.21.4+` via `item_model`) and per-tier visual styles.

### Upgrade & Hopper Studio (`/minion create upgrade` or `/minionx` Slot 25)
- Configure Upgrade ID, display name, `CustomModelData` tuner (`Slot 6`), and preset cloning (`Slot 8`).
- Build composite multi-behavior upgrades (`AUTO_SMELTER`, `COMPACTOR`, `SUPER_COMPACTOR`, `SPEED_BUFF`, `EXPANDER`, paginated `ITEM_SPREADING`) or standalone Automated Shipping hoppers (`AUTO_SELLER`) with strict mutual-exclusivity validation.
- Persists atomically to `upgrades.yml`.

### Fuel Creator Studio (`/minion create fuel` or `/minionx` Slot 23)
- Configure Fuel ID, display name, material presets, speed multipliers (`5%` / `10%` steps), enchantment glow, and duration presets (`30m`, `1h`, `2h`, `6h`, `12h`, `1d`, `3d`, `7d`, or `permanent`).
- Persists atomically to `fuels.yml`.

### Tier Creator & Editor Studio (`/minion tier [id]` or `/minionx` Slot 21)
- `/minion tier` edits global defaults in `tiers.yml`; `/minion tier <minion_id>` edits per-minion overrides in `minions.yml`.
- Supports paginated tiers (`I`–`LIV`), real-time `max-tier` controls, `0.1s` delay tuning, `1`–`15` internal storage slots, single-item `upgrade-cost` (`Slot 14`), and the **Multi-Item Requirements Editor (`Slot 16`)** with live `X/36 inv slots` overflow warnings.

### Skin Creator Studio (`/minion create skin` or `/minionx` Slot 22)
- Design reusable cosmetic skins using Base64/player skull textures, Hex/RGB leather tints, metallic armor sets, and held tools saved to `skins.yml`.

### Storage Creator Studio (`/minion create storage` or `/minionx` Slot 30)
- Build custom adjacent storage chests (`1`–`27` slots) with live centered Slot 13 symmetry previews saved to `storages.yml`.

---

## 2. Per-Minion Tier Overrides & Per-Tier Visuals (`minions.yml`)

Any tier not overridden under a minion falls back to `tiers.yml`. Once a minion reaches its custom `max-tier`, Slot 50 switches cleanly to Bedrock (`Max Tier Reached`).

```yaml
custom-minions:
  spider_example:
    display-name: "&cSpider Hunter Minion"
    archetype: COMBAT
    target-mob: SPIDER
    held-tool: IRON_SWORD
    max-tier: 5
    drops:
      - material: STRING
        amount: 2
        chance: 1.0
      - material: SPIDER_EYE
        amount: 1
        chance: 0.5
        display-name: "&cFresh Spider Eye"
        custom-model-data: 1001
        glow: true
        pdc-key: "minionx:drop"
        pdc-value: "fresh_spider_eye"
    tiers:
      1:
        action-delay: 26.0
        storage-slots: 2
        upgrade-cost: 64
        upgrade-requirements:
          - item: STRING
            amount: 64
          - item: SPIDER_EYE
            amount: 8
      2:
        action-delay: 23.0
        storage-slots: 3
        upgrade-cost: 128
        upgrade-requirements:
          - item: STRING
            amount: 128
          - item: SPIDER_EYE
            amount: 16
```
