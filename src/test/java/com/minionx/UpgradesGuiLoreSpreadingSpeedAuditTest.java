package com.minionx;

import com.minionx.api.*;
import com.minionx.core.Minion;
import com.minionx.core.OfflineCalculator;
import com.minionx.gui.MinionGUI;
import com.minionx.gui.OperatorHolder;
import com.minionx.gui.UpgradeCreatorSession;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("deprecation")
public class UpgradesGuiLoreSpreadingSpeedAuditTest {

    @BeforeEach
    public void setup() {
        UpgradeRegistry.load();
    }

    @Test
    @DisplayName("Verify UpgradeCreatorSession starts with neutral defaults: NETHER_STAR, sellRatio 0, empty behaviors")
    public void testUpgradeCreatorSessionNeutralDefaults() {
        UpgradeCreatorSession session = new UpgradeCreatorSession("custom_item");

        assertEquals(Material.NETHER_STAR, session.getMaterial());
        assertEquals(0.0, session.getSellRatio(), 1e-6);
        assertEquals(0, session.getAreaExpansion());
        assertEquals(0.0, session.getSpeedBuff(), 1e-6);
        assertTrue(session.getBehaviors().isEmpty());
        assertTrue(session.getSpreadingItems().isEmpty());
        assertEquals(0, session.getSpreadingPage());
        assertEquals(1, session.getTotalSpreadingPages());
    }

