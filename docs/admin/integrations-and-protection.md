---
description: "MythicMobs, 9-point claim protection (SuperiorSkyblock2, BentoBox, WorldGuard, GriefPrevention, Towny, Lands), economy, skills, and PAPI."
icon: plug
layout:
  width: wide
---

# Plugin Integrations, Protection Hooks & Placeholders

MinionX detects supported third-party plugins on startup and `/minion reload`, enforcing permission checks across each minion's center and full working boundary.

---

## 1. MythicMobs (`v4` & `v5`)

Combat minions spawn MythicMobs bosses/mobs via `MythicBukkit.get().getMobManager().spawnMob()` when `target-mob` matches an internal MythicMobs ID:

```yaml
custom-minions:
  skeletal_knight_minion:
    display-name: "&6Skeletal Knight Minion"
    archetype: COMBAT
    target-mob: "SkeletalKnight"
    held-tool: DIAMOND_SWORD
    drops:
      - material: BONE
        amount: 2
        chance: 1.0
      - item: "mmoitems:SWORD:BONE_DAGGER"
        amount: 1
        chance: 0.15
```

- Spawned mobs carry `minion_spawned_mob` and `minion_owner_id` PDC tags with `setRemoveWhenFarAway(false)`. Manual player kills fall through to normal MythicMobs loot/XP handlers.

---

## 2. SkyBlock & Land Protection Hooks

MinionX verifies **9 perimeter checkpoints** (center + working-area boundary corners for `5×5`, `7×7`, or `9×9`) so minions cannot breach adjacent claims:

- **SuperiorSkyblock2:** Verifies `SuperiorSkyblockAPI.getPlayer(player).getIsland()` permissions and automatically credits island collections via `island.handleBlockBreak(material, amount)` on item claims.
- **BentoBox:** Verifies `IslandsManager.getIslandAt(location)` membership/permissions.
- **WorldGuard:** Validates region build and block-placement flags.
- **GriefPrevention:** Validates `allowBuild` for placement/radius and `allowContainers` for chest/GUI access.
- **Towny:** Validates plot build permissions via `TownyAPI`.
- **Lands:** Validates `canBuild` and `canAccess` via `LandsIntegration`.

---

## 3. Economy, Custom Items & RPG Skills

- **Economy (`Vault` & `RoyaleEconomy`):** Budget (`0.50`) and Enchanted (`0.90`) Hoppers deposit overflow coin balances via `Vault` when `EconomyHook.hasEconomy()` is active; if unavailable, earned coins remain accumulated safely in Slot 28.
- **Custom Item Packs:** Supports `itemsadder:<namespace>:<id>`, `itemsadder:<id>`, `mmoitems:<TYPE>:<ID>`, `oraxen:<id>`, `ecoitems:<id>`, and `nexo:<id>` plus direct GUI item cloning in `/minion create`.
- **RPG Skills (`AuraSkills`, `EcoSkills`, `mcMMO`):** Configured in `config.yml` under `skill-rewards.types`:

```yaml
skill-rewards:
  types:
    cobblestone:
      skill: "mining"
      xp-per-item: 1.0
    wheat:
      skill: "farming"
      xp-per-item: 2.0
    zombie:
      skill: "combat"
      xp-per-item: 4.0
```

- **Bedrock Edition (`GeyserMC` & `Floodgate`):** Touch-friendly pagination enabled when `settings.geyser-touch-friendly: true`.

---

## 4. Placeholders Reference

### Global PlaceholderAPI (`%minionx_...%`)
Available in external plugins (TAB, scoreboards, DeluxeMenus, holograms):

| Placeholder | Output | Scope |
|---|---|---|
| `%minionx_placed%` | Integer | Per-player active minions |
| `%minionx_limit%` | Integer / `Unlimited` | Effective cap (base + bonus, or bypass) |
| `%minionx_available%` | Integer / `Unlimited` | Remaining available minion slots |
| `%minionx_bonus%` | Integer | Bonus slots granted |
| `%minionx_quarantine_status%` | `&cQUARANTINED` / `&aNORMAL` | Global (works without player) |
| `%minionx_is_quarantined%` | `true` / `false` | Global (`%minionx_quarantined%` alias) |

### Internal Config & Message Placeholders (`config.yml` / `messages.yml`)
- **`collection-commands`:** `%player%`, `%player_uuid%`, `%amount%`, `%item%`, `%item_material%`, `%minion_type%`, `%minion_type_id%`, `%tier%`, `%tier_roman%`, `%minion_tier%`, `%minion_tier_roman%`, `%total_harvested%`, `%stored%`, `%max_capacity%`, `%x%`, `%y%`, `%z%`, `%world%`, `%minion_has_storage%`, `%minion_storage_name%`, `%minion_storage_used%`, `%minion_storage_capacity%`, `%minion_storage_full%`, `{expression}`, plus external PAPI tags.
- **`nametags.format` / `dialogues.format`:** `%tier%`, `%tier_roman%`, `%minion_name%`, `%status%`, `%total%`, `%message%`.
- **`gui.head-lore` / item lores:** `%delay%`, `%harvested%`, `%stored%`, `%capacity%`, `%status%`, `%name%`, `%id%`, `%ratio%`, `%coins%`, `%type%`, `%slots%`.
- **`messages.yml` alerts:** `%minion%`, `%type%`, `%tier%`, `%cost%`, `%material%`, `%amount%`, `%xp%`, `%fuel%`, `%time%`, `%limit%`, `%owner%`.
