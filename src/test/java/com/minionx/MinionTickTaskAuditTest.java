package com.minionx;

import com.minionx.api.MinionRegistry;
import com.minionx.api.MinionType;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.core.MinionTickTask;
import com.minionx.quarantine.QuarantineManager;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.UUID;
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

    private static Location loadedLocation() {
        UUID worldId = UUID.randomUUID();
        World world = (World) Proxy.newProxyInstance(
                World.class.getClassLoader(),
                new Class<?>[] { World.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getUID" -> worldId;
                    case "getName" -> "audit_world";
                    case "isChunkLoaded" -> true;
                    case "equals" -> args != null && args.length == 1 && args[0] == proxy;
                    case "hashCode" -> worldId.hashCode();
                    default -> defaultValue(method.getReturnType());
                });
        return new Location(world, 0, 64, 0);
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
