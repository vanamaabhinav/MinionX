---
description: "System requirements, Java 17/21 compatibility, Paper libraries resolution, and quick start deployment."
icon: download
---

# System Requirements & Quick Start Deployment

MinionX is built for production Paper-based servers with bounded-budget tick scheduling (`2.0ms` generational queue), non-ticking display entities, and deterministic offline catch-up simulation.

---

## 1. System Requirements

- **Server Software:** **Paper**, **Purpur**, or **Pufferfish (`1.20.4 – 1.21.x`)**. *(Spigot and CraftBukkit are unsupported due to modern Display entities and Paper API scheduling.)*
- **Java Version:** **Java 17 LTS+** (*Java 21 required for Minecraft `1.20.5+`*).
- **Network (Optional / Recommended):**
  - Asynchronous GitHub update checks and anonymous **bStats** metrics (Plugin ID `35617`).
  - Paper `plugin.yml` `libraries:` resolution on startup for `com.zaxxer:HikariCP:5.1.0` and `com.mysql:mysql-connector-j:8.4.0` (bundled keeps `MinionX-1.0.4.jar` lightweight at `~719 KB`; SQLite JDBC is included by Paper).

---

## 2. Step-by-Step Installation

{% stepper %}
{% step %}
### Download `MinionX-1.0.4.jar`
Obtain the latest verified `MinionX-1.0.4.jar` build for Paper, Purpur, or Pufferfish (`1.20.4 – 1.21+`).
{% endstep %}

{% step %}
### Place Into `plugins/`
Copy `MinionX-1.0.4.jar` into your server's `plugins/` folder.
{% endstep %}

{% step %}
### Boot Server for `libraries:` Resolution
Start or restart the server so Paper automatically resolves declared runtime `libraries:` (`HikariCP:5.1.0`, `mysql-connector-j:8.4.0`).
{% endstep %}

{% step %}
### Verify Generated Configs
Confirm `plugins/MinionX/` generates cleanly with `config.yml`, `minions.yml`, `tiers.yml`, `fuels.yml`, `upgrades.yml`, `skins.yml`, `storages.yml`, `prices.yml`, `recipes.yml`, and `messages.yml`.
{% endstep %}
{% endstepper %}

---

## 3. Quick Start Verification

Give yourself a high-tier minion to verify hologram displays, work-cycle scheduling, and storage persistence:

```bash
/minion give <player> diamond 11
```

Place the minion head on a flat `5×5` solid platform:
- The minion spawns with equipment, animation, and floating nametag display.
- Right-click to open the 54-slot interactive management GUI.
- Open `/minionx` (`minionx.admin`) to inspect the Operator Hub, catalogs, and all 6 Creator Studios.
