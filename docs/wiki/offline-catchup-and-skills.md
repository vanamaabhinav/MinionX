---
description: "Deep dive into time-segmented offline production catch-up, fuel burn boundaries, RPG skill XP hooks (AuraSkills, EcoSkills, mcMMO), and collection command rewards."
icon: clock-rotate-left
---

# Offline Production, RPG Skills & Collections

MinionX avoids background chunk-loading lag by pausing tick tasks when chunks unload or the server stops—then running deterministic **offline catch-up** as soon as players return or chunks load.

---

## 1. Time-Segmented Offline Catch-Up Simulation

### Step-by-Step How Offline Catch-Up Computes Production
1. **Elapsed Window Check:** Measures downtime since the minion's last recorded cycle, clamped cleanly by `settings.max-offline-hours` (default `168` hours = `7` days; players with `minionx.offline.unlimited` or OP bypass the cap).
2. **Fuel Expiration Boundaries:** Instead of assuming a temporary fuel boosted all `168` hours, MinionX splits downtime cleanly at the exact remaining fuel expiration timestamp—running fast boosted cycles while fuel burned, then standard base-delay cycles afterward.
3. **Full Modifier Pipeline:** Simulated offline harvests apply equipped **Auto-Smelter**, **Compactor / Super Compactor 3000**, and **Item Spreading** upgrades identically to live harvests.
4. **Capacity Saturation & Overflow:** Once internal slots and adjacent linked storage chests saturate, the minion enters `FULL` cleanly unless an Automated Shipping hopper (`Slot 28`) converts remaining cycles into coins—stopping safely on items priced at `0.0` so nothing is ever lost.

### Config Snippet & Syntax (`config.yml`)

```yaml
# plugins/MinionX/config.yml
features:
  offline-catchup: true     # Master toggle for offline catch-up calculations

settings:
  max-offline-hours: 168    # Cap simulated downtime (168 = 7 days, -1 = unlimited, 0 = disabled)
```

**Key Explanation:**
- Setting `max-offline-hours: 0` (or `features.offline-catchup: false`) disables offline generation while keeping live chunk-loaded production running.
- Setting `max-offline-hours: -1` removes the cap for all players globally.

---

## 2. RPG Skill Rewards (`AuraSkills`, `EcoSkills`, `mcMMO`)

Skill experience awards automatically whenever a player claims resources—either via **Collect All (`Slot 48`)** or clicking individual stacks inside internal storage or linked chests.

{% tabs %}
{% tab title="Supported Skills & Formula" %}
- **Detected Plugins:** Automatically hooks **AuraSkills**, **EcoSkills**, and **mcMMO** on startup and `/minion reload`.
- **Calculation:** `total_xp = claimed_item_count × xp-per-item`.
- **Supported Skill Keys:** `mining`, `foraging`, `farming`, `combat`, `fishing`, `agility`, `alchemy`, `enchanting`.
- Unconfigured minion IDs simply award vanilla collection feedback without throwing errors.
{% endtab %}

{% tab title="YAML Configuration (config.yml)" %}
```yaml
# plugins/MinionX/config.yml
skill-rewards:
  types:
    cobblestone:
      skill: "mining"       # Target RPG skill name
      xp-per-item: 1.0      # Skill XP granted per item claimed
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
{% endtab %}
{% endtabs %}

---

## 3. Collection Integrations & Console Command Rewards

- **Zero-Config Natives (`EcoCollections` & `SuperiorSkyblock2`):** Collecting drops automatically advances player collections in EcoCollections and Island Collections in SuperiorSkyblock2 without writing commands.
- **Custom Plugins (`collection-commands` in `config.yml`):** Run custom console commands on every claim for quests, battlepasses, leveling, or custom economy rewards:

```yaml
# plugins/MinionX/config.yml
collection-commands:
  enabled: true
  # Runs on EVERY collection event across all minion types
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
- Player & minion tokens: `%player%`, `%player_uuid%`, `%amount%`, `%item%`, `%item_material%`, `%minion_type%`, `%minion_type_id%`, `%minion_tier%`, `%minion_tier_roman%`, `%total_harvested%`, `%stored%`, `%max_capacity%`, `%x%`, `%y%`, `%z%`, `%world%`, `%minion_has_storage%`, `%minion_storage_name%`, `%minion_storage_used%`, `%minion_storage_capacity%`, `%minion_storage_full%`.
- Evaluates `{expression}` inline math (e.g., `{amount * 1.5}`) and resolves external **PlaceholderAPI** placeholders automatically.

---

## 4. Testing Custom Minion Rewards via `/minionx`

After creating a custom minion in **Minion Creator Studio** (`/minionx` → **Slot 19**), test its drops cleanly via **Admin Starter Kits (Slot 32)** or **Minions Catalog (Slot 10)**, add its `<id>` entry under `skill-rewards.types` and `collection-commands.types` in `config.yml`, and click **Reload Plugin (Slot 47)** for immediate activation.
