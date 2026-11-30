---
description: "Closed-source local JAR dependency setup (Maven/Gradle), verified MinionXAPI methods, offline-owner behavior, and accurate Bukkit event contracts."
icon: code
layout:
  width: wide
---

# Developer API & Events Guide

MinionX exposes a public static API (`com.minionx.api.MinionXAPI`) and Bukkit event pipeline (`com.minionx.api.event.*`) for custom SkyBlock cores, quest systems, custom minion/fuel/upgrade registries, and economy add-ons.

---

## 1. Local Plugin JAR & `plugin.yml` Setup

MinionX is distributed directly as `MinionX-1.0.4.jar` via [BuiltByBit](https://builtbybit.com/resources/minionx-a-minion-for-every-grind.133285/). Reference the downloaded plugin JAR locally inside your project build:

{% tabs %}
{% tab title="Maven (Local JAR)" %}
Install `MinionX-1.0.4.jar` once into your local `.m2` repository:

```bash
mvn install:install-file -Dfile=libs/MinionX-1.0.4.jar -DgroupId=com.minionx -DartifactId=MinionX -Dversion=1.0.4 -Dpackaging=jar
```

Then declare a `provided` dependency in `pom.xml`:

```xml
<dependency>
    <groupId>com.minionx</groupId>
    <artifactId>MinionX</artifactId>
    <version>1.0.4</version>
    <scope>provided</scope>
</dependency>
```

*(Alternatively, for quick self-contained builds without `.m2` install, use `<scope>system</scope>` and `<systemPath>${project.basedir}/libs/MinionX-1.0.4.jar</systemPath>`.)*
{% endtab %}

{% tab title="Gradle (Groovy DSL)" %}
Place `MinionX-1.0.4.jar` inside your project's `libs/` folder and add to `build.gradle`:

```groovy
dependencies {
    compileOnly files("libs/MinionX-1.0.4.jar")
}
```
{% endtab %}

{% tab title="Gradle (Kotlin DSL)" %}
Place `MinionX-1.0.4.jar` inside your project's `libs/` folder and add to `build.gradle.kts`:

```kotlin
dependencies {
    compileOnly(files("libs/MinionX-1.0.4.jar"))
}
```
{% endtab %}

{% tab title="plugin.yml Load Order" %}
Ensure MinionX enables before your plugin queries registries or attaches listeners:

```yaml
depend: [MinionX]
# Or, if integration is optional:
# softdepend: [MinionX]
```
{% endtab %}
{% endtabs %}

---

## 2. Static API (`com.minionx.api.MinionXAPI`)

```java
import com.minionx.api.MinionType;
import com.minionx.api.MinionXAPI;
import com.minionx.core.Minion;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

// 1. Query placed minions (loaded registry in memory)
Minion byId = MinionXAPI.getMinion(minionUuid);
Minion atBlock = MinionXAPI.getMinionAt(location);
List<Minion> playerMinions = MinionXAPI.getMinionsByOwner(ownerUuid);
Collection<Minion> allLoadedMinions = MinionXAPI.getAllMinions();

// 2. Query placement limits & quarantine state
int placedCount = MinionXAPI.getPlacedCount(ownerUuid);
int effectiveLimit = MinionXAPI.getEffectiveLimit(player);     // -1 = unlimited
int availableSlots = MinionXAPI.getAvailableSlots(player);     // -1 = unlimited
boolean quarantined = MinionXAPI.isQuarantined();

// 3. Create & inspect minion item stacks
boolean isMinion = MinionXAPI.isMinionItem(itemStack);
ItemStack customItem = MinionXAPI.createMinionItem("ruby_minion", 3);
ItemStack typedItem = MinionXAPI.createMinionItem(MinionType.DIAMOND, 11);
boolean gave = MinionXAPI.giveMinion(player, "diamond", 11);

// 4. Register dynamic content at runtime (onEnable after MinionX loads)
MinionXAPI.registerCustomMinion(customMinionDefinition);
MinionXAPI.registerCustomFuel(customFuel);
MinionXAPI.registerCustomUpgrade(customUpgrade);
MinionXAPI.registerCustomStorage(customStorage);
MinionXAPI.registerCustomSkin(customSkin);
```

### Key Runtime & Thread-Safety Contracts
- **Offline-Owner Query Behavior (`getMinionsByOwner(UUID)`):** Returns an unmodifiable list filtered from active minions loaded in `MinionManager` (`minionsById`), which is populated on plugin startup from `YAML`/`SQLite`/`MySQL` snapshots. It executes strictly in-memory without blocking database queries.
- **Registry Reload Behavior:** Dynamic registrations made via `registerCustomFuel`, `registerCustomUpgrade`, `registerCustomStorage`, and `registerCustomSkin` hold live definitions in memory until `/minion reload`; for persistence across reloads, save custom definitions cleanly or call `registerCustomMinion(...)` (which persists into `minions.yml`) / re-register inside a reload hook.
- **Bukkit Main-Thread Rule:** Read queries (`isQuarantined()`, `getPlacedCount(...)`) are lightweight, while all item creation (`createMinionItem` requires `Bukkit.getServer() != null`), inventory delivery (`giveMinion`), chunk/world inspection, and `Minion` mutations must run on **Bukkit's main server thread**.

---

## 3. Bukkit Event Pipeline (`com.minionx.api.event`)

Every MinionX event fires synchronously on the Bukkit main thread. **7 of 8 events implement `Cancellable`**, and two expose mutable payload setters:

| Event Class | Cancellable | Mutable Fields / Setters | When Fired |
|---|---|---|---|
| `MinionPlaceEvent` | **Yes** | `setCancelled(boolean)` | Player places a minion item in a world. |
| `MinionPickupEvent` | **Yes** | `setCancelled(boolean)` | Player picks up / dismantles a placed minion. |
| `MinionHarvestEvent` | **Yes** | `setDrops(List<ItemStack>)`, `setXpGained(int)`, `setCancelled(boolean)` | Minion completes harvesting a block, crop, tree, or mob. |
| `MinionUpgradeEvent` | **Yes** | `setCancelled(boolean)` | Minion upgrades cleanly to a higher tier. |
| `MinionStorageLinkEvent` | **Yes** | `setCancelled(boolean)` | External Minion Storage chest links adjacent to a minion. |
| `MinionCollectionEvent` | **Yes** | `setXpCollected(int)`, `setCancelled(boolean)` | Player collects resources via GUI/Collect All/chest withdrawal. |
| `MinionFuelConsumeEvent` | **Yes** | `setCancelled(boolean)` | Temporary fuel expires or is consumed. |
| `MinionQuarantineEvent` | **No** | Read-only (`getMinion()`, `isQuarantined()`, `getReason()`) | Quarantine state changes manually or via auto-recovery failsafe. |

### Example Event Listener

```java
import com.minionx.api.event.MinionCollectionEvent;
import com.minionx.api.event.MinionHarvestEvent;
import com.minionx.api.event.MinionPlaceEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class CustomMinionAddon implements Listener {

    @EventHandler
    public void onMinionPlace(MinionPlaceEvent event) {
        if ("spawn".equalsIgnoreCase(event.getLocation().getWorld().getName())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("Minions cannot be placed in the spawn world.");
        }
    }

    @EventHandler
    public void onMinionHarvest(MinionHarvestEvent event) {
        // Boost harvest XP or inspect/modify generated drops cleanly on main thread
        List<ItemStack> drops = event.getDrops();
        if (!drops.isEmpty()) {
            event.setXpGained(event.getXpGained() * 2);
        }
    }

    @EventHandler
    public void onMinionCollect(MinionCollectionEvent event) {
        // Cancel collection or double RPG XP collected by VIP players
        if (event.getPlayer().hasPermission("server.vip.doublexp")) {
            event.setXpCollected(event.getXpCollected() * 2);
        }
    }
}
```


---

## 4. Technical Server Engine & Database Specs

Low-level architectural specifications kept here for plugin developers and network systems engineers:

- **Scheduler Dispatch Budget:** Loaded minions run inside a bounded generational priority queue capped at **`2.0ms` (`2_000_000 ns`)** per server tick; any excess dispatches defer smoothly to the following tick.
- **Display Entity Optimization (`TARGETED` Mode):** Holograms set the Display entity view-range scalar to `0.1f`, relying on client distance clipping with zero server raycast overhead.
- **Runtime `libraries:` (`plugin.yml`):** Paper downloads `com.zaxxer:HikariCP:5.1.0` and `com.mysql:mysql-connector-j:8.4.0` at boot, keeping `MinionX-1.0.4.jar` shaded at `~720 KB` (`719.9 KiB`; `bStats` `3.2.1` relocated).
- **SQLite WAL Pragmas (`storage.type: SQLITE`):** Applies `PRAGMA journal_mode=WAL;`, `PRAGMA synchronous=NORMAL;`, and `PRAGMA busy_timeout=5000;` over a single pooled HikariCP connection; `/minion backup` executes online `VACUUM INTO`.
- **MySQL 8 / MariaDB JDBC Parameters (`storage.type: MYSQL`):** Builds `?useSSL=<storage.mysql.use-ssl>&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=utf8&serverTimezone=UTC` with prepared-statement caching (`cachePrepStmts=true`, `prepStmtCacheSize=250`, `prepStmtCacheSqlLimit=2048`). Dedicate one isolated schema per server instance.
- **Schema v4 Persistence (7 Tables):** `minions` (placed state, coordinates, loadout, coins, progress), `minion_items` (slot-indexed minion & chest items), `minion_pending_operations` (escrow & payout journal), `minion_tombstones` (removal resurrection fence), `minion_player_limits` (persistent bonus slots), `minion_pending_storage_purges` (queued unloaded chest cleanup), and `minion_schema_version` (migration tracker).
