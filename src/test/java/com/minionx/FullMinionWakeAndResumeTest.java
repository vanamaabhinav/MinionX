package com.minionx;

import com.minionx.api.CustomMinionStorage;
import com.minionx.api.CustomUpgrade;
import com.minionx.api.MinionState;
import com.minionx.api.MinionStorageRegistry;
import com.minionx.api.MinionType;
import com.minionx.api.UpgradeRegistry;
import com.minionx.core.CompressionManager;
import com.minionx.core.Minion;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests verifying FULL sleeping minions immediately wake, transition back to IDLE,
 * and compress/resume across chest links, upgrades (built-in and custom), shipping hoppers,
 * tier upgrades, and direct chest withdrawals.
 */
public class FullMinionWakeAndResumeTest {

    @AfterEach
    void resetRegistries() {
        UpgradeRegistry.load(null);
        MinionStorageRegistry.load(null);
        CompressionManager.loadRecipes(null);
    }

    private static Minion createFullSleepingCobbleMinion(int tier, int stacks) {
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, tier, null);
        for (int i = 0; i < stacks; i++) {
            minion.getInventory().add(new ItemStack(Material.COBBLESTONE, 64));
        }
        minion.setState(MinionState.FULL);
        minion.sleepFull();
        return minion;
    }

    @Test
    void linkingStorageChestWakesFullMinion() {
        Minion minion = createFullSleepingCobbleMinion(1, 1);
        long revBefore = minion.getStateRevision();
        long genBefore = minion.getSchedulingGeneration();

        minion.linkStorage(new Location(null, 10, 64, 10), "small_storage");

        assertFalse(minion.isFullSleeping());
        assertEquals(MinionState.IDLE, minion.getState());
        assertTrue(minion.getStateRevision() > revBefore);
        assertTrue(minion.getSchedulingGeneration() > genBefore);
    }

    @Test
    void equippingBuiltInOrCustomAutoSellerHopperWakesFullMinion() {
        Minion minion = createFullSleepingCobbleMinion(1, 1);
        minion.setShippingId("budget_hopper");
        assertFalse(minion.isFullSleeping());
        assertEquals(MinionState.IDLE, minion.getState());

        // Custom AUTO_SELLER hopper defined via YAML
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("upgrades.custom_diamond_hopper.display-name", "&bDiamond Hopper");
        cfg.set("upgrades.custom_diamond_hopper.material", "HOPPER");
        cfg.set("upgrades.custom_diamond_hopper.type", "AUTO_SELLER");
        cfg.set("upgrades.custom_diamond_hopper.sell-ratio", 0.75);
        UpgradeRegistry.load(cfg.getConfigurationSection("upgrades"));

        Minion minion2 = createFullSleepingCobbleMinion(1, 1);
        minion2.setShippingId("custom_diamond_hopper");
        assertFalse(minion2.isFullSleeping());
        assertEquals(MinionState.IDLE, minion2.getState());
    }

    @Test
    void equippingBuiltInOrCustomCompactorCompressesAndWakesFullMinion() {
        YamlConfiguration recCfg = new YamlConfiguration();
        recCfg.set("compression-recipes.cobblestone.input", "COBBLESTONE");
        recCfg.set("compression-recipes.cobblestone.input-amount", 160);
        recCfg.set("compression-recipes.cobblestone.output.material", "COBBLESTONE");
        recCfg.set("compression-recipes.cobblestone.output.display-name", "&aEnchanted Cobblestone");
        CompressionManager.loadRecipes(recCfg.getConfigurationSection("compression-recipes"));

        // Tier 4 has 6 slots; 6x64 = 384 cobble (> 160) -> Super Compactor compresses 320 -> 2 enchanted, freeing slots
        Minion minion = createFullSleepingCobbleMinion(4, 6);
        minion.setUpgrade1(UpgradeRegistry.get("super_compactor"));

        assertFalse(minion.isFullSleeping());
        assertEquals(MinionState.IDLE, minion.getState());
        assertTrue(minion.getInventory().size() < minion.getStorageSlots());

        // Custom multi-behavior upgrade with SUPER_COMPACTOR + SPEED_BUFF
        YamlConfiguration upCfg = new YamlConfiguration();
        upCfg.set("upgrades.molten_core.display-name", "&6Molten Core");
        upCfg.set("upgrades.molten_core.material", "NETHER_STAR");
        upCfg.set("upgrades.molten_core.behaviors", List.of("SUPER_COMPACTOR", "SPEED_BUFF"));
        upCfg.set("upgrades.molten_core.speed-buff", 0.15);
        UpgradeRegistry.load(upCfg.getConfigurationSection("upgrades"));

        CustomUpgrade custom = UpgradeRegistry.get("molten_core");
        assertNotNull(custom);
        Minion minion2 = createFullSleepingCobbleMinion(4, 6);
        minion2.setUpgrade2(custom);

        assertFalse(minion2.isFullSleeping());
        assertEquals(MinionState.IDLE, minion2.getState());
        assertTrue(minion2.getInventory().size() < minion2.getStorageSlots());
    }

    @Test
    void equippingSpeedOnlyUpgradeOnStillFullMinionStaysFull() {
        Minion minion = createFullSleepingCobbleMinion(1, 1);
        minion.setUpgrade1(UpgradeRegistry.get("flycatcher"));

        assertTrue(minion.isFullSleeping());
        assertEquals(MinionState.FULL, minion.getState());
    }

    @Test
    void upgradingTierWithNewStorageSlotsWakesFullMinion() {
        // Tier 1 has 1 slot -> Tier 2 unlocks 3 slots
        Minion minion = createFullSleepingCobbleMinion(1, 1);
        minion.setTier(2);

        assertFalse(minion.isFullSleeping());
        assertEquals(MinionState.IDLE, minion.getState());
    }

    @Test
    void withdrawingFromCustomLinkedStorageChestWakesFullMinion() {
        YamlConfiguration stCfg = new YamlConfiguration();
        stCfg.set("storages.void_vault.display-name", "&5Void Vault");
        stCfg.set("storages.void_vault.capacity", 5);
        stCfg.set("storages.void_vault.material", "ENDER_CHEST");
        MinionStorageRegistry.load(stCfg.getConfigurationSection("storages"));

        CustomMinionStorage customStorage = MinionStorageRegistry.get("void_vault");
        assertNotNull(customStorage);

        Minion minion = createFullSleepingCobbleMinion(1, 1);
        minion.getStorageContents().add(new ItemStack(Material.COBBLESTONE, 64));
        minion.getStorageContents().add(new ItemStack(Material.COBBLESTONE, 64));
        minion.getStorageContents().add(new ItemStack(Material.COBBLESTONE, 64));
        minion.getStorageContents().add(new ItemStack(Material.COBBLESTONE, 64));
        minion.getStorageContents().add(new ItemStack(Material.COBBLESTONE, 64));
        minion.linkStorage(new Location(null, 5, 64, 5), "void_vault");

        // Still full when chest has 5/5 stacks
        assertTrue(minion.isFullSleeping());
        assertEquals(MinionState.FULL, minion.getState());

        // Simulate player withdrawing 1 stack directly from chest and closing chest
        minion.getStorageContents().remove(0);
        boolean woke = minion.wakeIfCapacityRestored();

        assertTrue(woke);
        assertFalse(minion.isFullSleeping());
        assertEquals(MinionState.IDLE, minion.getState());
    }
}
