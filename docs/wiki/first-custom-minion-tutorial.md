---
description: "5-minute end-to-end hands-on tutorial: create a custom Void Crystal minion in-game, hook custom drops into recipes.yml & prices.yml, and test with an adjacent chest."
icon: graduation-cap
---

# Tutorial: My First Custom Minion (5 Minutes)

Follow this step-by-step walkthrough to design a brand-new **Void Crystal Minion** inside Minecraft, add rare custom drops, wire it into Super Compactor 3000 + Automated Shipping + Skill XP, and test it live on your server.

---

## What You Will Build
- **Minion ID:** `void_crystal` (`&5Void Crystal`, `MINER` archetype mining `AMETHYST_BLOCK`)
- **Drops:** `2x AMETHYST_SHARD` (`100%`) + rare `&dCharged Void Shard` (`15%`)
- **Custom Cap:** Max tier capped cleanly at **Tier VII** with an animated `12`-tier skull family
- **Economy Wiring:** Enchanted compression (`recipes.yml`) + hopper sell value (`prices.yml`) + Mining XP (`config.yml`)

---

## Step 1: Create the Minion in `/minion create`

{% stepper %}
{% step %}
### Open Minion Creator Studio
Run **`/minion create`** *(or **`/minionx`** → **Slot 19 Anvil**)* to open the interactive template editor.
{% endstep %}

{% step %}
### Set Identity (`Slot 2`) & Archetype (`Slot 6`)
1. Click **Slot 2 (`Name Tag`)** and type ID `void_crystal`, then set display name `&5Void Crystal`.
2. Ensure **Slot 6** is set to **`MINER`** *(cycles `MINER` → `COMBAT` → `FORAGING` → `FARMING`)*.
{% endstep %}

{% step %}
### Assign Target Block & Held Pickaxe (`Slots 10 & 24`)
1. Hold an **`AMETHYST_BLOCK`** in your hand/cursor and click **Slot 10** (`Target Resource`).
2. Hold a **`NETHERITE_PICKAXE`** (or any custom textured pickaxe) on your cursor and click **Slot 24** (`Hand Tool`).
{% endstep %}

{% step %}
### Configure Multi-Drop Loot (`Slots 12 & 13`)
1. Drop **`AMETHYST_SHARD`** onto **Slot 12** (`Primary Drop`, `100%` rate).
2. Grab an **`ECHO_SHARD`** *(optional: rename `&dCharged Void Shard` or drop an ItemsAdder/MMOItems gem on cursor)* onto **Slot 13** (`Secondary Drop`) and Left-click until chance shows **`15%`**.
{% endstep %}

{% step %}
### Style Head, Armor & Cap Tier VII (`Slots 15, 16, 34`)
1. **Shift-Click Slot 15 (`Skull Texture`)** to open Grouped 12-Tier Head Families, click any amethyst/gem family, and apply **Slot 50** to copy progressive tier heads in one step!
2. Set purple-tinted **`LEATHER_CHESTPLATE`** (`#7C3AED`) in **Slot 16**.
3. Tune **Slot 34 (`max-tier`)** down to **`7`** *(or open **Per-Minion Tier Studio** via **Slot 31** to set Tier 1–7 delays and multi-item costs)*.
{% endstep %}

{% step %}
### Save & Deploy (`Slot 49`)
Click **Save & Deploy (`Slot 49`, Emerald Block)**. MinionX writes `void_crystal` atomically into `plugins/MinionX/minions.yml`, registers it live, and hands you a **Tier I Void Crystal Minion**!
{% endstep %}
{% endstepper %}

---

## Step 2: Wire Drops Into Compression, Hoppers & RPG Skills

Open your server files under `plugins/MinionX/` and add optional economy hooks for your new drop:

```yaml
# 1. plugins/MinionX/recipes.yml (Super Compactor 3000 conversion)
compression-recipes:
  amethyst:
    input: AMETHYST_SHARD
    input-amount: 160
    output:
      material: AMETHYST_BLOCK
      display-name: "&dEnchanted Amethyst"
      glow: true

# 2. plugins/MinionX/prices.yml (Automated Shipping hopper pricing)
custom-prices:
  charged_void_shard:
    material: ECHO_SHARD
    display-name: "&dCharged Void Shard"
    price: 45.0

# 3. plugins/MinionX/config.yml (AuraSkills/EcoSkills/mcMMO XP on claim)
skill-rewards:
  types:
    void_crystal:
      skill: "mining"
      xp-per-item: 5.0
```

Apply your YAML additions immediately without restarting:

```bash
/minion reload
```

---

## Step 3: Spawn, Test & Verify `FULL` Auto-Resume

1. Spawn any tier directly using the exact `/minion give` syntax:
   ```bash
   /minion give <your_name> void_crystal 1
   /minion give <your_name> storage small_storage 1
   ```
2. Place **Void Crystal Minion I** on a `5×5` stone floor and watch it generate and harvest Amethyst Blocks.
3. Even if internal slots reach **`FULL`** (`(Full)` appears on its hologram), placing `small_storage` directly beside the minion links the chest, **automatically wakes the minion**, clears `(Full)`, and resumes harvesting right away!

{% hint style="success" %}
Want custom `tiers:` delays, custom `upgrade-requirements:` recipes, or **Foraging / Farming / Combat MythicMobs** templates? See **[Creating Minions & Dashboard](dashboard-and-work-cycles.md)** for copy-paste YAML examples across all 4 archetypes!
{% endhint %}
