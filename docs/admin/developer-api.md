---
description: "Maven 1.0.4 provided dependency, static MinionXAPI queries, cancellable Bukkit events, and example listener."
icon: code
layout:
  width: wide
---

# Developer API & Events Guide

MinionX exposes a static API and Bukkit event pipeline for custom integrations and add-on plugins.

---

## 1. Maven & `plugin.yml` Setup

Add `MinionX` (`1.0.4`) as a `provided` dependency:

```xml
<dependency>
    <groupId>com.minionx</groupId>
    <artifactId>MinionX</artifactId>
    <version>1.0.4</version>
    <scope>provided</scope>
</dependency>
```

Declare dependency in your `plugin.yml`:

```yaml
depend: [MinionX]
# or softdepend: [MinionX]
```

---

## 2. Static API (`com.minionx.api.MinionXAPI`)

```java
import com.minionx.api.MinionXAPI;
import com.minionx.core.Minion;

// Query a placed minion by world location
Minion minion = MinionXAPI.getMinionAt(location);

// Query all active minions owned by a player
List<Minion> playerMinions = MinionXAPI.getMinionsByOwner(player.getUniqueId());

// Query placed minion counts and limits
int placedCount = MinionXAPI.getPlacedCount(player.getUniqueId());
int limit = MinionXAPI.getEffectiveLimit(player);
int availableSlots = MinionXAPI.getAvailableSlots(player);

// Give a minion head item directly to a player
boolean success = MinionXAPI.giveMinion(player, "diamond", 11);

// Register custom definitions dynamically
MinionXAPI.registerCustomMinion(customMinionDef);
MinionXAPI.registerCustomFuel(customFuel);
MinionXAPI.registerCustomUpgrade(customUpgrade);
```

---

## 3. Bukkit Event Pipeline (`com.minionx.api.event`)

| Event | Cancellable | Description |
|---|---|---|
| `MinionPlaceEvent` | Yes | Fired when a player attempts to place a minion. |
| `MinionPickupEvent` | Yes | Fired when a player attempts to pick up a minion. |
| `MinionHarvestEvent` | Yes | Fired when a minion harvests a block, crop, or mob entity. |
| `MinionUpgradeEvent` | Yes | Fired when a minion upgrades to a higher tier. |
| `MinionStorageLinkEvent` | Yes | Fired when an external storage chest links to a minion. |
| `MinionCollectionEvent` | No | Fired when a player collects items from storage or linked chests. |
| `MinionFuelConsumeEvent` | No | Fired when temporary fuel burns or is consumed. |
| `MinionQuarantineEvent` | No | Fired when Emergency Quarantine Mode toggles on or off. |

### Example Event Listener

```java
import com.minionx.api.event.MinionPlaceEvent;
import com.minionx.api.event.MinionHarvestEvent;
import com.minionx.core.Minion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class CustomMinionListener implements Listener {

    @EventHandler
    public void onMinionPlace(MinionPlaceEvent event) {
        if (event.getLocation().getWorld().getName().equalsIgnoreCase("spawn")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("Minions cannot be placed in the spawn world!");
        }
    }

    @EventHandler
    public void onMinionHarvest(MinionHarvestEvent event) {
        Minion minion = event.getMinion();
        // Custom reward or audit hook
    }
}
```
