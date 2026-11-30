---
description: "Autonomous SkyBlock-style minions for Paper, Purpur, and Pufferfish (1.20.4 - 1.21+) with lag-free scheduling, 6 In-Game Studios, and modular YAML configs."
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

# MinionX Official Wiki (`v1.0.5`)

{% hint style="success" %}
**Built for Server Owners & Players (`v1.0.5`):** Every feature works through both live **In-Game Studios (`/minionx`)** and clean modular YAML files, engineered for lag-free Paper servers (`~720 KB` lightweight plugin) with automatic YAML, SQLite, or MySQL data saving.
{% endhint %}

---

## What's Included Out of the Box

- **37 Built-In Minions + 3 Multi-Item Showcases:** Covers `MINER`, `FARMING`, `FORAGING`, and `COMBAT` archetypes (`amethyst`, `spider_example`, `ruby_minion`) with tier progression, animations, and custom drop tables in `minions.yml`.
- **6 In-Game Creator Studios (`/minionx`):** Design minions, tiers, fuels, multi-behavior upgrades, cosmetic skins, and external storage chests in-game with instant saving.
- **Automated Storage & Shipping:** Expand minion storage with adjacent linked chests (`storages.yml`), wake `FULL` sleeping minions automatically when capacity frees up, and sell overflow via Budget or Enchanted Hoppers (`prices.yml`).
- **Compaction, Fuels & Custom Items:** Compactor, Super Compactor 3000 (`recipes.yml`), Auto-Smelter, multi-drop upgrades, plus **ItemsAdder**, **MMOItems**, **Oraxen**, **EcoItems**, **Nexo**, and **MythicMobs** support.
- **Zero-Loss Anti-Dupe Safety:** Lag-safe tick pacing, safe YAML/SQLite/MySQL saving, full-inventory pickup escrow (`/minion claim`), crash recovery (`/minion recover`), co-op locks, and Emergency Quarantine Mode.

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
      <td><strong>Installation &amp; Quick Start</strong><br>Server requirements, Folia &amp; Paper compatibility, automatic driver setup, and generated YAML configs.</td>
      <td><a href="installation-and-quickstart.md">Installation &amp; Quick Start</a></td>
    </tr>
    <tr>
      <td><strong>Creating Minions &amp; Dashboard</strong><br>Minion Creator Studio (/minion create), all 4 archetypes in minions.yml, and 54-slot GUI.</td>
      <td><a href="dashboard-and-work-cycles.md">Creating Minions &amp; Dashboard</a></td>
    </tr>
    <tr>
      <td><strong>Tutorial: My First Custom Minion</strong><br>5-minute walkthrough creating Void Crystal from studio to recipes, prices, and chest link.</td>
      <td><a href="first-custom-minion-tutorial.md">Tutorial: My First Custom Minion</a></td>
    </tr>
    <tr>
      <td><strong>Economy &amp; Storage Chests</strong><br>Custom storage chests (Slot 8 Save), hoppers, prices.yml, FULL auto-wake, and database options.</td>
      <td><a href="economy-and-storage.md">Economy &amp; Storage Chests</a></td>
    </tr>
    <tr>
      <td><strong>Upgrades &amp; Fuels</strong><br>Multi-behavior upgrades, Super Compactor recipes, fuels.yml, and custom drop protection.</td>
      <td><a href="upgrades-and-fuels.md">Upgrades &amp; Fuels</a></td>
    </tr>
    <tr>
      <td><strong>Skins, Tiers &amp; Multi-Drops</strong><br>55 skins, per-tier styles, custom max tiers, RPG drops, and Tier/Skin Studios.</td>
      <td><a href="skins-tiers-and-drops.md">Skins, Tiers &amp; Multi-Drops</a></td>
    </tr>
    <tr>
      <td><strong>Dialogue &amp; Visuals</strong><br>Floating nametags (ALWAYS/TARGETED/DISABLED) and speech bubbles in messages.yml.</td>
      <td><a href="dialogue-and-visuals.md">Dialogue &amp; Visuals</a></td>
    </tr>
    <tr>
      <td><strong>Studios &amp; Operator Hub (/minionx)</strong><br>All 6 Creator Studios, Storage Slot 8 Save note, catalogs, kits, and hub controls.</td>
      <td><a href="studios-and-operator-hub.md">Studios &amp; Operator Hub</a></td>
    </tr>
    <tr>
      <td><strong>Offline Catch-Up &amp; Skills</strong><br>Offline fuel catch-up, AuraSkills/EcoSkills/mcMMO XP, and reward commands.</td>
      <td><a href="offline-catchup-and-skills.md">Offline Catch-Up &amp; Skills</a></td>
    </tr>
    <tr>
      <td><strong>Configs &amp; Integrations</strong><br>10 modular configs (+ head library), YAML/SQLite/MySQL storage, MythicMobs, and claim plugins.</td>
      <td><a href="configs-and-integrations.md">Configs &amp; Integrations</a></td>
    </tr>
    <tr>
      <td><strong>Security, Quarantine &amp; Crash Recovery</strong><br>Anti-theft locks, Quarantine failsafe, /minion claim escrow scenarios, and /minion recover.</td>
      <td><a href="security-commands-and-faq.md">Security, Quarantine &amp; Crash Recovery</a></td>
    </tr>
    <tr>
      <td><strong>Commands, Permissions &amp; Placeholders</strong><br>Full quick-reference list of every command, permission node, LuckPerms setup, and placeholder token.</td>
      <td><a href="commands-permissions-and-placeholders.md">Commands, Permissions &amp; Placeholders</a></td>
    </tr>
    <tr>
      <td><strong>Troubleshooting &amp; FAQ</strong><br>Common fixes for /minion give syntaxes, FULL wake, Super Compactor, and migrations.</td>
      <td><a href="troubleshooting-and-faq.md">Troubleshooting &amp; FAQ</a></td>
    </tr>
    <tr>
      <td><strong>Developer API &amp; Events</strong><br>Add-on plugin setup, Java query methods, Bukkit events, and engine/database specs.</td>
      <td><a href="developer-api.md">Developer API &amp; Events</a></td>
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
