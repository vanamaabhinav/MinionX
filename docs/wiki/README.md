---
description: "Autonomous SkyBlock-style minions for Paper, Purpur, and Pufferfish (1.20.4 - 1.21+) with 6 In-Game Studios and modular YAML configs."
icon: house
cover: .gitbook/assets/banner.png
coverY: 0
layout:
  width: default
  cover:
    visible: true
    size: hero
  title:
    visible: true
  description:
    visible: true
  tableOfContents:
    visible: true
  outline:
    visible: true
---

# MinionX User & Buyer Wiki

{% hint style="success" %}
**Built for Server Owners & Players (`v1.0.4`):** Every feature includes both live **In-Game Studios (`/minionx`)** and clean modular YAML configuration without touching code.
{% endhint %}

---

## What's Included Out of the Box

- **37 Built-In Minions + 3 Multi-Item Examples:** Covers Mining, Farming, Foraging, and Combat minions (`amethyst`, `spider_example`, `ruby_minion`) with tier progression, animations, and custom drop tables in `minions.yml`.
- **6 In-Game Creator Studios (`/minionx`):** Design minions, tiers, fuels, upgrades, cosmetic skins, and external storage chests in-game with instant persistence.
- **Automated Storage & Shipping:** Expand minion storage with adjacent linked chests (`storages.yml`) and sell overflow automatically using Budget or Enchanted Hoppers (`prices.yml`).
- **Compaction, Fuels & Custom Items:** Compactor, Super Compactor 3000 (`recipes.yml`), Auto-Smelter, multi-drop upgrades, plus ItemsAdder, MMOItems, Oraxen, EcoItems, Nexo, and MythicMobs support.
- **Anti-Dupe & Quarantine Protection:** Action locking, safe pickup escrow (`/minion claim`), crash recovery (`/minion recover`), co-op controls, and emergency Quarantine Mode (`/minion quarantine`).

![Diamond Minion Working In-Game](.gitbook/assets/mining-diamond.png)

---

## Quick Navigation

| Section | What You Will Learn |
|---|---|
| **[Dashboard & Work Cycles](dashboard-and-work-cycles.md)** | 54-slot GUI map, 5×5 to 9×9 expansion, daylight protection, and `gui` layout YAML |
| **[Economy & Storage Chests](economy-and-storage.md)** | Budget/Enchanted Hoppers, `prices.yml`, linked `storages.yml` chests, and Storage Studio |
| **[Offline Catch-Up & Skills](offline-catchup-and-skills.md)** | Time-segmented offline simulation, `skill-rewards` (AuraSkills/EcoSkills/mcMMO), and `collection-commands` |
| **[Upgrades & Fuels](upgrades-and-fuels.md)** | Super Compactor 3000, multi-behavior upgrades, fuels, `upgrades.yml`, `fuels.yml`, and Upgrade/Fuel Studios |
| **[Skins, Tiers & Multi-Drops](skins-tiers-and-drops.md)** | 55 skins, per-tier heads (`tier-styles`), multi-item costs, RPG items, and Tier/Skin/Minion Studios |
| **[Dialogue & Visuals](dialogue-and-visuals.md)** | Nametag display modes (`ALWAYS`/`TARGETED`/`DISABLED`), speech bubbles, and `messages.yml` |
| **[Studios & Operator Hub (`/minionx`)](studios-and-operator-hub.md)** | Full walkthrough of all 6 in-game Studios, catalogs, starter kits, and admin controls |
| **[Configs & Integrations](configs-and-integrations.md)** | All 11 YAML config files, protection plugins, Bedrock/Geyser support, and placeholders |
| **[Security, Commands & FAQ](security-commands-and-faq.md)** | Anti-theft rules, Quarantine Mode, `/minion backup` & `/minion migrate`, commands, and permissions |

---

## Quick Config Overview (`config.yml`)

Every major subsystem in MinionX can be enabled or toggled off cleanly in `config.yml` without leaving unused GUI clutter:

```yaml
features:
  fuels: true               # Enable fuels and speed modifiers (fuels.yml)
  upgrades: true            # Enable functional upgrades (upgrades.yml)
  automated-shipping: true  # Enable Budget/Enchanted hoppers (prices.yml)
  skins: true               # Enable cosmetic skins (skins.yml)
  storage-chests: true      # Enable adjacent storage chests (storages.yml)
  offline-catchup: true     # Enable offline simulation on chunk/server load
```

- When a feature is `false`, MinionX skips that subsystem at runtime, blends its slot smoothly into menu border panes, and skips generating its separate YAML file.
