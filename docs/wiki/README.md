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

## Explore the Wiki

<table data-view="cards">
  <thead>
    <tr>
      <th></th>
      <th data-hidden data-card-target data-type="content-ref"></th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Creating Minions &amp; Dashboard</strong><br>Step-by-step Minion Creator Studio (/minion create), minions.yml archetypes, 54-slot GUI, and radius caps.</td>
      <td><a href="dashboard-and-work-cycles.md">Creating Minions &amp; Dashboard</a></td>
    </tr>
    <tr>
      <td><strong>Economy &amp; Storage Chests</strong><br>Budget/Enchanted Hoppers, prices.yml, linked chests (3-27 slots), and Storage Studio.</td>
      <td><a href="economy-and-storage.md">Economy &amp; Storage Chests</a></td>
    </tr>
    <tr>
      <td><strong>Upgrades &amp; Fuels</strong><br>Super Compactor 3000, multi-behavior upgrades, fuels.yml, and Upgrade/Fuel Studios.</td>
      <td><a href="upgrades-and-fuels.md">Upgrades &amp; Fuels</a></td>
    </tr>
    <tr>
      <td><strong>Skins, Tiers &amp; Multi-Drops</strong><br>55 skins, per-tier styles, custom max tiers, RPG items, and Tier/Skin Studios.</td>
      <td><a href="skins-tiers-and-drops.md">Skins, Tiers &amp; Multi-Drops</a></td>
    </tr>
    <tr>
      <td><strong>Offline Catch-Up &amp; Skills</strong><br>Time-segmented offline simulation, AuraSkills/EcoSkills/mcMMO XP, and collections.</td>
      <td><a href="offline-catchup-and-skills.md">Offline Catch-Up &amp; Skills</a></td>
    </tr>
    <tr>
      <td><strong>Dialogue &amp; Visual Displays</strong><br>Nametag modes (ALWAYS/TARGETED/DISABLED) and speech bubbles in messages.yml.</td>
      <td><a href="dialogue-and-visuals.md">Dialogue &amp; Visual Displays</a></td>
    </tr>
    <tr>
      <td><strong>Studios &amp; Operator Hub (/minionx)</strong><br>Guided tour of all 6 Creator Studios, catalogs, starter kits, and admin controls.</td>
      <td><a href="studios-and-operator-hub.md">Studios &amp; Operator Hub</a></td>
    </tr>
    <tr>
      <td><strong>Configs &amp; Integrations</strong><br>All 11 YAML configs, MythicMobs, claims, custom items, Bedrock, and PAPI tokens.</td>
      <td><a href="configs-and-integrations.md">Configs &amp; Integrations</a></td>
    </tr>
    <tr>
      <td><strong>Security, Commands &amp; FAQ</strong><br>Anti-theft locks, /minion claim, Quarantine Mode, backups, migrations, and commands.</td>
      <td><a href="security-commands-and-faq.md">Security, Commands &amp; FAQ</a></td>
    </tr>
  </tbody>
</table>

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