    @Test
    @DisplayName("Verify strict mutual exclusivity: activating AUTO_SELLER removes utility behaviors")
    public void testMutualExclusivityAutoSellerWipesUtilities() {
        UpgradeCreatorSession session = new UpgradeCreatorSession("hybrid_test");

        // 1. Enable utility behaviors: Compactor, Speed Buff, Expander, Spreading
        session.cycleCompactorMode(); // COMPACTOR
        session.setSpeedBuff(0.20);
        session.setAreaExpansion(1);
        session.addSpreadingItem(new BonusDropEntry(Material.DIAMOND, 1, 0.10));

        assertEquals(1, session.getCompactorMode());
        assertEquals(0.20, session.getSpeedBuff(), 1e-6);
        assertEquals(1, session.getAreaExpansion());
        assertEquals(1, session.getSpreadingItems().size());
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.COMPACTOR));
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.SPEED_BUFF));
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.EXPANDER));
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.ITEM_SPREADING));
        assertFalse(session.hasBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SELLER));

        // 2. Now activate Auto-Seller
        session.setSellRatio(0.60);

        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SELLER));
        assertEquals(0.60, session.getSellRatio(), 1e-6);

        // All utility behaviors must be wiped clean
        assertEquals(0, session.getCompactorMode());
        assertEquals(0.0, session.getSpeedBuff(), 1e-6);
        assertEquals(0, session.getAreaExpansion());
        assertTrue(session.getSpreadingItems().isEmpty());
        assertFalse(session.hasBehavior(CustomUpgrade.UpgradeBehavior.COMPACTOR));
        assertFalse(session.hasBehavior(CustomUpgrade.UpgradeBehavior.SPEED_BUFF));
        assertFalse(session.hasBehavior(CustomUpgrade.UpgradeBehavior.EXPANDER));
        assertFalse(session.hasBehavior(CustomUpgrade.UpgradeBehavior.ITEM_SPREADING));

        // 3. Build upgrade must strictly be standalone AUTO_SELLER
        CustomUpgrade built = session.buildUpgrade();
        assertEquals(Set.of(CustomUpgrade.UpgradeBehavior.AUTO_SELLER), built.getBehaviors());
        assertEquals(0.60, built.getSellRatio(), 1e-6);
        assertEquals(0.0, built.getSpeedBuff(), 1e-6);
        assertEquals(0, built.getAreaExpansion());
        assertTrue(built.getSpreadingItems().isEmpty());
    }

    @Test
    @DisplayName("Verify strict mutual exclusivity: activating any utility behavior resets AUTO_SELLER to 0")
    public void testMutualExclusivityUtilityWipesAutoSeller() {
        UpgradeCreatorSession session = new UpgradeCreatorSession("seller_to_utility");

        // 1. Enable Auto-Seller
        session.setSellRatio(0.50);
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SELLER));
        assertEquals(0.50, session.getSellRatio(), 1e-6);

        // 2. Activating Compactor resets Auto-Seller
        session.cycleCompactorMode();
        assertEquals(0.0, session.getSellRatio(), 1e-6);
        assertFalse(session.hasBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SELLER));
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.COMPACTOR));

        // 3. Enable Auto-Seller again, then add Speed Buff
        session.setSellRatio(0.75);
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SELLER));
        session.setSpeedBuff(0.15);
        assertEquals(0.0, session.getSellRatio(), 1e-6);
        assertFalse(session.hasBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SELLER));
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.SPEED_BUFF));

        // 4. Enable Auto-Seller again, then add Spreading Item
        session.setSellRatio(0.90);
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SELLER));
        session.addSpreadingItem(new BonusDropEntry(Material.EMERALD, 1, 0.05));
        assertEquals(0.0, session.getSellRatio(), 1e-6);
        assertFalse(session.hasBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SELLER));
        assertTrue(session.hasBehavior(CustomUpgrade.UpgradeBehavior.ITEM_SPREADING));
    }

    @Test
    @DisplayName("Verify Spreading Shelf pagination and removal of 5-drop limit")
    public void testSpreadingPaginationAndNoLimit() {
        UpgradeCreatorSession session = new UpgradeCreatorSession("multi_spreading");

        // Add 12 spreading drops
        for (int i = 0; i < 12; i++) {
            session.addSpreadingItem(new BonusDropEntry(Material.DIAMOND, i + 1, 0.05 * (i + 1)));
        }

        assertEquals(12, session.getSpreadingItems().size());
        assertEquals(3, session.getTotalSpreadingPages()); // 5 + 5 + 2 = 3 pages

        // Page navigation
        session.setSpreadingPage(1);
        assertEquals(1, session.getSpreadingPage());

        session.setSpreadingPage(2);
        assertEquals(2, session.getSpreadingPage());

        // Clamping out-of-bounds page
        session.setSpreadingPage(10);
        assertEquals(2, session.getSpreadingPage());

        session.setSpreadingPage(-5);
        assertEquals(0, session.getSpreadingPage());

        // Remove an item and verify clamping
        session.setSpreadingPage(2);
        session.removeSpreadingItem(11);
        assertEquals(11, session.getSpreadingItems().size());
        assertEquals(3, session.getTotalSpreadingPages());
    }

    @Test
    @DisplayName("Verify Area Expansion is clamped to max 2 (+2 radius / 9x9 layout)")
    public void testAreaExpansionClamped() {
        UpgradeCreatorSession session = new UpgradeCreatorSession("expansion_test");

        session.setAreaExpansion(1);
        assertEquals(1, session.getAreaExpansion());

        session.setAreaExpansion(2);
        assertEquals(2, session.getAreaExpansion());

        // Exceeding max must clamp to 2
        session.setAreaExpansion(5);
        assertEquals(2, session.getAreaExpansion());

        session.setAreaExpansion(-1);
        assertEquals(0, session.getAreaExpansion());
    }

    @Test
    @DisplayName("Verify MinionGUI active shipping item preserves custom material, CMD, glow, and lore")
    public void testMinionGUIActiveShippingItem() {
        CustomUpgrade customHopper = new CustomUpgrade("iron_shipper", "&fIron Shipper", Material.HOPPER_MINECART,
                Set.of(CustomUpgrade.UpgradeBehavior.AUTO_SELLER), 0.0, 0.0, 0.65, 0,
                List.of(), List.of("&7Direct rail cargo transit", "&7High efficiency"), true, 777);
        UpgradeRegistry.register(customHopper);

        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.IRON, 5, null);
        minion.setShippingId(customHopper.getId());
        minion.setShippingCoins(1234.5);

        ItemStack activeItem = MinionGUI.createActiveShippingItem(minion);
        assertNotNull(activeItem);
        assertEquals(Material.HOPPER_MINECART, activeItem.getType());

        if (org.bukkit.Bukkit.getServer() != null && activeItem.hasItemMeta()) {
            ItemMeta meta = activeItem.getItemMeta();
            assertNotNull(meta);
            assertEquals("§fIron Shipper", meta.getDisplayName());
            assertEquals(777, meta.getCustomModelData());
            assertTrue(meta.hasEnchants());

            List<String> lore = meta.getLore();
            assertNotNull(lore);
            assertTrue(lore.contains("§7Direct rail cargo transit"));
            assertTrue(lore.contains("§7High efficiency"));
            // Configurable footer check
            assertTrue(lore.stream().anyMatch(l -> l.contains("65% of NPC sell price")));
            assertTrue(lore.stream().anyMatch(l -> l.contains("1,234.5 coins")));
        }
    }

    @Test
    @DisplayName("Verify MinionGUI upgrade slot item preserves custom material, CMD, glow, and original lore")
    public void testMinionGUIUpgradeSlotItem() {
        CustomUpgrade customUpgrade = new CustomUpgrade("hyper_catalyst", "&cHyper Catalyst", Material.NETHER_STAR,
                Set.of(CustomUpgrade.UpgradeBehavior.SPEED_BUFF), 0.35, 0.0, 0.0, 0,
                List.of(), List.of("&7Superheats minion core for 35% speed", "&cRequires cooling"), true, 888);

        ItemStack slotItem = MinionGUI.createUpgradeSlotItem(customUpgrade, 1);
        assertNotNull(slotItem);
        assertEquals(Material.NETHER_STAR, slotItem.getType());

        if (org.bukkit.Bukkit.getServer() != null && slotItem.hasItemMeta()) {
            ItemMeta meta = slotItem.getItemMeta();
            assertNotNull(meta);
            assertEquals("§cHyper Catalyst", meta.getDisplayName());
            assertEquals(888, meta.getCustomModelData());
            assertTrue(meta.hasEnchants());

            List<String> lore = meta.getLore();
            assertNotNull(lore);
            assertTrue(lore.contains("§7Superheats minion core for 35% speed"));
            assertTrue(lore.contains("§cRequires cooling"));
            assertTrue(lore.contains("§aCurrently Equipped"));
        }
    }

    @Test
    @DisplayName("Verify OfflineCalculator speed calculation parity: Delay / (1.0 + Buff) and 2 x Delay per cycle")
    public void testOfflineCalculatorSpeedParity() {
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 11, null);
        // Base delay for Cobblestone XI is 7.0 seconds.
        assertEquals(7.0, minion.getBaseActionDelay(), 1e-6);

        // Equip a +25% speed upgrade registered with unique test ID
        CustomUpgrade speedUpgrade = new CustomUpgrade("test_speed_upgrade", "&aSpeed Booster", Material.STICK,
                CustomUpgrade.UpgradeBehavior.SPEED_BUFF, 0.25, 0.0, List.of(), false, 0);
        UpgradeRegistry.register(speedUpgrade);
        minion.setUpgrade1(speedUpgrade);

        // Effective delay: 7.0 / (1.0 + 0.25) = 7.0 / 1.25 = 5.6s
        assertEquals(5.6, minion.getEffectiveActionDelay(), 1e-4);

        // Cycle time: 2 * 5.6s = 11.2s per harvest
        // Simulate 112 seconds offline -> exactly 112.0 / 11.2 = 10 harvests!
        minion.setLastActionTime(System.currentTimeMillis() - 112_000L);

        int produced = OfflineCalculator.processOfflineCatchup(minion);
        assertEquals(10, produced);
        assertEquals(10, minion.getTotalStoredCount());
    }

    @Test
    @DisplayName("Verify OperatorHolder.MinionsCatalogContext correctly stores category and page")
    public void testOperatorHolderMinionsCatalogContext() {
        OperatorHolder.MinionsCatalogContext ctx = new OperatorHolder.MinionsCatalogContext("MINER", 2);
        assertEquals("MINER", ctx.getFilter());
        assertEquals(2, ctx.getPage());

        OperatorHolder holder = new OperatorHolder(OperatorHolder.ViewType.MINIONS_CATALOG, ctx);
        assertEquals(OperatorHolder.ViewType.MINIONS_CATALOG, holder.getViewType());
        assertSame(ctx, holder.getContext());
    }

    @Test
    @DisplayName("Verify OfflineCalculator evaluates multi-drop definitions via def.getDrops()")
    public void testOfflineCalculatorMultiDropEvaluation() {
        List<MinionDefinition.DropEntry> drops = new java.util.ArrayList<>();
        drops.add(new MinionDefinition.DropEntry(new ItemStack(Material.WHEAT), 1, 1.0));
        drops.add(new MinionDefinition.DropEntry(new ItemStack(Material.WHEAT_SEEDS), 1, 1.0));
        drops.add(new MinionDefinition.DropEntry(new ItemStack(Material.HAY_BLOCK), 1, 0.50));

        MinionDefinition def = new MinionDefinition("multi_crop", "Multi Crop", MinionArchetype.FARMING,
                null, null, null, null, Material.WHEAT, null, drops, 1, 10.0, 15);
        MinionRegistry.register(def);

        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, null);
        minion.setCustomDefinitionId("multi_crop");

        // Base action delay is 10.0s. 1 harvest = 2 actions = 20.0s.
        // Simulate 200 seconds offline -> exactly 10 harvests!
        minion.setLastActionTime(System.currentTimeMillis() - 200_000L);

        int produced = OfflineCalculator.processOfflineCatchup(minion);
        assertEquals(10, produced);
        assertEquals(10, minion.getTotalHarvested());

        // Base drop (WHEAT) = 10 items
        // Drop 1 (WHEAT_SEEDS at 100%) = 10 items
        // Drop 2 (HAY_BLOCK at 50%) = 5 items (10 cycles * 0.50 = 5.0)
        // Total items stored = 10 + 10 + 5 = 25 items!
        assertEquals(25, minion.getTotalStoredCount());

        boolean hasWheat = minion.getInventory().stream().anyMatch(i -> i != null && i.getType() == Material.WHEAT && i.getAmount() == 10);
        boolean hasSeeds = minion.getInventory().stream().anyMatch(i -> i != null && i.getType() == Material.WHEAT_SEEDS && i.getAmount() == 10);
        boolean hasHay = minion.getInventory().stream().anyMatch(i -> i != null && i.getType() == Material.HAY_BLOCK && i.getAmount() == 5);

        assertTrue(hasWheat, "Inventory should contain 10 Wheat");
        assertTrue(hasSeeds, "Inventory should contain 10 Seeds");
        assertTrue(hasHay, "Inventory should contain 5 Hay Blocks from 50% remainder channel");
    }
}
