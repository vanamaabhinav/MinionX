---
description: "Configure floating hologram nametag modes (ALWAYS, TARGETED, DISABLED), speech bubbles, and messages.yml formatting."
icon: comment-dots
---

# Dialogue & Visual Displays

MinionX keeps worlds visually lively while giving server owners full control over hologram visibility, nametag formatting, and minion speech bubbles.

![Diamond Minion Nametag In-Game](.gitbook/assets/mining-diamond.png)

---

## 1. Floating Nametags (`nametags` in `config.yml`)

Above every active minion floats its tier (Roman numeral), display name, and live state (`Working`, `Full`, `Blocked`, etc.).

### Display Modes (`nametags.mode`)
- **`ALWAYS`:** Nametags render at normal viewing distance.
- **`TARGETED`:** Hides nametags until a player walks within ~`6` blocks (uses client-side display view-range culling with zero server raycast overhead).
- **`DISABLED`:** Disables hologram entities completely for maximum entity reduction on massive networks.

### Config Snippet & Syntax (`config.yml`)

```yaml
# plugins/MinionX/config.yml
nametags:
  mode: ALWAYS   # ALWAYS, TARGETED, or DISABLED
  format: "&e[Lv.%tier_roman%] &a%minion_name% Minion &7(%status%&7)"
```

**Supported Nametag Placeholders:**
- `%tier%` / `%tier_roman%`: Numeric (`11`) or Roman (`XI`) tier level.
- `%minion_name%`: Configured minion display name.
- `%status%`: Current operating status (`Working...`, `Full`, `Blocked`).
- `%total%`: Total lifetime harvests produced by that minion.

---

## 2. Floating Speech Bubbles & Chat Formatting (`messages.yml`)

Minions periodically show short flavor quips as temporary floating holograms (`duration-seconds`) matched to their archetype (`mining`, `foraging`, `farming`, `combat`, or `general` fallback).

{% tabs %}
{% tab title="In-Game Visual Controls" %}
- **Visual Effects Toggles:** Toggle global `enable-animations`, `enable-sounds`, and `enable-particles` in `config.yml` and click **Reload Plugin** (`Slot 47` in `/minionx`) to refresh loaded minion visuals immediately.
- **Cosmetic & Tier Appearance:** Use the **Custom Skin Creator** (`/minionx` → Slot 22) to design reusable skins, or **Minion Creator Studio** (Slot 19) to customize base armor, leather RGB colors, heads, and held tools per minion.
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
- Supports both legacy `&a`–`&f` color codes and `#RRGGBB` Hex colors across `messages.yml`.
- Disable speech bubbles cleanly by setting `dialogues.enabled: false`.
{% endtab %}
{% endtabs %}
