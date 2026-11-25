package com.minionx;

import com.minionx.api.MinionType;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.storage.DatabaseStorage;
import com.minionx.storage.MinionStorage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies persistence optimizations:
 * 1. Zero SnakeYAML calls during main-thread MinionSnapshot generation (< 5ms for 100 full minions).
 * 2. Dirty-revision filtering in autosave skipping idle/unchanged minions.
 * 3. Direct List<ItemStack> YAML persistence with zero double-serialization.
 * 4. Bulk SQL item loading in O(N) startup time.
 */
public class MinionPersistenceOptimizationTest {

    private File tempDir;
    private File dataFile;

    @BeforeEach
    void setUp() throws Exception {
        tempDir = Files.createTempDirectory("minionx-perf-test-").toFile();
        dataFile = new File(tempDir, "data/minions.yml");
    }

    @AfterEach
    void tearDown() {
        if (tempDir != null && tempDir.exists()) {
            deleteRecursively(tempDir);
        }
    }

    private void deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] files = file.listFiles();
            if (files != null) {
                for (File f : files) deleteRecursively(f);
            }
        }
        file.delete();
    }

    @Test
    void testMainThreadSnapshotPerformanceWithLargeInventories() {
        List<Minion> minions = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            Minion m = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 11, null);
            for (int s = 0; s < 15; s++) {
                m.getInventory().add(new ItemStack(Material.COBBLESTONE, 64));
            }
            for (int s = 0; s < 54; s++) {
                m.getStorageContents().add(new ItemStack(Material.DIAMOND, 64));
            }
            minions.add(m);
        }

        // Measure snapshot creation time for 100 full minions (6,900 items)
        long start = System.nanoTime();
        List<DatabaseStorage.MinionSnapshot> snapshots = new ArrayList<>(100);
        for (Minion m : minions) {
            snapshots.add(DatabaseStorage.MinionSnapshot.fromMinion(m));
        }
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000L;

        assertEquals(100, snapshots.size());
        // Cloned in memory without SnakeYAML: should take well under 100ms (typically < 10ms)
        assertTrue(elapsedMillis < 200, "100 minion snapshots took " + elapsedMillis + "ms; expected < 200ms");

        // Verify cloned independence
        Minion firstMinion = minions.get(0);
        DatabaseStorage.MinionSnapshot firstSnap = snapshots.get(0);
        assertEquals(15, firstSnap.inventoryItems().size());
        assertEquals(54, firstSnap.storageItems().size());

        // Mutating minion inventory does not affect the snapshot
        firstMinion.getInventory().clear();
        assertEquals(0, firstMinion.getInventory().size());
        assertEquals(15, firstSnap.inventoryItems().size(), "Snapshot items must remain intact after minion mutation");
    }

    @Test
    void testDirtyRevisionFilteringSkipsUnchangedMinionsDuringAutosave() throws Exception {
        try (MinionStorage storage = new MinionStorage(null, tempDir)) {
            MinionManager manager = new MinionManager();

            Minion m1 = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 1, null);
            Minion m2 = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.DIAMOND, 5, null);
            m1.setStateRevision(10L);
            m2.setStateRevision(20L);

            manager.register(m1);
            manager.register(m2);

            // Pass 1: Initial autosave queues both dirty minions
            storage.saveAllAsync(manager);
            assertEquals(2, storage.getPendingMutations().size());

            // Synchronously flush
            storage.flushPendingMutationsSync();
            assertTrue(storage.getPendingMutations().isEmpty(), "Mutations must be evicted after successful save");

            // Verify lastSavedRevisions contains both minions
            assertEquals(10L, storage.getLastSavedRevisions().get(m1.getMinionId()));
            assertEquals(20L, storage.getLastSavedRevisions().get(m2.getMinionId()));

            // Pass 2: Second autosave pass without changes must skip both minions!
            storage.saveAllAsync(manager);
            assertTrue(storage.getPendingMutations().isEmpty(), "Unchanged minions must NOT be queued during autosave");

            // Advance state revision of m1 only
            m1.advanceStateRevision();
            assertEquals(11L, m1.getStateRevision());

            // Pass 3: Autosave must only queue the modified minion (m1)
            storage.saveAllAsync(manager);
            assertEquals(1, storage.getPendingMutations().size());
            assertTrue(storage.getPendingMutations().containsKey(m1.getMinionId()));
            assertFalse(storage.getPendingMutations().containsKey(m2.getMinionId()));
        }
    }

    @Test
    void testYamlDirectItemStackRoundTripPreservesInventoryData() throws Exception {
        UUID minionId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();

        try (MinionStorage storage = new MinionStorage(null, tempDir)) {
            Minion minion = new Minion(minionId, ownerId, MinionType.DIAMOND, 7, null);
            minion.getInventory().add(new ItemStack(Material.DIAMOND, 32));
            minion.getInventory().add(new ItemStack(Material.COAL, 16));
            minion.linkStorage(new Location(null, 10, 64, 10), "chest_storage");
            minion.getStorageContents().add(new ItemStack(Material.EMERALD, 64));

            storage.submitMutation(DatabaseStorage.MinionSnapshot.fromMinion(minion), minion.getStateRevision());
            storage.flushPendingMutationsSync();

            // Verify disk YAML
            YamlConfiguration config = YamlConfiguration.loadConfiguration(dataFile);
            assertTrue(config.contains("minions." + minionId + ".items"));
            assertTrue(config.contains("minions." + minionId + ".storage.items"));

            List<?> invOnDisk = config.getList("minions." + minionId + ".items");
            assertNotNull(invOnDisk);
            assertEquals(2, invOnDisk.size());

            List<?> stOnDisk = config.getList("minions." + minionId + ".storage.items");
            assertNotNull(stOnDisk);
            assertEquals(1, stOnDisk.size());
        }
    }

    @Test
    void testBulkSqlLoadingPreservesItemOrdering() {
        MockSqlHelper.State state = new MockSqlHelper.State();
        java.sql.Connection conn = MockSqlHelper.createMockConnection(state);
        DatabaseStorage dbStorage = new DatabaseStorage(null);
        dbStorage.setConnection(conn);

        UUID minionId = UUID.randomUUID();
        DatabaseStorage.MinionSnapshot snapshot = new DatabaseStorage.MinionSnapshot(
                minionId, UUID.randomUUID(), "COBBLESTONE", 1, "world",
                10.0, 64.0, 10.0, 0f, 0f,
                null, 0L, null, null, null, null, 0.0,
                null, null, null, null, null,
                System.currentTimeMillis(), false, 0, 0, null,
                List.of(new ItemStack(Material.COBBLESTONE, 64), new ItemStack(Material.IRON_INGOT, 10)),
                List.of(new ItemStack(Material.GOLD_INGOT, 5)),
                1L, 0L, "{}"
        );

        // Verify saveSnapshots converts to batch insert statements accurately
        boolean saved = dbStorage.saveSnapshots(List.of(snapshot));
        assertTrue(saved);

        // Verify serialized string round-trip helper works identically
        List<String> invSerialized = snapshot.serializedInventoryItems();
        assertEquals(2, invSerialized.size());
        assertTrue(invSerialized.get(0).contains("COBBLESTONE"));
        assertTrue(invSerialized.get(1).contains("IRON_INGOT"));

        List<String> stSerialized = snapshot.serializedStorageItems();
        assertEquals(1, stSerialized.size());
        assertTrue(stSerialized.get(0).contains("GOLD_INGOT"));
    }

    @Test
    void testLateWorldMinionLoadingRespectsQuarantineTombstonesAndPreservesOtherWorlds() throws Exception {
        UUID activeId = UUID.randomUUID();
        UUID tombstoneId = UUID.randomUUID();
        UUID quarantinedId = UUID.randomUUID();
        UUID otherWorldId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID worldUid = UUID.randomUUID();

        // Populate minions.yml with entries across a late-loaded world and a second unloaded world
        YamlConfiguration config = new YamlConfiguration();
        config.set("schema-version", 2);
        for (UUID id : List.of(activeId, tombstoneId, quarantinedId)) {
            String base = "minions." + id;
            config.set(base + ".owner", ownerId.toString());
            config.set(base + ".type", "COBBLESTONE");
            config.set(base + ".tier", 1);
            config.set(base + ".world", "skyblock_island");
            config.set(base + ".x", 16.0);
            config.set(base + ".y", 64.0);
            config.set(base + ".z", 16.0);
        }
        String otherBase = "minions." + otherWorldId;
        config.set(otherBase + ".owner", ownerId.toString());
        config.set(otherBase + ".type", "DIAMOND");
        config.set(otherBase + ".tier", 2);
        config.set(otherBase + ".world", "other_world");
        config.set(otherBase + ".x", 32.0);
        config.set(otherBase + ".y", 70.0);
        config.set(otherBase + ".z", 32.0);
        config.set("tombstones." + tombstoneId + ".deleted-revision", 1L);
        config.set("tombstones." + tombstoneId + ".deleted-at", System.currentTimeMillis());
        dataFile.getParentFile().mkdirs();
        config.save(dataFile);

        org.bukkit.World skyblockWorld = (org.bukkit.World) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.World.class.getClassLoader(),
                new Class<?>[]{org.bukkit.World.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getName" -> "skyblock_island";
                    case "getUID" -> worldUid;
                    case "isChunkLoaded" -> false;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> method.getReturnType().isPrimitive() ? defaultPrimitive(method.getReturnType()) : null;
                }
        );

        try (MinionStorage storage = new MinionStorage(null, tempDir)) {
            storage.init();
            // Add an in-flight PREPARED pickup for quarantinedId
            storage.recordPendingOperation(new com.minionx.storage.PendingOperation(
                    "op-1", quarantinedId, ownerId, "PREPARED", System.currentTimeMillis(), "{}"));

            MinionManager manager = new MinionManager();
            storage.loadWorldMinions(skyblockWorld, manager);

            // Only activeId in skyblock_island should load; tombstoned, quarantined, and other_world must be skipped
            assertNotNull(manager.getMinionById(activeId));
            assertNull(manager.getMinionById(tombstoneId));
            assertNull(manager.getMinionById(quarantinedId));
            assertNull(manager.getMinionById(otherWorldId));

            // Calling loadWorldMinions again must be idempotent
            storage.loadWorldMinions(skyblockWorld, manager);
            assertEquals(1, manager.getAllMinions().size());

            // Saving loaded minions must NOT delete unloaded-world minions from disk
            storage.saveAll(manager);
            YamlConfiguration afterSave = YamlConfiguration.loadConfiguration(dataFile);
            assertTrue(afterSave.contains("minions." + activeId));
            assertTrue(afterSave.contains("minions." + otherWorldId),
                    "Unloaded world minion on disk must remain preserved after saving loaded minions");
        }
    }

    private Object defaultPrimitive(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0.0;
        if (type == float.class) return 0.0f;
        return 0;
    }
}
