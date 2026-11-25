package com.minionx;

import com.minionx.api.BonusDropEntry;
import com.minionx.api.CustomUpgrade;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.gui.UpgradeCreatorSession;
import com.minionx.gui.UpgradePresetSelectorHolder;
import com.minionx.storage.MinionStorage;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class StudioUnificationAndPersistenceTest {

    @TempDir
    Path tempDir;

    private File dataFile;
    private MinionStorage storage;

    @BeforeEach
    void setUp() {
        dataFile = new File(tempDir.toFile(), "data/minions.yml");
        storage = new MinionStorage(null, tempDir.toFile());
    }

    @AfterEach
    void tearDown() {
        if (storage != null) {
            storage.close();
        }
    }

    @Test
    void testUpgradeCreatorSessionLoadFromExistingUpgrade() {
        BonusDropEntry drop = new BonusDropEntry(Material.DIAMOND, 2, 0.25);
        CustomUpgrade upgrade = new CustomUpgrade(
                "preset_test_diamond",
                "&bTest Diamond Spreader",
                Material.DIAMOND_BLOCK,
                Set.of(CustomUpgrade.UpgradeBehavior.ITEM_SPREADING, CustomUpgrade.UpgradeBehavior.SPEED_BUFF),
                0.15,
                0.25,
                0.0,
                0,
                List.of(drop),
                List.of("&7Spreads diamonds quickly."),
                true,
                105);

        UpgradeCreatorSession session = new UpgradeCreatorSession(upgrade);
        assertEquals("preset_test_diamond", session.getId());
        assertEquals("&bTest Diamond Spreader", session.getDisplayName());
        assertEquals(Material.DIAMOND_BLOCK, session.getMaterial());
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.ITEM_SPREADING));
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.SPEED_BUFF));
        assertEquals(0.15, session.getSpeedBuff(), 0.001);
        assertEquals(105, session.getCustomModelData());
        assertTrue(session.isGlowing());
        assertEquals(1, session.getSpreadingItems().size());
        assertEquals(Material.DIAMOND, session.getSpreadingItems().get(0).getMaterial());
        assertEquals(2, session.getSpreadingItems().get(0).getAmount());
    }

    @Test
    void testUpgradeCreatorSessionCustomModelDataTuning() {
        UpgradeCreatorSession session = new UpgradeCreatorSession("cmd_test");
        assertEquals(0, session.getCustomModelData());

        session.setCustomModelData(10);
        assertEquals(10, session.getCustomModelData());

        session.setCustomModelData(1005);
        assertEquals(1005, session.getCustomModelData());

        // Clamped >= 0
        session.setCustomModelData(-5);
        assertEquals(0, session.getCustomModelData());
    }

    @Test
    void testUpgradePresetSelectorHolder() {
        UpgradeCreatorSession session = new UpgradeCreatorSession("holder_test");
        UpgradePresetSelectorHolder holder = new UpgradePresetSelectorHolder(session);
        assertSame(session, holder.getSession());
        assertNull(holder.getInventory());
    }

    @Test
    void testPurgeAllMinionsRemovesEverythingFromStorage() {
        UUID minionId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        org.bukkit.Location loc = new org.bukkit.Location(null, 100, 64, 200);

        Minion minion = new Minion(minionId, ownerId, com.minionx.api.MinionType.COBBLESTONE, 1, loc);
        com.minionx.storage.DatabaseStorage.MinionSnapshot snap = com.minionx.storage.DatabaseStorage.MinionSnapshot
                .fromMinion(minion);
        storage.submitMutation(snap, 1L);
        storage.flushPendingMutationsSync();

        // Verify minion was written to dataFile
        org.bukkit.configuration.file.YamlConfiguration config = org.bukkit.configuration.file.YamlConfiguration
                .loadConfiguration(dataFile);
        assertTrue(config.contains("minions." + minionId));

        // Purge all minions
        boolean purged = storage.purgeAllMinions();
        assertTrue(purged);

        // Verify minion section is completely null / absent from disk
        org.bukkit.configuration.file.YamlConfiguration purgedConfig = org.bukkit.configuration.file.YamlConfiguration
                .loadConfiguration(dataFile);
        assertNull(purgedConfig.getConfigurationSection("minions"));
        assertFalse(purgedConfig.contains("minions." + minionId));
    }

    @Test
    void testKillAndPurgeAllWipesStorageCleanly() {
        MinionManager manager = new MinionManager();

        UUID minionId1 = UUID.randomUUID();
        UUID minionId2 = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        org.bukkit.Location loc = new org.bukkit.Location(null, 0, 64, 0);

        Minion m1 = new Minion(minionId1, ownerId, com.minionx.api.MinionType.IRON, 1, loc);
        Minion m2 = new Minion(minionId2, ownerId, com.minionx.api.MinionType.DIAMOND, 2, loc);

        manager.register(m1);
        manager.register(m2);
        assertEquals(2, manager.getAllMinions().size());

        // Write snapshot to disk
        storage.submitMutation(com.minionx.storage.DatabaseStorage.MinionSnapshot.fromMinion(m1), 1L);
        storage.submitMutation(com.minionx.storage.DatabaseStorage.MinionSnapshot.fromMinion(m2), 1L);
        storage.flushPendingMutationsSync();

        org.bukkit.configuration.file.YamlConfiguration confBefore = org.bukkit.configuration.file.YamlConfiguration
                .loadConfiguration(dataFile);
        assertTrue(confBefore.contains("minions." + minionId1));
        assertTrue(confBefore.contains("minions." + minionId2));

        // Execute purgeAllMinions directly through storage
        storage.purgeAllMinions();

        org.bukkit.configuration.file.YamlConfiguration confAfter = org.bukkit.configuration.file.YamlConfiguration
                .loadConfiguration(dataFile);
        assertNull(confAfter.getConfigurationSection("minions"));
    }

    @Test
    void testStorageCloseShutdownBarrier() {
        // Assert close() completes cleanly without hanging or interrupting
        assertDoesNotThrow(() -> storage.close());
    }
}
