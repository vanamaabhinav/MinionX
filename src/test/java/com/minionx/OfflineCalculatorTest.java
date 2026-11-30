package com.minionx;

import com.minionx.api.*;
import com.minionx.core.Minion;
import com.minionx.core.OfflineCalculator;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class OfflineCalculatorTest {

    @Test
    @DisplayName("Should simulate correct offline production (1 drop per 2 action delays)")
    void testOfflineProduction() {
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 11, null);
        // Tier 11 base delay is 7.0 seconds. 2 actions = 14.0 seconds per drop.

        // Simulate being offline for 140 seconds (should produce exactly 140 / 14 = 10 items)
        minion.setLastActionTime(System.currentTimeMillis() - 140_000L);

        int produced = OfflineCalculator.processOfflineCatchup(minion);
        assertEquals(10, produced);
        assertEquals(10, minion.getTotalStoredCount());
        assertEquals(10, minion.getTotalHarvested());
    }

    @Test
    @DisplayName("Auto-Smelter upgrade should convert Cobblestone to Stone during offline simulation")
    void testAutoSmelterOffline() {
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 11, null);
        minion.setUpgrade1(MinionUpgradeType.AUTO_SMELTER);

        // Simulate 70 seconds offline (70 / 14 = 5 items)
        minion.setLastActionTime(System.currentTimeMillis() - 70_000L);

        int produced = OfflineCalculator.processOfflineCatchup(minion);
        assertEquals(5, produced);
        assertEquals(Material.STONE, minion.getInventory().get(0).getType());
    }

    @Test
    @DisplayName("Auto-Smelter upgrade should convert Oak Log to Charcoal during offline simulation")
    void testAutoSmelterOakToCharcoalOffline() {
        MinionRegistry.load();
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 11, null);
        minion.setCustomDefinitionId("oak");
        minion.setUpgrade1(MinionUpgradeType.AUTO_SMELTER);

        // Simulate 70 seconds offline
        minion.setLastActionTime(System.currentTimeMillis() - 70_000L);

        int produced = OfflineCalculator.processOfflineCatchup(minion);
        assertTrue(produced > 0);
        assertEquals(Material.CHARCOAL, minion.getInventory().get(0).getType());
    }

    @Test
    @DisplayName("Should cap offline duration to 168 hours by default when inactive duration exceeds 168 hours")
    void testOfflineCapping() {
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 11, null);
        long now = System.currentTimeMillis();
        long threeHundredHoursAgo = now - (300L * 3600L * 1000L);
        minion.setLastActionTime(threeHundredHoursAgo);

        OfflineCalculator.processOfflineCatchup(minion);

        assertTrue(minion.getLastActionTime() > threeHundredHoursAgo);
        assertEquals(MinionState.FULL, minion.getState());
        assertTrue(minion.getTotalStoredCount() > 0);
    }

    @Test
    @DisplayName("Nether Wart offline production averages 2.5 per harvest via fractional accumulator")
    void testNetherWartOfflineAverage() {
        MinionRegistry.load();
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 3, null);
        minion.setCustomDefinitionId("nether_wart");
        long harvestMillis = (long) (minion.getBaseActionDelay() * 2_000L);

        // 10 harvests -> 10 * 2.5 = 25 Nether Wart (exact 2, 3, 2, 3... sequence)
        minion.setLastActionTime(System.currentTimeMillis() - (10L * harvestMillis));
        int produced = OfflineCalculator.processOfflineCatchup(minion);
        assertEquals(25, produced);
        assertEquals(25, minion.getTotalStoredCount());

        // Single extra harvest produces 2; second extra produces 3 (cumulative +5)
        Minion singleMinion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 3, null);
        singleMinion.setCustomDefinitionId("nether_wart");
        singleMinion.setLastActionTime(System.currentTimeMillis() - harvestMillis);
        assertEquals(2, OfflineCalculator.processOfflineCatchup(singleMinion));
        singleMinion.setLastActionTime(System.currentTimeMillis() - harvestMillis);
        assertEquals(3, OfflineCalculator.processOfflineCatchup(singleMinion));
    }

    @Test
    @DisplayName("Foraging offline production yields flat 4 logs per chop (including Birch)")
    void testForagingOfflineFlatFourLogs() {
        MinionRegistry.load();
        Minion birch = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 3, null);
        birch.setCustomDefinitionId("birch");
        long harvestMillis = (long) (birch.getBaseActionDelay() * 2_000L);

        // 10 harvests -> 40 logs (Birch uses same flat 4/harvest offline as Oak/Dark Oak)
        birch.setLastActionTime(System.currentTimeMillis() - (10L * harvestMillis));
        int produced = OfflineCalculator.processOfflineCatchup(birch);
        assertEquals(40, produced);
        int birchLogs = birch.getInventory().stream()
                .filter(i -> i != null && i.getType() == Material.BIRCH_LOG)
                .mapToInt(org.bukkit.inventory.ItemStack::getAmount)
                .sum();
        assertEquals(40, birchLogs, "Birch offline should yield flat 4 logs/harvest (40 over 10 harvests)");
    }

    @Test
    @DisplayName("Unified Mushroom offline production splits 1x/harvest evenly 50/50 between Red and Brown")
    void testUnifiedMushroomOfflineAlternatingSplit() {
        MinionRegistry.load();
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 3, null);
        minion.setCustomDefinitionId("mushroom");
        long harvestMillis = (long) (minion.getBaseActionDelay() * 2_000L);

        // 10 harvests -> 10 total (5 Red, 5 Brown across separate slots)
        minion.setLastActionTime(System.currentTimeMillis() - (10L * harvestMillis));
        int produced = OfflineCalculator.processOfflineCatchup(minion);
        assertEquals(10, produced);
        int red = minion.getInventory().stream().filter(i -> i != null && i.getType() == Material.RED_MUSHROOM)
                .mapToInt(org.bukkit.inventory.ItemStack::getAmount).sum();
        int brown = minion.getInventory().stream().filter(i -> i != null && i.getType() == Material.BROWN_MUSHROOM)
                .mapToInt(org.bukkit.inventory.ItemStack::getAmount).sum();
        assertEquals(5, red);
        assertEquals(5, brown);
    }

    @Test
    @DisplayName("Cocoa Beans offline production yields 3x Cocoa Beans per harvest")
    void testCocoaBeansOfflineDrops() {
        MinionRegistry.load();
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 3, null);
        minion.setCustomDefinitionId("cocoa_beans");
        long harvestMillis = (long) (minion.getBaseActionDelay() * 2_000L);

        minion.setLastActionTime(System.currentTimeMillis() - (10L * harvestMillis));
        int produced = OfflineCalculator.processOfflineCatchup(minion);
        assertEquals(30, produced);
        assertEquals(30, minion.getTotalStoredCount());
    }
}
