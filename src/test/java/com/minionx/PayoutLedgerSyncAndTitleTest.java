package com.minionx;

import com.minionx.api.MinionType;
import com.minionx.core.Minion;
import com.minionx.storage.DatabaseStorage;
import com.minionx.storage.MinionStorage;
import com.minionx.util.ColorUtil;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies pre-payout state synchronization across YAML and SQLite backends
 * immediately after live addShippingCoins updates without waiting for auto-save,
 * plus ColorUtil.formatMinionTitle deduplication ("Ruby Minion Minion" guard).
 */
public class PayoutLedgerSyncAndTitleTest {

    @TempDir
    Path tempDir;

    @Test
    void testRubyMinionTitleNeverDuplicatesMinionSuffix() {
        assertEquals("&cRuby Minion", ColorUtil.formatMinionTitle("&cRuby Minion"));
        assertEquals("Ruby Minion", ColorUtil.formatMinionTitle("Ruby Minion"));
        assertEquals("Diamond Minion", ColorUtil.formatMinionTitle("Diamond"));
    }

    @Test
    void testYamlPrePayoutSyncAndRetryWithoutPriorAutoSave() {
        File folder = tempDir.resolve("yaml-test").toFile();
        MinionStorage storage = new MinionStorage(folder, new YamlConfiguration());
        assertTrue(storage.init());

        try {
            UUID minionId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Minion minion = new Minion(minionId, ownerId, MinionType.COBBLESTONE, 1,
                    new Location(null, 5, 64, 5));

            // Live shipping earnings advance shippingCoins + stateRevision without any saveAll() call
            minion.addShippingCoins(123.4567);
            long revBeforePayout = minion.getStateRevision();
            DatabaseStorage.MinionSnapshot preSnapshot = DatabaseStorage.MinionSnapshot.fromMinion(minion);

            assertTrue(storage.acquirePayoutLock(minionId));
            assertTrue(minion.reserveClaimableCoins(123.4567));

            String op1 = "payout-" + UUID.randomUUID();
            DatabaseStorage.PayoutReservationResult res = storage.syncPrePayoutAndReserveAtomic(
                    preSnapshot, op1, minionId, ownerId, 123.4567, revBeforePayout);
            assertEquals(DatabaseStorage.PayoutReservationResult.RESERVED, res,
                    "YAML payout must reserve cleanly even without prior periodic auto-save");

            // Simulate Vault definitive failure + rollback -> revision stays aligned for retry
            assertTrue(storage.rollbackPayoutAtomic(op1, minionId, 123.4567));
            minion.restoreReservedCoins();
            minion.ensureMinimumStateRevision(revBeforePayout + 2);
            storage.releasePayoutLock(minionId);

            assertEquals(123.4567, minion.getClaimableShippingCoins(), 0.0001);

            // Second attempt immediately after rollback must also succeed
            long retryRev = minion.getStateRevision();
            DatabaseStorage.MinionSnapshot retrySnap = DatabaseStorage.MinionSnapshot.fromMinion(minion);
            assertTrue(storage.acquirePayoutLock(minionId));
            assertTrue(minion.reserveClaimableCoins(123.4567));
            String op2 = "payout-" + UUID.randomUUID();
            DatabaseStorage.PayoutReservationResult res2 = storage.syncPrePayoutAndReserveAtomic(
                    retrySnap, op2, minionId, ownerId, 123.4567, retryRev);
            assertEquals(DatabaseStorage.PayoutReservationResult.RESERVED, res2);
            assertTrue(storage.confirmPayoutAtomic(op2, minionId));
            minion.commitReservedCoins();
            minion.ensureMinimumStateRevision(retryRev + 1);
            storage.releasePayoutLock(minionId);

            assertEquals(0.0, minion.getClaimableShippingCoins(), 0.0001);
            assertEquals(retryRev + 1, minion.getStateRevision());
        } finally {
            storage.close();
        }
    }

    @Test
    void testSqlitePrePayoutSyncAndIEEE754RoundingWithoutPriorAutoSave() {
        File folder = tempDir.resolve("sqlite-test").toFile();
        folder.mkdirs();
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("storage.type", "SQLITE");
        cfg.set("storage.sqlite.file", "payout-test.db");

        MinionStorage storage = new MinionStorage(folder, cfg);
        assertTrue(storage.init(), "Real SQLite database should initialize cleanly");

        try {
            UUID minionId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Minion minion = new Minion(minionId, ownerId, MinionType.DIAMOND, 3,
                    new Location(null, 12, 70, 12));

            // Fractional value known to exhibit binary double noise
            minion.addShippingCoins(19.9999);
            long revBeforePayout = minion.getStateRevision();
            DatabaseStorage.MinionSnapshot preSnapshot = DatabaseStorage.MinionSnapshot.fromMinion(minion);

            assertTrue(storage.acquirePayoutLock(minionId));
            assertTrue(minion.reserveClaimableCoins(19.9999));

            String opId = "payout-" + UUID.randomUUID();
            DatabaseStorage.PayoutReservationResult res = storage.syncPrePayoutAndReserveAtomic(
                    preSnapshot, opId, minionId, ownerId, 19.9999, revBeforePayout);
            assertEquals(DatabaseStorage.PayoutReservationResult.RESERVED, res,
                    "SQLite payout must sync un-saved snapshot and reserve cleanly");
            assertTrue(storage.confirmPayoutAtomic(opId, minionId));
            minion.commitReservedCoins();
            minion.ensureMinimumStateRevision(revBeforePayout + 1);
            storage.releasePayoutLock(minionId);

            assertEquals(0.0, minion.getClaimableShippingCoins(), 0.0001);
        } finally {
            storage.close();
        }
    }
}
