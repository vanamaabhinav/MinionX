package com.minionx;

import com.minionx.api.MinionRegistry;
import com.minionx.api.MinionType;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.core.MinionTickTask;
import com.minionx.quarantine.QuarantineManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

public class MinionTickTaskAuditTest {

    @BeforeAll
    public static void warmupRegistries() {
        MinionRegistry.load();
    }

    @AfterEach
    public void cleanupQuarantine() {
        QuarantineManager.setQuarantined(false);
    }

    @Test
    public void testB1TickMinionWithNullManagerAndUnloadedChunkDoesNotThrow() {
        MinionTickTask task = new MinionTickTask(null);
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 1, null);
        minion.setLastActionTime(0L);

        assertFalse(assertDoesNotThrow(() -> task.tickMinion(minion)),
                "Unloaded/null location with null manager must return false without NPE");
    }

    @Test
    public void testB2QuarantineFreezeUses1000msFallbackWhenNoExpiry() {
        AtomicLong now = new AtomicLong(1_000_000L);
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("settings.quarantine-freeze-ticks", true);

        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, () -> cfg, now::get, () -> 99);
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 1, loadedLocation());
        minion.setLastActionTime(0L);
        manager.register(minion);
        manager.markLoaded(minion);

        QuarantineManager.setQuarantined(true);
        task.scheduleMinion(minion);

        task.run();

        MinionTickTask.ScheduledMinion next = task.getActionQueue().peek();
        assertNotNull(next, "Frozen minion must remain scheduled with backoff");
        assertEquals(1_001_000L, next.dueTimeMillis(),
                "Indefinite quarantine freeze must back off 1000 ms instead of hot-spinning at <= now");
    }

    @Test
    public void testB2QuarantineFreezeSchedulesAtExpiryTimeWhenPresent() {
        AtomicLong now = new AtomicLong(1_000_000L);
        long expiry = 1_015_000L;
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("settings.quarantine-freeze-ticks", true);

        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, () -> cfg, now::get, () -> 99);
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 1, loadedLocation());
        minion.setLastActionTime(0L);
        manager.register(minion);
        manager.markLoaded(minion);

        QuarantineManager.setQuarantined(true, expiry);

        task.run();

        MinionTickTask.ScheduledMinion next = task.getActionQueue().peek();
        assertNotNull(next, "Timed quarantine freeze must schedule next check");
        assertEquals(expiry, next.dueTimeMillis(),
                "Timed quarantine freeze must schedule next check directly at quarantine expiry time");
    }

    @Test
    public void testB3FuelExpirationSucceedsWithoutBukkitServer() {
        AtomicLong now = new AtomicLong(1_000_000L);
        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, YamlConfiguration::new, now::get, () -> 99);
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 1, loadedLocation());
        minion.setFuel("coal", 1);
        minion.setFuelEndTime(1L);
        minion.setLastActionTime(0L);
        manager.register(minion);

        assertNull(org.bukkit.Bukkit.getServer());
        assertTrue(assertDoesNotThrow(() -> task.tickMinion(minion)),
                "Expired fuel cleanup must not throw when Bukkit.getServer() is null");
        assertNull(minion.getFuelId(), "Expired fuel should be cleared cleanly");
    }

    @Test
    public void testB3CombatMinionUsesInjectedConfigWithoutMinionXInstance() {
        AtomicLong now = new AtomicLong(1_000_000L);
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("settings.combat.max-mobs-per-minion", 2);
        cfg.set("settings.combat.disable-mob-wandering", false);

        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, () -> cfg, now::get, () -> 99);
        Minion zombie = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, loadedLocation());
        zombie.setCustomDefinitionId("zombie");
        zombie.trackSpawnedMob(UUID.randomUUID()); // Dead/missing UUID forces Bukkit.getEntity lookup path
        zombie.setLastActionTime(0L);
        manager.register(zombie);

        assertTrue(assertDoesNotThrow(() -> task.tickMinion(zombie)),
                "Combat tick must use injected config and guard Bukkit.getEntity without MinionX.getInstance()");
        assertEquals(1, zombie.getTotalHarvested(), "Headless fallback harvest should succeed cleanly");
    }

    @Test
    public void testB4SingleDialogueRollPerActionAcrossPlaceAndHarvest() {
        AtomicLong now = new AtomicLong(1_000_000L);
        AtomicInteger rngCalls = new AtomicInteger(0);
        Map<String, Material> grid = new HashMap<>();
        Location origin = gridOrigin(grid);

        MinionManager manager = new MinionManager();
        MinionTickTask task = new MinionTickTask(manager, YamlConfiguration::new, now::get, () -> {
            rngCalls.incrementAndGet();
            return 99;
        });

        Minion cobble = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 1, origin);
        cobble.setLastActionTime(0L);
        manager.register(cobble);

        // Pre-fill all working floor spots except (1, 63, 0) so tick 1 places and tick 2 harvests
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                grid.put(dx + ":63:" + dz, Material.COBBLESTONE);
            }
        }
        grid.put("1:63:0", Material.AIR);

        assertTrue(task.tickMinion(cobble));
        assertEquals(1, rngCalls.get(), "Place tick must roll dialogue RNG exactly once");

        now.addAndGet(30_000L);
        assertTrue(task.tickMinion(cobble));
        assertEquals(1, cobble.getTotalHarvested(), "Second tick must execute harvest");
        assertEquals(2, rngCalls.get(),
                "Harvest tick must roll dialogue RNG exactly once (no second roll in awardCustomDropList)");
    }

    private static Location gridOrigin(Map<String, Material> blocks) {
        UUID worldId = UUID.randomUUID();
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] { World.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUID" -> worldId;
                    case "getName" -> "audit_grid_world";
                    case "isChunkLoaded" -> true;
                    case "getBlockAt" -> {
                        if (args != null && args.length == 1 && args[0] instanceof Location l) {
                            yield gridBlockProxy(proxy, blocks, l.getBlockX(), l.getBlockY(), l.getBlockZ());
                        }
                        if (args != null && args.length == 3) {
                            yield gridBlockProxy(proxy, blocks, (int) args[0], (int) args[1], (int) args[2]);
                        }
                        yield gridBlockProxy(proxy, blocks, 0, 64, 0);
                    }
                    case "getNearbyEntities", "getPlayers" -> java.util.List.of();
                    case "equals" -> args != null && args.length == 1 && args[0] == proxy;
                    case "hashCode" -> worldId.hashCode();
                    default -> defaultValue(method.getReturnType());
                });
        return new Location(world, 0, 64, 0);
    }

    private static Block gridBlockProxy(Object world, Map<String, Material> blocks, int x, int y, int z) {
        String key = x + ":" + y + ":" + z;
        return (Block) Proxy.newProxyInstance(
                Block.class.getClassLoader(),
                new Class<?>[] { Block.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getX" -> x;
                    case "getY" -> y;
                    case "getZ" -> z;
                    case "getType" -> blocks.getOrDefault(key, Material.AIR);
                    case "setType" -> {
                        blocks.put(key, (Material) args[0]);
                        yield null;
                    }
                    case "isReplaceable" -> blocks.getOrDefault(key, Material.AIR).isAir()
                            || blocks.getOrDefault(key, Material.AIR) == Material.WATER
                            || blocks.getOrDefault(key, Material.AIR) == Material.LAVA
                            || blocks.getOrDefault(key, Material.AIR) == Material.SEAGRASS
                            || blocks.getOrDefault(key, Material.AIR) == Material.SNOW
                            || blocks.getOrDefault(key, Material.AIR) == Material.SHORT_GRASS;
                    case "getWorld" -> world;
                    case "getRelative" -> {
                        if (args != null && args.length == 1 && args[0] instanceof org.bukkit.block.BlockFace f) {
                            yield gridBlockProxy(world, blocks, x + f.getModX(), y + f.getModY(), z + f.getModZ());
                        }
                        if (args != null && args.length == 3) {
                            yield gridBlockProxy(world, blocks, x + (int) args[0], y + (int) args[1], z + (int) args[2]);
                        }
                        yield proxy;
                    }
                    case "getLocation" -> new Location((World) world, x, y, z);
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Location loadedLocation() {
        UUID worldId = UUID.randomUUID();
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] { World.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUID" -> worldId;
                    case "getName" -> "audit_world";
                    case "isChunkLoaded" -> true;
                    case "getBlockAt" -> {
                        if (args != null && args.length == 1 && args[0] instanceof Location l) {
                            yield airBlockProxy(proxy, l.getBlockX(), l.getBlockY(), l.getBlockZ());
                        }
                        if (args != null && args.length == 3) {
                            yield airBlockProxy(proxy, (int) args[0], (int) args[1], (int) args[2]);
                        }
                        yield airBlockProxy(proxy, 0, 64, 0);
                    }
                    case "getNearbyEntities", "getPlayers" -> java.util.List.of();
                    case "equals" -> args != null && args.length == 1 && args[0] == proxy;
                    case "hashCode" -> worldId.hashCode();
                    default -> defaultValue(method.getReturnType());
                });
        return new Location(world, 0, 64, 0);
    }

    private static Block airBlockProxy(Object world, int x, int y, int z) {
        return (Block) Proxy.newProxyInstance(
                Block.class.getClassLoader(),
                new Class<?>[] { Block.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getX" -> x;
                    case "getY" -> y;
                    case "getZ" -> z;
                    case "getType" -> Material.AIR;
                    case "getWorld" -> world;
                    case "getRelative" -> {
                        if (args != null && args.length == 1 && args[0] instanceof org.bukkit.block.BlockFace f) {
                            yield airBlockProxy(world, x + f.getModX(), y + f.getModY(), z + f.getModZ());
                        }
                        if (args != null && args.length == 3) {
                            yield airBlockProxy(world, x + (int) args[0], y + (int) args[1], z + (int) args[2]);
                        }
                        yield proxy;
                    }
                    case "getLocation" -> new Location((World) world, x, y, z);
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0d;
        if (type == float.class) return 0f;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == char.class) return '\0';
        return null;
    }
}
