---
description: "Server compatibility matrix (Java 17/21, Paper/Purpur/Pufferfish, Folia status), Paper libraries loading (~737 KB JAR), 11 generated configs, and Quick Start."
icon: download
---

# Installation & Quick Start Deployment

MinionX is engineered for Paper-based Minecraft servers with a bounded **`2.0ms` generational tick budget**, non-ticking display entities, offline simulation catch-up, and lightweight dependency loading (`~737 KB` shaded JAR).

---

## 1. Server Compatibility Matrix

| Platform / Runtime | Supported Range | Status | Technical Notes |
|---|---|---|---|
| **Paper** *(Recommended)* | `1.20.4 – 1.21+` | **Fully Supported** | Primary development target; uses Paper `libraries:` loader & entity view-range optimization. |
| **Purpur / Pufferfish** | `1.20.4 – 1.21+` | **Fully Supported** | Compatible Paper forks supporting modern Display entities and Paper APIs. |
| **Java Runtime** | **Java 17 LTS+** | **Required** | Use **Java 17+** for `1.20.4` and **Java 21 LTS** for `1.20.5 – 1.21+`. |
| **Spigot / CraftBukkit** | — | **Unsupported** | Lacks modern Paper APIs and Paper runtime `libraries:` / Display optimizations used by MinionX. |
| **Folia** | — | **Not Currently Supported *(Planned)*** | Currently relies on standard Paper world schedulers rather than regionalized `RegionScheduler` threading. |

### Lightweight JAR & Paper `libraries:` Loading
- **Shaded Plugin Size (`~737 KB`):** Only `bStats` (`3.2.1`, toggled via `metrics.enabled` in `config.yml`, plugin ID `35617`) is shaded inside `MinionX-1.0.4.jar`.
- **Automatic Startup Libraries (`plugin.yml`):** Paper downloads and caches `com.zaxxer:HikariCP:5.1.0` and `com.mysql:mysql-connector-j:8.4.0` on startup automatically (SQLite JDBC is bundled natively with Paper). Servers running behind strict firewalls must allow Maven Central access on first boot or pre-populate Paper's `libraries/` cache.

---

## 2. Step-by-Step Deployment

{% stepper %}
{% step %}
### Download `MinionX-1.0.4.jar`
Download the latest official release from [BuiltByBit](https://builtbybit.com/resources/minionx-a-minion-for-every-grind.133285/).
{% endstep %}

{% step %}
### Copy Into `plugins/`
Place `MinionX-1.0.4.jar` inside your server's `plugins/` folder (keep a backup before upgrading major config versions).
{% endstep %}

{% step %}
### Boot Server to Resolve Runtime `libraries:`
Start the server so Paper resolves `HikariCP:5.1.0` and `mysql-connector-j:8.4.0` and initializes the default `YAML` storage engine *(you can migrate to `SQLITE` or `MYSQL` anytime later via `/minion migrate`)*.
{% endstep %}

{% step %}
### Verify All `11` Generated Config Files
Confirm `plugins/MinionX/` generates cleanly with all **11 modular YAML files**:
`config.yml`, `minions.yml`, `minion_heads.yml`, `tiers.yml`, `fuels.yml`, `upgrades.yml`, `skins.yml`, `storages.yml`, `prices.yml`, `recipes.yml`, and `messages.yml`.
{% endstep %}
{% endstepper %}

---

## 3. Two-Minute Smoke Test

Verify placement, animations, holograms, dashboard slots, and `/minionx` Studios in-game right away:

```bash
/minion give <player> diamond 11
```

1. Stand on a flat **`5×5`** solid platform and place the **Diamond Minion XI** head in the center.
2. Confirm the armored minion spawns, places diamond ore tiles, mines them, and displays its floating nametag.
3. **Right-click** the minion to inspect its 54-slot dashboard, then run **`/minionx`** *(requires `minionx.admin` or OP)* to browse all **5 Catalogs** and **6 Creator Studios**.

---

## 4. Next Steps

- Ready to build custom server content? Jump to **[Tutorial: My First Custom Minion](first-custom-minion-tutorial.md)** or **[Creating Minions & Dashboard](dashboard-and-work-cycles.md)**.
- Deploying on a large network or switching to SQL? Configure `storage:` inside **[Economy & Storage Chests](economy-and-storage.md)** or **[Configs & Integrations](configs-and-integrations.md)**.
- Need help? Join **[Discord Support](https://discord.gg/b8VeXPQmSQ)**.
