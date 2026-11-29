---
description: "Deep guide to floating hologram nametags (ALWAYS, TARGETED, DISABLED), proximity culling, archetype speech bubbles, animations/sounds/particles, and messages.yml formatting."
icon: comment-dots
---

# Dialogue & Visual Displays

MinionX uses lightweight display entities and player-friendly floating text so islands feel alive while giving admins precise control over client rendering load and chat branding.

![Diamond Minion Nametag In-Game](.gitbook/assets/mining-diamond.png)

---

## 1. Floating Nametags & Rendering Modes (`config.yml`)

Every minion displays its Roman numeral tier, configured minion name, and real-time status (`Working...`, `Full`, `Partially Obstructed`, `No Mobs in Range!`) above its head.

### Comparing the 3 `nametags.mode` Options
| Mode | Visual Behavior | Server Performance Characteristics |
|---|---|---|
| **`ALWAYS`** *(Default)* | Hologram text stays visible at standard entity view distance. | Lightweight non-ticking display entity—best for small-to-medium servers. |
| **`TARGETED`** | Hides hologram text until a player walks within roughly **`6` blocks**. | Delegates distance culling natively to Paper's client view-range rendering (`0.1f`) with **zero server raycast overhead**—ideal for crowded SkyBlock islands. |
| **`DISABLED`** | Spawns zero floating nametag entities. | Eliminates all nametag display packets completely on massive multi-hundred-minion networks. |

### Config Snippet & Global Visual Toggles (`config.yml`)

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

**Supported Nametag Placeholders:**
- `%tier%` / `%tier_roman%`: Numeric (`11`) or Roman (`XI`) tier.
- `%minion_name%`: Minion display name.
- `%status%`: Current operating state (`Working...`, `Full`, etc.).
- `%total%`: Total lifetime harvests counter.

---

## 2. Floating Speech Bubbles & Branding Messages (`messages.yml`)

Minions occasionally spawn short temporary dialogue holograms above their heads for `duration-seconds` while idle or working:
- **Archetype Matching:** Picks randomly from `messages.mining`, `messages.foraging`, or `messages.farming` matching the minion's archetype, falling back to `messages.general` lines cleanly.
- **Full Color Support:** Both legacy `&0–&f` codes and modern `#RRGGBB` Hex colors work across `prefix`, security messages, and dialogues.

{% tabs %}
{% tab title="Live Visual Customization" %}
- **Instant Visual Hot-Reload (`/minion reload` or `/minionx` → Slot 47):** Changing `nametags.mode`, `nametags.format`, `enable-animations`, `enable-particles`, or `messages.yml` dialogues updates loaded placed minions immediately on reload without restarting the server.
- **Appearance Studios (`/minionx`):** Customize skin heads, armor colors, and held tools via **Custom Skin Creator (`Slot 22`)**, or configure per-tier armor progression inside **Minion Creator Studio (`Slot 19` → Toggle Multi-Tier Mode `Slot 25`)**.
{% endtab %}

{% tab title="YAML Configuration (messages.yml)" %}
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

**Key Explanation:**
- `dialogues.enabled`: Set `false` to disable floating quip bubbles while keeping nametags enabled.
- `duration-seconds`: Controls how long each temporary speech bubble stays visible above the minion's head (`5` seconds default).
{% endtab %}
{% endtabs %}
