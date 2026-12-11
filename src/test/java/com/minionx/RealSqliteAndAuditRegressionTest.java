package com.minionx;

import com.minionx.api.FuelRegistry;
import com.minionx.listener.CustomItemProtectionListener;
import com.minionx.quarantine.QuarantineManager;
import com.minionx.storage.DatabaseStorage;
import com.minionx.storage.MinionStorage;
import com.minionx.storage.PendingOperation;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.*;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests using real embedded SQLite (org.xerial:sqlite-jdbc + HikariCP)
 * plus regression coverage for Phase 2-4 audit fixes.
 */
public class RealSqliteAndAuditRegressionTest {

    private File tempDir;

    @BeforeEach
    void setUp() throws Exception {
        tempDir = File.createTempFile("minionx_sqlite_it_", "");
        tempDir.delete();
        tempDir.mkdirs();
        QuarantineManager.setQuarantined(false);
        QuarantineManager.liftRuntimeQuarantine();
    }

    @AfterEach
    void tearDown() {
        QuarantineManager.setQuarantined(false);
        QuarantineManager.liftRuntimeQuarantine();
        deleteRecursive(tempDir);
    }

    private void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) deleteRecursive(c);
        }
        f.delete();
    }

    private YamlConfiguration createTestConfig(String storageType, String sqliteFile, boolean autoRecovery) {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("storage.type", storageType);
        cfg.set("storage.sqlite.file", sqliteFile);
        cfg.set("storage.sqlite.busy-timeout-ms", 5000);
        cfg.set("settings.quarantine-auto-recovery.enabled", autoRecovery);
        cfg.set("settings.quarantine-mode", false);
        return cfg;
    }

    @Test
    @DisplayName("Real SQLite: HikariCP initializes WAL mode, honors storage.sqlite.file, and creates Schema v4")
    void testRealSqliteHikariInitWalAndSchemaV4() throws Exception {
        YamlConfiguration cfg = createTestConfig("SQLITE", "custom_skyblock.db", false);
        DatabaseStorage db = new DatabaseStorage(cfg, tempDir, Logger.getLogger("MinionX-SQLite-IT"));

        try {
            assertTrue(db.init(), "Real SQLite HikariCP pool must initialize");
            assertTrue(db.isHealthy(), "Real SQLite DB health check must pass");

            File expectedDb = new File(tempDir, "data/custom_skyblock.db");
            assertTrue(expectedDb.exists(), "Configured storage.sqlite.file must be created under data/");

            try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + expectedDb.getAbsolutePath());
                 Statement s = c.createStatement()) {
                try (ResultSet rs = s.executeQuery("PRAGMA journal_mode;")) {
                    assertTrue(rs.next());
                    assertEquals("wal", rs.getString(1).toLowerCase(), "SQLite must enable WAL journal mode");
                }
                try (ResultSet rs = s.executeQuery("SELECT MAX(version) FROM minion_schema_version")) {
                    assertTrue(rs.next());
                    assertEquals(DatabaseStorage.CURRENT_SCHEMA_VERSION, rs.getInt(1));
                    assertEquals(4, rs.getInt(1));
                }
                for (String table : List.of("minions", "minion_items", "minion_tombstones",
                        "minion_pending_operations", "minion_player_limits", "minion_pending_storage_purges")) {
                    try (ResultSet rs = s.executeQuery(
                            "SELECT name FROM sqlite_master WHERE type='table' AND name='" + table + "'")) {
                        assertTrue(rs.next(), "Missing Schema v4 table: " + table);
                    }
                }
            }
        } finally {
            db.close();
        }
    }

    @Test
    @DisplayName("Real SQLite: Schema v1 -> v4 live upgrade preserves legacy minions and items")
    void testRealSqliteV1ToV4MigrationPreservesData() throws Exception {
        File dbFile = new File(tempDir, "data/legacy.db");
        dbFile.getParentFile().mkdirs();

        UUID id = UUID.randomUUID();
        UUID owner = UUID.randomUUID();

        // Seed genuine legacy v1 SQLite database before opening DatabaseStorage
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
             Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE minions (id VARCHAR(36) PRIMARY KEY, owner VARCHAR(36), type VARCHAR(32) NOT NULL, " +
                    "tier INT NOT NULL, world VARCHAR(64) NOT NULL, x DOUBLE NOT NULL, y DOUBLE NOT NULL, z DOUBLE NOT NULL, " +
                    "yaw FLOAT NOT NULL, pitch FLOAT NOT NULL, fuel VARCHAR(64), fuel_end BIGINT, upgrade1 VARCHAR(64), " +
                    "upgrade2 VARCHAR(64), last_action BIGINT, last_was_place INT, harvested INT, xp INT, custom_id VARCHAR(64))");
            s.executeUpdate("CREATE TABLE minion_items (minion_id VARCHAR(36) NOT NULL, slot_index INT NOT NULL, item_data TEXT NOT NULL, PRIMARY KEY (minion_id, slot_index))");
            s.executeUpdate("INSERT INTO minions VALUES ('" + id + "','" + owner + "','COBBLESTONE',3,'world',1.0,64.0,1.0,0,0,NULL,0,NULL,NULL,1000,0,42,5,NULL)");
            s.executeUpdate("INSERT INTO minion_items VALUES ('" + id + "', 0, 'legacy-item-payload')");
        }

        YamlConfiguration cfg = createTestConfig("SQLITE", "legacy.db", false);
        DatabaseStorage db = new DatabaseStorage(cfg, tempDir, Logger.getLogger("MinionX-SQLite-IT"));
        try {
            assertTrue(db.init(), "Legacy SQLite upgrade must succeed cleanly");
            try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
                 Statement s = c.createStatement()) {
                try (ResultSet rs = s.executeQuery("SELECT container_type, item_data FROM minion_items WHERE minion_id = '" + id + "'")) {
                    assertTrue(rs.next());
                    assertEquals("INVENTORY", rs.getString("container_type"));
                    assertEquals("legacy-item-payload", rs.getString("item_data"));
                }
                try (ResultSet rs = s.executeQuery("SELECT MAX(version) FROM minion_schema_version")) {
                    assertTrue(rs.next());
                    assertEquals(4, rs.getInt(1));
                }
            }
        } finally {
            db.close();
        }
    }

    @Test
    @DisplayName("Real SQLite: Snapshots, revision guard, tombstones, pickup removal, payout, parity & backup")
    void testRealSqliteEndToEndPersistenceAndBackup() {
        YamlConfiguration cfg = createTestConfig("SQLITE", "e2e.db", false);
        DatabaseStorage db = new DatabaseStorage(cfg, tempDir, Logger.getLogger("MinionX-SQLite-IT"));
        try {
            assertTrue(db.init());

            UUID minionId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            DatabaseStorage.MinionSnapshot rev2 = new DatabaseStorage.MinionSnapshot(
                    minionId, ownerId, "DIAMOND", 5, "world", 10.0, 64.0, 20.0, 90f, 0f,
                    "solar_panel", -1L, "auto_smelter", null, "spaceman", "budget_hopper", 125.5,
                    "small_storage", "world", 11, 64, 20,
                    1700000000000L, true, 999, 15, null,
                    Collections.emptyList(), Collections.emptyList(),
                    2L, 500_000L, "{\"DIAMOND\":250000}"
            );
            assertTrue(db.saveSnapshots(List.of(rev2)));

            // Stale revision 1 must NOT overwrite revision 2
            DatabaseStorage.MinionSnapshot staleRev1 = new DatabaseStorage.MinionSnapshot(
                    minionId, ownerId, "DIAMOND", 1, "world", 10.0, 64.0, 20.0, 0f, 0f,
                    null, 0L, null, null, null, null, 0.0,
                    null, null, null, null, null,
                    1700000000000L, false, 1, 0, null,
                    Collections.emptyList(), Collections.emptyList(),
                    1L, 0L, "{}"
            );
            assertTrue(db.saveSnapshots(List.of(staleRev1)));

            List<DatabaseStorage.MinionSnapshot> loaded = db.loadAllRawSnapshots();
            assertEquals(1, loaded.size());
            assertEquals(5, loaded.get(0).tier(), "Stale revision 1 must not overwrite tier 5");
            assertEquals(999, loaded.get(0).totalHarvested());
            assertEquals(2L, loaded.get(0).stateRevision());
            assertEquals(125.5, loaded.get(0).shippingCoins(), 0.0001);

            // Atomic Vault payout reservation & rollback against real SQLite
            String payoutOp1 = "payout-" + UUID.randomUUID();
            assertEquals(DatabaseStorage.PayoutReservationResult.RESERVED,
                    db.reservePayoutAtomic(payoutOp1, minionId, ownerId, 25.5, 2L));
            assertEquals(100.0, db.loadAllRawSnapshots().get(0).shippingCoins(), 0.0001);
            assertTrue(db.rollbackPayoutAtomic(payoutOp1, minionId, 25.5));
            assertEquals(125.5, db.loadAllRawSnapshots().get(0).shippingCoins(), 0.0001);

            // Reserved -> Confirmed payout (state revision is now 4)
            String payoutOp2 = "payout-" + UUID.randomUUID();
            assertEquals(DatabaseStorage.PayoutReservationResult.RESERVED,
                    db.reservePayoutAtomic(payoutOp2, minionId, ownerId, 25.5, 4L));
            assertTrue(db.confirmPayoutAtomic(payoutOp2, minionId));

            // Schema v4 Player Limits & Pending Storage Purges
            db.savePlayerLimit(ownerId, 4);
            assertEquals(4, db.loadPlayerLimits().get(ownerId));
            db.addPendingStoragePurge("world:11:64:20");
            assertEquals(List.of("world:11:64:20"), db.loadPendingStoragePurges());
            db.removePendingStoragePurges(List.of("world:11:64:20"));
            assertTrue(db.loadPendingStoragePurges().isEmpty());

            // Real online SQLite backup via VACUUM INTO
            File backupFile = new File(tempDir, "data/backups/test-backup.db");
            assertTrue(db.createBackup(backupFile), "SQLite online VACUUM INTO backup must succeed");
            assertTrue(backupFile.exists() && backupFile.length() > 0);

            // Atomic pickup removal (rev is now 5) -> tombstone blocks resurrection
            String pickupOp = "pickup-" + UUID.randomUUID();
            assertEquals(DatabaseStorage.PickupRemovalResult.COMMITTED_NOW,
                    db.executePickupRemoval(pickupOp, minionId, ownerId, 5L, "payload-data"));
            assertTrue(db.claimDeliveryAttempt(pickupOp));
            assertFalse(db.claimDeliveryAttempt(pickupOp), "Double delivery claim must fail");
            assertTrue(db.completeDelivery(pickupOp));
            assertTrue(db.finalizePickup(pickupOp, minionId));
            assertTrue(db.saveSnapshots(List.of(rev2)));
            assertTrue(db.loadAllRawSnapshots().isEmpty(), "Tombstone must permanently block resurrection");
        } finally {
            db.close();
        }
    }

    @Test
    @DisplayName("Migration: YAML <-> SQLite preserves minions, tombstones, pending ops, player limits, and queued purges")
    void testYamlToSqliteMigrationRoundTrip() throws Exception {
        YamlConfiguration yamlCfg = createTestConfig("YAML", "migrated.db", false);
        UUID mId = UUID.randomUUID();
        UUID tId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();

        try (MinionStorage yamlStorage = new MinionStorage(tempDir, yamlCfg)) {
            yamlStorage.init();
            DatabaseStorage.MinionSnapshot snap = new DatabaseStorage.MinionSnapshot(
                    mId, ownerId, "IRON", 4, "world", 5.0, 70.0, 5.0, 0f, 0f,
                    null, 0L, null, null, "bee_skin", null, 0.0,
                    null, null, null, null, null,
                    1700000000000L, false, 120, 8, null,
                    Collections.emptyList(), Collections.emptyList(),
                    1L, 0L, "{}"
            );
            yamlStorage.submitMutation(snap, 1L);
            yamlStorage.flushPendingMutationsSync();
            yamlStorage.recordTombstone(tId, 2L);
            yamlStorage.flushPendingMutationsSync();
            yamlStorage.recordPendingOperation(new PendingOperation("op-mig", mId, ownerId, "MINION_REMOVED", 1700000L, "p"));
            yamlStorage.addPendingStoragePurgeSync("world:50:64:50");

            MinionStorage.MigrationResult res = yamlStorage.migrateToBackend(
                    "SQLITE", Collections.emptyList(), Map.of(ownerId, 3), List.of("world:51:64:51"));
            assertTrue(res.success(), res.message());
            assertEquals(1, res.minions());
            assertEquals(1, res.tombstones());
            assertEquals(1, res.pendingOps());
            assertEquals(1, res.playerLimits());
            assertEquals(2, res.pendingPurges());
        }

        // Verify newly populated SQLite file directly
        DatabaseStorage verifyDb = new DatabaseStorage(yamlCfg, tempDir, Logger.getLogger("MinionX-SQLite-IT"));
        try {
            assertTrue(verifyDb.initForType("SQLITE", tempDir));
            assertEquals(1, verifyDb.loadAllRawSnapshots().size());
            assertEquals(mId, verifyDb.loadAllRawSnapshots().get(0).id());
            assertTrue(verifyDb.loadAllTombstones().contains(tId));
            assertEquals(1, verifyDb.getPendingOperations().size());
            assertEquals(3, verifyDb.loadPlayerLimits().get(ownerId));
            assertEquals(2, verifyDb.loadPendingStoragePurges().size());
        } finally {
            verifyDb.close();
        }
    }

    @Test
    @DisplayName("Phase 4 Regressions: Quarantine bypass alias, auto-quarantine threshold, and strict fuel matching")
    void testQuarantineBypassAutoEngageAndFuelProtectionPrecision() throws Exception {
        // 1. Both minionx.admin.bypass and minionx.quarantine.bypass must grant bypass
        Player quarantineBypassPlayer = (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (p, m, args) -> "hasPermission".equals(m.getName()) && args != null && "minionx.quarantine.bypass".equals(args[0])
        );
        assertTrue(QuarantineManager.canBypass(quarantineBypassPlayer));

        // 2. Runtime auto-quarantine engages after 3 consecutive storage failures without changing config flag
        YamlConfiguration cfg = createTestConfig("SQLITE", "fail.db", true);
        try (MinionStorage failingStorage = new MinionStorage(tempDir, cfg)) {
            DatabaseStorage brokenDb = new DatabaseStorage(null); // null config + null conn => saveSnapshots returns false
            failingStorage.setDatabaseStorage(brokenDb);

            UUID id = UUID.randomUUID();
            DatabaseStorage.MinionSnapshot snap = new DatabaseStorage.MinionSnapshot(
                    id, UUID.randomUUID(), "COBBLESTONE", 1, "world", 0, 64, 0, 0f, 0f,
                    null, 0L, null, null, null, null, 0.0,
                    null, null, null, null, null,
                    1000L, false, 0, 0, null, Collections.emptyList(), Collections.emptyList(),
                    1L, 0L, "{}"
            );

            failingStorage.submitMutation(snap, 1L);
            failingStorage.flushPendingMutationsSync();
            assertEquals(1, failingStorage.getConsecutiveStorageFailures());
            assertFalse(QuarantineManager.isQuarantined());

            failingStorage.flushPendingMutationsSync();
            assertEquals(2, failingStorage.getConsecutiveStorageFailures());
            assertFalse(QuarantineManager.isQuarantined());

            failingStorage.flushPendingMutationsSync();
            assertEquals(3, failingStorage.getConsecutiveStorageFailures());
            assertTrue(QuarantineManager.isQuarantined(), "3rd consecutive SQL failure must engage runtime quarantine");
            assertTrue(QuarantineManager.isRuntimeAutoQuarantined());
            assertFalse(QuarantineManager.isManualQuarantined(), "Config manual quarantine flag must remain false");
        }

        // 3. CustomItemProtectionListener must NOT block unrelated renamed Coal/Charcoal items
        FuelRegistry.load(null);
        ItemStack unrelatedCrateKey = new ItemStack(Material.COAL);
        ItemMeta meta = (ItemMeta) Proxy.newProxyInstance(
                ItemMeta.class.getClassLoader(),
                new Class<?>[]{ItemMeta.class},
                (p, m, args) -> switch (m.getName()) {
                    case "hasDisplayName" -> true;
                    case "getDisplayName" -> "§eCoal Crate Key";
                    case "getPersistentDataContainer" -> Proxy.newProxyInstance(
                            PersistentDataContainer.class.getClassLoader(),
                            new Class<?>[]{PersistentDataContainer.class},
                            (p2, m2, a2) -> "isEmpty".equals(m2.getName())
                    );
                    default -> false;
                }
        );
        ItemStack proxyCoalKey = new ItemStack(Material.COAL) {
            @Override public boolean hasItemMeta() { return true; }
            @Override public ItemMeta getItemMeta() { return meta; }
        };
        assertFalse(CustomItemProtectionListener.isCustomFuel(unrelatedCrateKey));
        assertFalse(CustomItemProtectionListener.isCustomFuel(proxyCoalKey),
                "Unrelated item named 'Coal Crate Key' must not be falsely flagged as MinionX fuel");

        // 4. CONFIRMED payouts remain in audit ledger but must NEVER quarantine healthy minions on load
        assertTrue(DatabaseStorage.isTerminalOperationState("CONFIRMED"));
        assertTrue(DatabaseStorage.isTerminalOperationState("COMPLETED"));
        assertFalse(DatabaseStorage.isTerminalOperationState("ATTEMPTED"));

        YamlConfiguration confirmedCfg = createTestConfig("SQLITE", "confirmed-payout.db", false);
        UUID healthyId = UUID.randomUUID();
        UUID ownerUuid = UUID.randomUUID();
        try (MinionStorage st = new MinionStorage(tempDir, confirmedCfg)) {
            st.init();
            DatabaseStorage.MinionSnapshot snap = new DatabaseStorage.MinionSnapshot(
                    healthyId, ownerUuid, "COBBLESTONE", 1, "world_ok", 0, 64, 0, 0f, 0f,
                    null, 0L, null, null, null, null, 0.0,
                    null, null, null, null, null,
                    1000L, false, 0, 0, null, Collections.emptyList(), Collections.emptyList(),
                    1L, 0L, "{}"
            );
            st.submitMutation(snap, 1L);
            st.flushPendingMutationsSync();
            st.recordPendingOperation(new PendingOperation("payout-confirmed-1", healthyId, ownerUuid, "CONFIRMED", 1000L, "50.0"));

            org.bukkit.World okWorld = (org.bukkit.World) Proxy.newProxyInstance(
                    org.bukkit.World.class.getClassLoader(),
                    new Class<?>[]{org.bukkit.World.class},
                    (p, m, a) -> switch (m.getName()) {
                        case "getName" -> "world_ok";
                        case "getUID" -> UUID.nameUUIDFromBytes("world_ok".getBytes());
                        case "isChunkLoaded" -> false;
                        case "equals" -> a != null && a.length == 1 && a[0] == p;
                        default -> m.getReturnType() == boolean.class ? false
                                : m.getReturnType() == int.class ? 0 : null;
                    });
            com.minionx.core.MinionManager mgr = new com.minionx.core.MinionManager();
            st.loadWorldMinions(okWorld, mgr);
            assertNotNull(mgr.getMinionById(healthyId),
                    "CONFIRMED payout ledger rows must NEVER quarantine minions on load");
        } finally {
            QuarantineManager.liftRuntimeQuarantine();
        }
    }
}
