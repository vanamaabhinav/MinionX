---
description: "How to customize floating nametag formats, culling modes (ALWAYS, TARGETED, DISABLED), custom chat prefixes, and archetype speech bubbles in config.yml & messages.yml."
icon: comment-dots
---

# Dialogue & Visual Displays

MinionX renders floating hologram status text and ambient quips above placed minions while letting server owners tune visual styling, custom dialogue pools, and packet load.

---

## 1. How to Customize Nametag Formats, Colors & Speech Bubbles

Customize your server prefix, add new archetype dialogue lines, change hologram colors, or swap rendering modes live—with changes pushed to active minions right after **`/minion reload`**.

{% tabs %}
{% tab title="Live Visual Reload & Studio Shortcuts" %}
1. **Nametag Format & Culling Mode (`plugins/MinionX/config.yml`):** Edit `nametags.format`, switch `nametags.mode` (`ALWAYS`, `TARGETED`, `DISABLED`), or toggle `settings.enable-animations`, `enable-sounds`, and `enable-particles`.
2. **Custom Speech Bubbles & Prefix (`plugins/MinionX/messages.yml`):** Edit `prefix` (supports `&0–&f` and `#RRGGBB` Hex), tweak `dialogues.format` & `duration-seconds`, and append custom lines under `general`, `mining`, `foraging`, or `farming`.
3. **Instant Hot-Reload (`/minion reload` or `/minionx` → Slot 47):** Loaded minions update their floating holograms and appearance immediately without restarting the server.
4. **Equipment & Skull Appearance (`/minionx`):** Pair visual tuning with **Custom Skin Creator (`Slot 22`)** or per-tier progressive looks inside **Minion Creator Studio (`Slot 19` → `Slot 25`)**.
{% endtab %}

{% tab title="YAML Configuration (config.yml & messages.yml)" %}
```yaml
# plugins/MinionX/config.yml
settings:
  enable-animations: true   # Arm swings and placement/harvest animations
  enable-sounds: true       # Placement, chest link, and upgrade sound effects
  enable-particles: true    # Working action & storage chest linking particles

nametags:
  mode: ALWAYS              # ALWAYS, TARGETED, or DISABLED
  format: "&e[Lv.%tier_roman%] &a%minion_name% Minion &7(%status%&7)"
```

```yaml
# plugins/MinionX/messages.yml
prefix: "&6&l[Minion&c&lX&6&l] &r"

dialogues:
  enabled: true
  format: "&e\"%message%\""
  duration-seconds: 5
  messages:
    general:
      - "Hard at work!"
      - "Look at all these resources!"
    mining:
      - "Strike the earth!"
      - "Found another vein!"
    foraging:
      - "Timber! That was a big tree!"
    farming:
      - "Crops are growing fast!"
```
{% endtab %}
{% endtabs %}

---

## 2. Built-In Visual Defaults & Rendering Modes

### Comparing the 3 `nametags.mode` Options
| Mode | Visual Behavior | Server Performance Characteristics |
|---|---|---|
| **`ALWAYS`** *(Default)* | Hologram text stays visible at standard entity view distance. | Lightweight non-ticking display entity—best for small-to-medium servers. |
| **`TARGETED`** | Hides hologram text until a player walks within roughly **`6` blocks**. | Delegates distance culling natively to client view-range rendering with **zero server raycast overhead**—ideal for crowded SkyBlock islands. |
| **`DISABLED`** | Spawns zero floating nametag entities. | Eliminates all nametag display packets completely on massive multi-hundred-minion networks. |

### Supported Placeholders & Speech Matching
- **Nametag Tokens:** `%tier%` (`11`), `%tier_roman%` (`XI`), `%minion_name%`, `%status%` (`Working...`, `Full`, `Partially Obstructed`, `No Mobs in Range!`), and `%total%` (lifetime harvested count).
- **Live Status Transitions:** Whenever a `FULL` sleeping minion receives an adjacent chest, working compressor, shipping hopper, tier upgrade, or direct chest space removal, its hologram clears `(Full)` back to `Working` right away without waiting for a player relog.
- **Built-In Speech Pools (`messages.yml`):** Automatically matches a minion's archetype (`mining`, `foraging`, `farming`) and falls back gracefully to `general` lines on combat or custom types, supporting both legacy `&` codes and `#RRGGBB` Hex colors.


---

## 3. Advanced: Display Culling & Client View-Range Rendering

- **`TARGETED` Mode Optimization (`0.1f` View Range):** Rather than scheduling server-side raycasts or player-distance loops every tick to hide/show distant holograms, `TARGETED` sets the underlying Display entity view-range scalar to `0.1f`, delegating visibility clipping natively to the Minecraft client and Paper chunk packet pipeline with zero server CPU raycast overhead.
- **Zero-Allocation Disabled Mode (`DISABLED`):** Skips spawning nametag entities completely while preserving internal status tracking (`Working`, `Full`, `Partially Obstructed`, `No Mobs in Range!`) inside Dashboard **Slot 4**.
