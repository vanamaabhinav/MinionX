---
description: "Server compatibility (Java 17/21, Paper/Purpur/Pufferfish, Folia status), simple drag-and-drop installation, all 10 generated config files (+ bundled head library), and a quick smoke test."
icon: download
---

# Installation & Quick Start Deployment

MinionX is built for Paper-based Minecraft servers with lag-free minion scheduling, offline production catch-up, and a lightweight (`~720 KB`) plugin file that downloads database drivers automatically if needed.

---

## 1. Server Compatibility

| Platform / Runtime | Supported Versions | Status | Notes |
|---|---|---|---|
| **Paper** *(Recommended)* | `1.20.4 – 1.21+` | **Fully Supported** | Primary server target with best entity & hologram performance. |
| **Purpur / Pufferfish** | `1.20.4 – 1.21+` | **Fully Supported** | Compatible Paper forks supporting modern holograms and menus. |
| **Java Runtime** | **Java 17+** | **Required** | Use **Java 17+** for `1.20.4`, or **Java 21 LTS** for `1.20.5 – 1.21+`. |
| **Spigot / CraftBukkit** | — | **Unsupported** | Requires Paper features and hologram optimizations unavailable on Spigot/CraftBukkit. |
| **Folia** | — | **Not Currently Supported *(Planned)*** | Multi-threaded Folia region scheduling is not yet supported. |

### Zero Manual Driver Downloads Needed
- MinionX stays small (`~720 KB`) and automatically lets Paper fetch optional MySQL/database pooling drivers on first startup—so there are no extra dependency JARs to download manually. *(SQLite works completely offline out of the box.)*

---

## 2. Step-by-Step Installation

{% stepper %}
{% step %}
### Download `MinionX-1.0.5.jar`
Download the latest release from [BuiltByBit](https://builtbybit.com/resources/minionx-a-minion-for-every-grind.133285/).
{% endstep %}

{% step %}
### Drop Into `plugins/`
Place `MinionX-1.0.5.jar` inside your server's `plugins/` folder *(always keep a backup before upgrading major versions)*.
{% endstep %}

{% step %}
### Start Your Server
Start the server so MinionX loads its required libraries cleanly and initializes the default `YAML` storage format *(you can switch to `SQLITE` or `MYSQL` later anytime with `/minion migrate`)*.
{% endstep %}

{% step %}
### Verify Generated Config Files
Confirm `plugins/MinionX/` generates cleanly with **10 editable YAML config files**:
`config.yml`, `minions.yml`, `tiers.yml`, `fuels.yml`, `upgrades.yml`, `skins.yml`, `storages.yml`, `prices.yml`, `recipes.yml`, and `messages.yml`. *(The bundled 12-tier skull texture catalog, `minion_heads.yml`, loads automatically from inside the plugin JAR.)*
{% endstep %}
{% endstepper %}

---

## 3. Two-Minute In-Game Verification

Test minion placement, holograms, work cycles, and `/minionx` Studios right away:

```bash
/minion give <player> diamond 11
```

1. Stand on a flat **`5×5`** solid platform and place the **Diamond Minion XI** item in the center.
2. Confirm the minion spawns with armor, tool, animated movement, and floating status nametag.
3. **Right-click** the minion to open its 54-slot dashboard, then run **`/minionx`** *(requires `minionx.admin` or OP)* to open the Operator Hub and **6 Creator Studios**.

---

## 4. Next Steps

- Build your first custom minion in 5 minutes: **[Tutorial: My First Custom Minion](first-custom-minion-tutorial.md)** or **[Creating Minions & Dashboard](dashboard-and-work-cycles.md)**.
- Setting up external storage chests or database saving? See **[Economy & Storage Chests](economy-and-storage.md)** or **[Configs & Integrations](configs-and-integrations.md)**.
- Looking for technical database/developer engine specs? See **[Developer API & Technical Reference](developer-api.md)**.
- Need help? Join **[Discord Support](https://discord.gg/b8VeXPQmSQ)**.
