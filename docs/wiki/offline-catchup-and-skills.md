---
description: "Configure offline production catch-up caps, AuraSkills/EcoSkills/mcMMO XP rewards, and collection command hooks."
icon: clock-rotate-left
---

# Offline Production, RPG Skills & Collections

Minions continue progressing when players log off or chunks unload, and reward players with RPG skill XP and collection progress upon claiming harvests.

---

## 1. Offline Production & Catch-Up Simulation

When chunks reload or the server restarts, MinionX evaluates elapsed downtime since each minion's last action:

- **Time-Segmented Evaluation:** Splits downtime across active temporary fuel expiration boundaries so a fuel doesn't boost hours after it would have burned out.
- **Cycle-by-Cycle Saturation:** Simulates completed production cycles using equipped upgrades (Compactor, Super Compactor 3000, Auto-Smelter, Spreading). Once internal inventory + linked external chests fill up, the minion stops at `FULL` unless an `AUTO_SELLER` hopper converts remaining overflow into coins.
- **Unpriced Item Safety:** Items set to `0.0` in `prices.yml` pause offline overflow rather than being discarded.

### Config Snippet & Syntax (`config.yml`)

```yaml
features:
  offline-catchup: true     # Master toggle for offline catch-up calculations

settings:
  max-offline-hours: 168    # Cap simulated downtime (168 = 7 days, -1 = unlimited, 0 = disabled)
```

**Key Explanation:**
- `features.offline-catchup`: Enables or disables downtime calculation on chunk/world load.
- `settings.max-offline-hours`: Prevents multi-month inflation (`168` = 7 days). Players with `minionx.offline.unlimited` or OP bypass this cap.

---

## 2. RPG Skill Rewards (`AuraSkills`, `EcoSkills`, `mcMMO`)

When players withdraw drops (via **Collect All** in Slot 48 or individual slots), MinionX automatically grants matching RPG skill XP to **AuraSkills**, **EcoSkills**, or **mcMMO** if installed.

### Config Snippet & Syntax (`config.yml`)

```yaml
skill-rewards:
  types:
    cobblestone:
      skill: "mining"       # Supported: mining, foraging, farming, combat, fishing, agility, alchemy, enchanting
      xp-per-item: 1.0      # Skill XP awarded per claimed item
    diamond:
      skill: "mining"
      xp-per-item: 5.0
    wheat:
      skill: "farming"
      xp-per-item: 2.0
    oak:
      skill: "foraging"
      xp-per-item: 3.0
    zombie:
      skill: "combat"
      xp-per-item: 4.0
```

**Key Explanation:**
- `types.<minion_id>.skill`: Skill category name routed to AuraSkills, EcoSkills, or mcMMO.
- `xp-per-item`: Experience multiplier per individual item claimed (for example, claiming `64` diamonds gives `320.0` Mining XP).

---

## 3. Collection Tracking & Custom Command Rewards

MinionX updates **EcoCollections** and **SuperiorSkyblock2** Island Collections automatically on harvest claims with zero command configuration required.

For custom quests, battlepasses, or third-party collection plugins, configure `collection-commands` in `config.yml`:

```yaml
collection-commands:
  enabled: true
  # Runs on EVERY item claim across all minion types
  global: []
  # Example:
  #   - "collections add %player% %item% %amount%"
  # Runs ONLY when claiming from specific minion IDs
  types:
    cobblestone: []
    # Example:
    #   - "quests progress %player% mine_cobble %amount%"
```

**Supported Tokens & Math:**
- Includes `%player%`, `%player_uuid%`, `%amount%`, `%item%`, `%minion_type%`, `%minion_type_id%`, `%minion_tier%`, `%minion_tier_roman%`, `{amount * 1.5}` inline math expressions, and external **PlaceholderAPI** placeholders.

---

## 4. Using `/minionx` with Custom Skill & Reward Minions

When you create a brand-new custom minion inside the **Minion Creator Studio** (`/minionx` → Slot 19), you can immediately test drops via **Admin Starter Kits** (`/minionx` → Slot 32) or **Minions Catalog** (Slot 10), then add matching `<new_id>` entries under `skill-rewards.types` and `collection-commands.types` in `config.yml` and click **Reload Plugin** (`Slot 47`).
