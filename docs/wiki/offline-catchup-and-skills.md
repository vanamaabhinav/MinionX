---
description: "How to configure RPG Skill XP (AuraSkills, EcoSkills, mcMMO) and custom console collection-commands for new custom minions, plus offline catch-up defaults."
icon: clock-rotate-left
---

# Offline Production, RPG Skills & Collections

MinionX avoids background chunk-loading lag by pausing tick tasks when chunks unload or the server restarts—then calculating deterministic **offline catch-up** as soon as players return.

---

## 1. How to Wire Custom Minions into RPG Skills & Command Rewards

Whenever you create a brand-new minion in `/minion create` or `minions.yml` (such as `void_crystal` or `ruby_minion`), you can reward **AuraSkills**, **EcoSkills**, **mcMMO**, or any custom quest/collection plugin when players claim its drops.

{% tabs %}
{% tab title="Skill Rewards & Command Rewards Setup (config.yml)" %}
1. Note your new minion's exact lowercase YAML ID *(e.g. `void_crystal` or `ruby_minion`)*.
2. Add an entry under `skill-rewards.types.<minion_id>` in `plugins/MinionX/config.yml` specifying `skill:` and `xp-per-item:`.
3. Add console commands under `collection-commands.types.<minion_id>` *(for minion-specific rewards)* or `collection-commands.global` *(for every claim)*—using tokens like `%player%`, `%amount%`, and `{amount * 1.5}` inline math.
4. Click **Reload Plugin (`Slot 47`)** in **`/minionx`** *(or run `/minion reload`)*, pull your custom minion from **Admin Starter Kits (`Slot 32`)** or **Minions Catalog (`Slot 10`)**, and claim items via **Collect All (`Slot 48`)** or chest pickup to test!

```yaml
# plugins/MinionX/config.yml
skill-rewards:
  types:
    void_crystal:
      skill: "mining"       # Supported: mining, foraging, farming, combat, fishing, agility, alchemy, enchanting
      xp-per-item: 6.5      # XP awarded per item collected
    ruby_minion:
      skill: "mining"
      xp-per-item: 4.0

collection-commands:
  enabled: true
  global: []
  # Example running on EVERY claim:
  #   - "collections add %player% %item% %amount%"
  types:
    void_crystal:
      - "quests progress %player% harvest_void %amount%"
    ruby_minion:
      - "battlepass xp give %player% {amount * 0.5}"
```
{% endtab %}

{% tab title="Offline Simulation Caps (config.yml)" %}
Tune global downtime simulation limits cleanly in `plugins/MinionX/config.yml`:

```yaml
# plugins/MinionX/config.yml
features:
  offline-catchup: true     # Master toggle for offline catch-up calculations

settings:
  max-offline-hours: 168    # Cap simulated downtime: 168 = 7 days, -1 = unlimited, 0 = disabled
```

- Players with `minionx.offline.unlimited` (or OP) bypass `max-offline-hours`.
- Setting `max-offline-hours: 0` or `features.offline-catchup: false` turns off offline generation while leaving live chunk-loaded production running.
{% endtab %}
{% endtabs %}

---

## 2. Built-In RPG Skill Defaults & Native Integrations

### Built-In `skill-rewards.types` Examples (`config.yml`)
| Minion ID | Default Skill | XP per Item |
|---|---|---|
| `cobblestone` | `mining` | `1.0` |
| `diamond` | `mining` | `5.0` |
| `wheat` | `farming` | `2.0` |
| `oak` | `foraging` | `3.0` |
| `zombie` | `combat` | `4.0` |

- **Auto-Detected RPG Hooks:** **AuraSkills**, **EcoSkills**, and **mcMMO** link automatically on startup and `/minion reload`. Unmapped custom minion IDs silently grant normal collection claims without errors.
- **Zero-Config Native Collections (`EcoCollections` & `SuperiorSkyblock2`):** Player collections (EcoCollections) and Island Collections (SuperiorSkyblock2) increment automatically on item collection without extra command syntax.

### Supported Command Tokens & Math (`collection-commands`)
- **Available Tokens:** `%player%`, `%player_uuid%`, `%amount%`, `%item%`, `%item_material%`, `%minion_type%`, `%minion_type_id%`, `%tier%`, `%tier_roman%`, `%minion_tier%`, `%minion_tier_roman%`, `%total_harvested%`, `%stored%`, `%max_capacity%`, `%x%`, `%y%`, `%z%`, `%world%`, `%minion_has_storage%`, `%minion_storage_name%`, `%minion_storage_used%`, `%minion_storage_capacity%`, `%minion_storage_full%`.
- **Inline Arithmetic & PlaceholderAPI:** Evaluates `{expression}` formulas *(such as `{amount * 1.5}`)* and expands external PlaceholderAPI placeholders on every executed command.

---

## 3. Time-Segmented Offline Catch-Up Pipeline

1. **Elapsed Downtime Check:** Measures real time since the minion's last completed cycle, capped cleanly by `settings.max-offline-hours` (`168h` default).
2. **Exact Fuel Expiration Splitting:** Temporary fuels do **not** apply unfairly across an entire offline window—MinionX splits simulation time cleanly at the remaining fuel expiration timestamp, running fast boosted cycles while active fuel burns and base-delay cycles afterward.
3. **Full Upgrade Pipeline:** Simulated offline harvests apply equipped **Auto-Smelter**, **Compactor / Super Compactor 3000**, and **Item Spreading** rules identically to online cycles.
4. **Saturation & Overflow:** Once internal storage and any adjacent linked storage chest fill up, the minion pauses cleanly at `FULL`—or routes remaining cycles through an equipped **Slot 28 Automated Shipping Hopper** *(stopping safely on `0.0`-priced items)*.
