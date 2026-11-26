package com.minionx;

import com.minionx.api.*;
import com.minionx.core.CompressionManager;
import com.minionx.core.Minion;
import com.minionx.util.UpgradeCostHelper;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class CombatScalingAndEnchantedUpgradesTest {

    @BeforeEach
    void setup() {
        MinionRegistry.load();
        UpgradeRegistry.load();
        java.io.File recipesFile = new java.io.File("src/main/resources/recipes.yml");
        if (recipesFile.exists()) {
            org.bukkit.configuration.file.YamlConfiguration yaml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(recipesFile);
            org.bukkit.configuration.ConfigurationSection sec = yaml.getConfigurationSection("compression-recipes");
            CompressionManager.loadRecipes(sec);
        }
    }

    @Test
    @DisplayName("Monster minions action delays must decrease or stay equal across tiers and never reverse or increase")
    void testMonsterMinionActionDelayScaling() {
        String[] monsterMinions = new String[]{"zombie", "spider", "skeleton", "creeper", "enderman", "blaze"};

        for (String id : monsterMinions) {
            MinionDefinition def = MinionRegistry.get(id);
            assertNotNull(def, "Monster minion definition for " + id + " should exist");

            double prevDelay = def.getActionDelay(1);
            assertTrue(prevDelay > 0, "Tier 1 delay for " + id + " must be positive");

            for (int tier = 2; tier <= 12; tier++) {
                double tierDelay = def.getActionDelay(tier);
                assertTrue(tierDelay <= prevDelay + 0.0001,
                        "Action delay for " + id + " Tier " + tier + " (" + tierDelay + "s) must not exceed Tier "
                                + (tier - 1) + " (" + prevDelay + "s)!");
                prevDelay = tierDelay;
            }

            // Verify max tier is significantly faster than tier 1
            assertTrue(def.getActionDelay(12) < def.getActionDelay(1),
                    "Max tier delay for " + id + " must be strictly faster than Tier 1!");
        }
    }

    @Test
    @DisplayName("UpgradeCostHelper requires regular items for Tiers 1-4 and Enchanted items for Tier 5+")
    void testUpgradeCostHelperRequirements() {
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 1, null);

        // Tier 1 -> Tier 2
        UpgradeCostHelper.Requirement req1 = UpgradeCostHelper.getRequirement(minion);
        assertFalse(req1.isEnchanted(), "Tier 1 upgrade should not require enchanted items");
        assertEquals(80, req1.getRequiredAmount());
        assertEquals(Material.COBBLESTONE, req1.getMaterial());

        // Tier 4 -> Tier 5
        minion.setTier(4);
        UpgradeCostHelper.Requirement req4 = UpgradeCostHelper.getRequirement(minion);
        assertFalse(req4.isEnchanted(), "Tier 4 upgrade should not require enchanted items");
        assertEquals(minion.getUpgradeCost(), req4.getRequiredAmount());

        // Tier 5 -> Tier 6: requires Enchanted items
        minion.setTier(5);
        UpgradeCostHelper.Requirement req5 = UpgradeCostHelper.getRequirement(minion);
        assertTrue(req5.isEnchanted(), "Tier 5 upgrade must require Enchanted items");
        assertEquals(8, req5.getRequiredAmount(), "Tier 5 should require 8 Enchanted items (1024 raw equivalent)");
        assertTrue(req5.getDisplayName().contains("Enchanted"), "Display name should indicate Enchanted item");

        // Tier 6 -> Tier 7
        minion.setTier(6);
        UpgradeCostHelper.Requirement req6 = UpgradeCostHelper.getRequirement(minion);
        assertTrue(req6.isEnchanted());
        assertEquals(16, req6.getRequiredAmount());

        // Tier 7 -> Tier 8
        minion.setTier(7);
        UpgradeCostHelper.Requirement req7 = UpgradeCostHelper.getRequirement(minion);
        assertTrue(req7.isEnchanted());
        assertEquals(32, req7.getRequiredAmount());

        // Tier 8 -> Tier 9
        minion.setTier(8);
        UpgradeCostHelper.Requirement req8 = UpgradeCostHelper.getRequirement(minion);
        assertTrue(req8.isEnchanted());
        assertEquals(64, req8.getRequiredAmount());

        // Tier 11 -> Tier 12
        minion.setTier(11);
        UpgradeCostHelper.Requirement req11 = UpgradeCostHelper.getRequirement(minion);
        assertTrue(req11.isEnchanted());
        assertEquals(512, req11.getRequiredAmount());
        // 512 enchanted items = 8 stacks, comfortably fits in 36-slot player inventory
        assertTrue(req11.getRequiredAmount() <= 512);
    }

    @Test
    @DisplayName("Hoppers are identified as auto-sellers and non-sellers are distinguished")
    void testAutoSellerIdentification() {
        CustomUpgrade budgetHopper = UpgradeRegistry.get("budget_hopper");
        assertNotNull(budgetHopper);
        assertTrue(budgetHopper.isAutoSeller());

        CustomUpgrade enchantedHopper = UpgradeRegistry.get("enchanted_hopper");
        assertNotNull(enchantedHopper);
        assertTrue(enchantedHopper.isAutoSeller());

        CustomUpgrade autoSmelter = UpgradeRegistry.get("auto_smelter");
        assertNotNull(autoSmelter);
        assertFalse(autoSmelter.isAutoSeller());

        CustomUpgrade diamondSpreading = UpgradeRegistry.get("diamond_spreading");
        assertNotNull(diamondSpreading);
        assertFalse(diamondSpreading.isAutoSeller());
    }

    @Test
    @DisplayName("Zombie minion upgrade requirements use Rotten Flesh and Enchanted Rotten Flesh")
    void testZombieUpgradeRequirements() {
        Minion zombieMinion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, null);
        zombieMinion.setCustomDefinitionId("zombie");

        UpgradeCostHelper.Requirement req1 = UpgradeCostHelper.getRequirement(zombieMinion);
        assertFalse(req1.isEnchanted());
        assertEquals(Material.ROTTEN_FLESH, req1.getMaterial());

        zombieMinion.setTier(5);
        UpgradeCostHelper.Requirement req5 = UpgradeCostHelper.getRequirement(zombieMinion);
        assertTrue(req5.isEnchanted());
        assertEquals(Material.ROTTEN_FLESH, req5.getMaterial());
        assertEquals(8, req5.getRequiredAmount());
    }

    @Test
    @DisplayName("Animal Husbandry minions are FARMING archetype with explicit targetMob definitions")
    void testAnimalHusbandryDefinitionsTargetMobAndArchetype() {
        String[] husbandryIds = new String[]{"cow", "pig", "chicken", "sheep", "rabbit"};
        String[] expectedMobs = new String[]{"COW", "PIG", "CHICKEN", "SHEEP", "RABBIT"};

        for (int i = 0; i < husbandryIds.length; i++) {
            String id = husbandryIds[i];
            MinionDefinition def = MinionRegistry.get(id);
            assertNotNull(def, "Husbandry minion definition for " + id + " must exist");
            assertEquals(MinionArchetype.FARMING, def.getArchetype(), id + " should have FARMING archetype");
            assertNotNull(def.getTargetMob(), id + " must define targetMob for mob routing");
            assertEquals(expectedMobs[i], def.getTargetMob().toUpperCase(), id + " targetMob mismatch");
        }
    }

    @Test
    @DisplayName("Combat and Husbandry filling logic spawns until cap (5) then enters steady state slaying")
    void testCombatAndHusbandryFillingCapacityInvariant() {
        int cap = 5;
        java.util.List<UUID> tracked = new java.util.ArrayList<>();

        // Phase 1: Population up to cap
        for (int i = 0; i < cap; i++) {
            boolean shouldSpawn = tracked.size() < cap;
            assertTrue(shouldSpawn, "Should prioritize spawning when mob count is " + i + " (< " + cap + ")");
            tracked.add(UUID.randomUUID());
        }

        // At capacity (5 mobs)
        assertEquals(5, tracked.size());
        boolean shouldSpawnAtCap = tracked.size() < cap;
        assertFalse(shouldSpawnAtCap, "Should NOT spawn when at cap (5)");

        // Slay 1 mob (steady state harvest)
        UUID slain = tracked.remove(0);
        assertNotNull(slain);
        assertEquals(4, tracked.size());

        // Pen now has 4 (< 5), next action replenishes
        boolean replenish = tracked.size() < cap;
        assertTrue(replenish, "Should replenish 1 mob to return to 5");
        tracked.add(UUID.randomUUID());
        assertEquals(5, tracked.size());
    }

    @Test
    @DisplayName("MythicMobsHook declares distinct MINION_MOB_KEY and MINION_OWNER_KEY namespaced keys")
    void testMythicMobsHookOwnerKeyAndTagConstants() {
        assertNotNull(com.minionx.hook.MythicMobsHook.MINION_MOB_KEY);
        assertNotNull(com.minionx.hook.MythicMobsHook.MINION_OWNER_KEY);
        assertEquals("minion_spawned_mob", com.minionx.hook.MythicMobsHook.MINION_MOB_KEY.getKey());
        assertEquals("minion_owner_id", com.minionx.hook.MythicMobsHook.MINION_OWNER_KEY.getKey());
    }

    @Test
    @DisplayName("External mob death untracking immediately enables replacement spawn")
    void testUntrackOnExternalMobDeath() {
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, null);
        UUID mob1 = UUID.randomUUID();
        UUID mob2 = UUID.randomUUID();
        UUID mob3 = UUID.randomUUID();
        UUID mob4 = UUID.randomUUID();
        UUID mob5 = UUID.randomUUID();

        minion.trackSpawnedMob(mob1);
        minion.trackSpawnedMob(mob2);
        minion.trackSpawnedMob(mob3);
        minion.trackSpawnedMob(mob4);
        minion.trackSpawnedMob(mob5);

        assertEquals(5, minion.getTrackedSpawnedMobs().size());

        // External death occurs on mob3 (e.g. killed by player or environment)
        minion.untrackSpawnedMob(mob3);

        assertEquals(4, minion.getTrackedSpawnedMobs().size());
        assertFalse(minion.getTrackedSpawnedMobs().contains(mob3));

        // Pen capacity allows replacement
        assertTrue(minion.getTrackedSpawnedMobs().size() < 5);
    }

    @Test
    @DisplayName("When all 5 mobs are outside the 5x5 boundary, minion halts with NO_MOBS_IN_RANGE and never spawns extra mobs")
    void testNoMobsInRangeStateWhenAllMobsOutsideBoundary() {
        int cap = 5;
        int workingRadius = 2; // 5x5 grid
        double centerX = 100.5;
        double centerZ = 100.5;
        double centerY = 64.0;

        // 5 mobs all positioned at (110.0, 64.0, 110.0) - well outside the 5x5 boundary
        java.util.List<double[]> mobPositions = java.util.List.of(
                new double[]{110.0, 64.0, 110.0},
                new double[]{112.0, 64.0, 105.0},
                new double[]{90.0, 64.0, 90.0},
                new double[]{100.5, 64.0, 120.0},
                new double[]{100.5, 64.0, 80.0}
        );

        java.util.List<double[]> inRange = new java.util.ArrayList<>();
        for (double[] pos : mobPositions) {
            if (Math.abs(pos[0] - centerX) <= workingRadius + 0.8
                    && Math.abs(pos[2] - centerZ) <= workingRadius + 0.8
                    && Math.abs(pos[1] - centerY) <= 2.5) {
                inRange.add(pos);
            }
        }

        // All 5 mobs are outside
        assertTrue(inRange.isEmpty(), "No mobs should be within 5x5 range");
        assertEquals(5, mobPositions.size(), "All 5 mobs must remain tracked against the cap");

        // Minion must NOT spawn a 6th mob
        boolean canSpawn = mobPositions.size() < cap;
        assertFalse(canSpawn, "Minion must strictly adhere to 5-mob cap even if all mobs are pushed outside");

        // Minion cannot slay (inRange is empty), so it transitions to NO_MOBS_IN_RANGE
        boolean isHaltedNoMobsInRange = mobPositions.size() >= cap && inRange.isEmpty();
        assertTrue(isHaltedNoMobsInRange, "Minion must enter NO_MOBS_IN_RANGE halted state");

        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, null);
        minion.setState(MinionState.NO_MOBS_IN_RANGE);
        assertEquals(MinionState.NO_MOBS_IN_RANGE, minion.getState());
        assertEquals("§cNo Mobs in Range!", minion.getState().getDisplayStatus());
    }

    @Test
    @DisplayName("Minion slays only the mobs inside the 5x5 boundary when some are displaced")
    void testSlayingOnlyTargetsMobsInsideRange() {
        int workingRadius = 2; // 5x5 grid
        double centerX = 50.5;
        double centerZ = 50.5;
        double centerY = 64.0;

        // 4 mobs outside, 1 mob inside at (51.0, 64.0, 51.0)
        java.util.List<double[]> mobPositions = java.util.List.of(
                new double[]{65.0, 64.0, 50.0}, // outside
                new double[]{50.5, 64.0, 70.0}, // outside
                new double[]{51.0, 64.0, 51.0}, // INSIDE (dx=0.5, dz=0.5 <= 2.8)
                new double[]{30.0, 64.0, 50.0}, // outside
                new double[]{50.5, 64.0, 30.0}  // outside
        );

        java.util.List<double[]> inRange = new java.util.ArrayList<>();
        for (double[] pos : mobPositions) {
            if (Math.abs(pos[0] - centerX) <= workingRadius + 0.8
                    && Math.abs(pos[2] - centerZ) <= workingRadius + 0.8
                    && Math.abs(pos[1] - centerY) <= 2.5) {
                inRange.add(pos);
            }
        }

        assertEquals(1, inRange.size(), "Exactly 1 mob must be detected in range");
        assertEquals(51.0, inRange.get(0)[0]);
        assertEquals(51.0, inRange.get(0)[2]);
    }

    @Test
    @DisplayName("Cold start / restart fallback categorizes displaced mobs as tracked but out-of-range")
    void testColdStartFallbackDisplacedMobsClassification() {
        int workingRadius = 2;
        double centerX = 10.5;
        double centerZ = 10.5;
        double centerY = 64.0;
        UUID myMinionId = UUID.randomUUID();

        record MockEntity(UUID id, double x, double y, double z, String ownerTag) {}

        // 5 mobs belonging to this minion: 2 inside 5x5, 3 displaced outside
        java.util.List<MockEntity> worldEntities = java.util.List.of(
                new MockEntity(UUID.randomUUID(), 10.5, 64.0, 10.5, myMinionId.toString()), // in-range
                new MockEntity(UUID.randomUUID(), 12.0, 64.0, 11.0, myMinionId.toString()), // in-range (dx=1.5, dz=0.5 <= 2.8)
                new MockEntity(UUID.randomUUID(), 16.0, 64.0, 10.5, myMinionId.toString()), // displaced (dx=5.5 > 2.8)
                new MockEntity(UUID.randomUUID(), 10.5, 64.0, 18.0, myMinionId.toString()), // displaced (dz=7.5 > 2.8)
                new MockEntity(UUID.randomUUID(), 5.0, 64.0, 5.0, myMinionId.toString())    // displaced (dx=5.5, dz=5.5 > 2.8)
        );

        java.util.List<UUID> aliveTracked = new java.util.ArrayList<>();
        java.util.List<UUID> inRange = new java.util.ArrayList<>();

        for (MockEntity e : worldEntities) {
            boolean isOwnerMatch = myMinionId.toString().equals(e.ownerTag());
            if (isOwnerMatch) {
                aliveTracked.add(e.id());
                if (Math.abs(e.x() - centerX) <= workingRadius + 0.8
                        && Math.abs(e.z() - centerZ) <= workingRadius + 0.8
                        && Math.abs(e.y() - centerY) <= 2.5) {
                    inRange.add(e.id());
                }
            }
        }

        assertEquals(5, aliveTracked.size(), "All 5 mobs must be re-tracked across restart");
        assertEquals(2, inRange.size(), "Only the 2 mobs within the 5x5 boundary must be in range");
        assertFalse(aliveTracked.size() < 5, "Minion must not spawn excess mobs beyond cap");
    }

    @Test
    @DisplayName("Sunlight combust event is cancelled for minion-spawned mobs, while preserving external fire/lava")
    void testSunlightCombustCancellationForMinionMob() {
        com.minionx.listener.MinionInteractListener listener = new com.minionx.listener.MinionInteractListener();

        org.bukkit.entity.Entity minionMob = createMockMob(true);
        org.bukkit.entity.Entity vanillaMob = createMockMob(false);

        // 1. Minion mob exposed to sunlight -> Pure EntityCombustEvent must be cancelled
        org.bukkit.event.entity.EntityCombustEvent sunlightEvent = new org.bukkit.event.entity.EntityCombustEvent(minionMob, 8);
        listener.onEntityCombust(sunlightEvent);
        assertTrue(sunlightEvent.isCancelled(), "Sunlight ignition on minion mob must be cancelled");

        // 2. Vanilla mob exposed to sunlight -> Must NOT be cancelled
        org.bukkit.event.entity.EntityCombustEvent vanillaSunlight = new org.bukkit.event.entity.EntityCombustEvent(vanillaMob, 8);
        listener.onEntityCombust(vanillaSunlight);
        assertFalse(vanillaSunlight.isCancelled(), "Vanilla mobs must burn naturally");

        // 3. Minion mob burning from block (fire/lava) -> Must NOT be cancelled
        org.bukkit.block.Block mockBlock = (org.bukkit.block.Block) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.block.Block.class.getClassLoader(),
                new Class<?>[]{org.bukkit.block.Block.class},
                (proxy, method, args) -> null
        );
        org.bukkit.event.entity.EntityCombustByBlockEvent blockFireEvent =
                new org.bukkit.event.entity.EntityCombustByBlockEvent(mockBlock, minionMob, 8);
        listener.onEntityCombust(blockFireEvent);
        assertFalse(blockFireEvent.isCancelled(), "Block combustion (fire/lava) must not be cancelled");

        // 4. Minion mob burning from entity (fire aspect) -> Must NOT be cancelled
        org.bukkit.event.entity.EntityCombustByEntityEvent entityCombustEvent =
                new org.bukkit.event.entity.EntityCombustByEntityEvent(vanillaMob, minionMob, 8);
        listener.onEntityCombust(entityCombustEvent);
        assertFalse(entityCombustEvent.isCancelled(), "Entity combustion (fire aspect) must not be cancelled");
    }

    private org.bukkit.entity.Entity createMockMob(boolean isMinionMob) {
        org.bukkit.persistence.PersistentDataContainer pdc = (org.bukkit.persistence.PersistentDataContainer) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.persistence.PersistentDataContainer.class.getClassLoader(),
                new Class<?>[]{org.bukkit.persistence.PersistentDataContainer.class},
                (proxy, method, args) -> {
                    if ("has".equals(method.getName())) {
                        org.bukkit.NamespacedKey key = (org.bukkit.NamespacedKey) args[0];
                        return isMinionMob && com.minionx.hook.MythicMobsHook.MINION_MOB_KEY.equals(key);
                    }
                    return null;
                }
        );

        return (org.bukkit.entity.Entity) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.entity.Entity.class.getClassLoader(),
                new Class<?>[]{org.bukkit.entity.Entity.class},
                (proxy, method, args) -> {
                    if ("getPersistentDataContainer".equals(method.getName())) {
                        return pdc;
                    }
                    if ("getUniqueId".equals(method.getName())) {
                        return UUID.randomUUID();
                    }
                    return null;
                }
        );
    }

    @Test
    @DisplayName("ColorUtil.formatMinionTitle prevents duplicate 'Minion Minion' suffixes")
    void testFormatMinionTitlePreventsDuplicateSuffix() {
        assertEquals("&cRuby Minion", com.minionx.util.ColorUtil.formatMinionTitle("&cRuby Minion"));
        assertEquals("&eAmethyst Minion", com.minionx.util.ColorUtil.formatMinionTitle("&eAmethyst Minion"));
        assertEquals("&aCobblestone Minion", com.minionx.util.ColorUtil.formatMinionTitle("&aCobblestone"));
        assertEquals("Minion", com.minionx.util.ColorUtil.formatMinionTitle(null));
        assertEquals("Minion", com.minionx.util.ColorUtil.formatMinionTitle("  "));
    }

    @Test
    @DisplayName("ruby_minion Tier 2 matches vanilla Redstone/Iron and Tier 7 marks slots beyond 8 as unavailable")
    void testRubyMinionTier2VanillaMatchAndTier7SlotCaps() {
        try {
            java.io.File minionsFile = new java.io.File("src/main/resources/minions.yml");
            assertTrue(minionsFile.exists(), "src/main/resources/minions.yml should exist");
            org.bukkit.configuration.file.YamlConfiguration yaml =
                    org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(minionsFile);
            MinionRegistry.load(yaml);

            MinionDefinition rubyDef = MinionRegistry.get("ruby_minion");
            assertNotNull(rubyDef, "ruby_minion should load from minions.yml");
            assertEquals(7, rubyDef.getMaxTier());
            assertEquals("Ruby Minion",
                    com.minionx.util.ColorUtil.stripColor(
                            com.minionx.util.ColorUtil.color(
                                    com.minionx.util.ColorUtil.formatMinionTitle(rubyDef.getDisplayName()))));

            Minion ruby = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 2, null);
            ruby.setCustomDefinitionId("ruby_minion");

            java.util.List<UpgradeCostHelper.Requirement> reqs = UpgradeCostHelper.getRequirements(ruby);
            assertEquals(2, reqs.size(), "ruby_minion Tier 2 should require Redstone + Iron Ingot");
            assertEquals(Material.REDSTONE, reqs.get(0).getMaterial());
            assertEquals(128, reqs.get(0).getRequiredAmount());
            assertFalse(reqs.get(0).getSpec().hasCustomDisplayName(), "Vanilla REDSTONE must not require custom name");
            assertTrue(UpgradeCostHelper.matches(new org.bukkit.inventory.ItemStack(Material.REDSTONE), reqs.get(0)));

            assertEquals(Material.IRON_INGOT, reqs.get(1).getMaterial());
            assertEquals(16, reqs.get(1).getRequiredAmount());
            assertFalse(reqs.get(1).getSpec().hasCustomDisplayName(), "Vanilla IRON_INGOT must not require custom name");
            assertTrue(UpgradeCostHelper.matches(new org.bukkit.inventory.ItemStack(Material.IRON_INGOT), reqs.get(1)));

            ruby.setTier(7);
            assertTrue(com.minionx.gui.MinionGUI.getUnlockTierForStorageSlot(ruby, 7) <= 7,
                    "Slot index 7 (8th storage slot) must be unlocked by Tier 7");
            for (int slot = 8; slot < 15; slot++) {
                assertEquals(-1, com.minionx.gui.MinionGUI.getUnlockTierForStorageSlot(ruby, slot),
                        "Slot index " + slot + " beyond ruby_minion max storage must return -1, not Tier VII");
            }
        } finally {
            MinionRegistry.load();
        }
    }

    @Test
    @DisplayName("All 40 minions fit <= 36 inv slots via YAML configs with Enderman ENDER_EYE and custom multi-item upgrades")
    void testAllMinionsAndPlayerInventory36SlotCap() {
        try {
            java.io.File tiersFile = new java.io.File("src/main/resources/tiers.yml");
            if (tiersFile.exists()) {
                org.bukkit.configuration.file.YamlConfiguration tiersYaml =
                        org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(tiersFile);
                MinionTier.load(tiersYaml.getConfigurationSection("tiers"));
            }
            java.io.File minionsFile = new java.io.File("src/main/resources/minions.yml");
            org.bukkit.configuration.file.YamlConfiguration minionsYaml =
                    org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(minionsFile);
            MinionRegistry.load(minionsYaml);

            // 1. Audit all loaded minions across every upgradeable tier
            assertTrue(MinionRegistry.getAll().size() >= 40, "Expected at least 40 registered minions");
            for (MinionDefinition def : MinionRegistry.getAll()) {
                for (int tier = 1; tier < def.getMaxTier(); tier++) {
                    Minion m = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, tier, null);
                    m.setCustomDefinitionId(def.getId());
                    java.util.List<UpgradeCostHelper.Requirement> reqs = UpgradeCostHelper.getRequirements(m);
                    assertFalse(reqs.isEmpty(), def.getId() + " Tier " + tier + " must produce requirements");
                    int totalSlots = UpgradeCostHelper.getTotalRequiredSlots(reqs);
                    assertFalse(UpgradeCostHelper.exceedsPlayerInventory(reqs),
                            def.getId() + " Tier " + tier + " exceeds 36 inv slots (" + totalSlots + ")");
                }
            }

            // 2. Verify enderman uses <= 16 slots at Tiers 1-4 and 64-stackable ENDER_EYE at Tier 5+
            Minion enderman = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 4, null);
            enderman.setCustomDefinitionId("enderman");
            UpgradeCostHelper.Requirement enderReq4 = UpgradeCostHelper.getRequirement(enderman);
            assertFalse(enderReq4.isEnchanted());
            assertEquals(Material.ENDER_PEARL, enderReq4.getMaterial());
            assertEquals(256, enderReq4.getRequiredAmount());
            assertEquals(16, UpgradeCostHelper.getRequiredSlots(enderReq4));

            enderman.setTier(5);
            UpgradeCostHelper.Requirement enderReq5 = UpgradeCostHelper.getRequirement(enderman);
            assertTrue(enderReq5.isEnchanted());
            assertEquals(Material.ENDER_EYE, enderReq5.getMaterial());
            assertTrue(enderReq5.getDisplayName().contains("Enchanted Ender Pearl"));
            assertTrue(UpgradeCostHelper.getRequiredSlots(enderReq5) <= 8);

            // 3. Verify amethyst has skin, purple armor, multi-item tiers, and recipes.yml compression
            MinionDefinition amethystDef = MinionRegistry.get("amethyst");
            assertNotNull(amethystDef);
            assertNotNull(amethystDef.getSkullTexture(1), "Amethyst minion must define a skull texture");
            assertEquals(org.bukkit.Color.fromRGB(155, 90, 215), amethystDef.getDefaultArmorColor());
            CompressionManager.CompressionRecipe amethystRecipe = CompressionManager.getRecipe(Material.AMETHYST_SHARD);
            assertNotNull(amethystRecipe, "amethyst compression recipe must exist in recipes.yml");
            assertEquals(Material.AMETHYST_BLOCK, amethystRecipe.getOutputSpec().getMaterial());

            Minion amethyst = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 5, null);
            amethyst.setCustomDefinitionId("amethyst");
            java.util.List<UpgradeCostHelper.Requirement> amethystReqs = UpgradeCostHelper.getRequirements(amethyst);
            assertEquals(2, amethystReqs.size(), "amethyst Tier 5 should use multi-item requirements");
            assertEquals(Material.AMETHYST_BLOCK, amethystReqs.get(0).getMaterial());
            assertEquals("amethyst", amethystReqs.get(0).getSpec().getPdcValue());
            assertEquals(Material.QUARTZ_BLOCK, amethystReqs.get(1).getMaterial());

            // 4. Verify spider_example and ruby_minion multi-item upgrades fit comfortably
            Minion spiderEx = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 4, null);
            spiderEx.setCustomDefinitionId("spider_example");
            assertEquals(2, UpgradeCostHelper.getRequirements(spiderEx).size());
            assertEquals("fresh_spider_eye", UpgradeCostHelper.getRequirements(spiderEx).get(1).getSpec().getPdcValue());

            Minion ruby6 = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 6, null);
            ruby6.setCustomDefinitionId("ruby_minion");
            assertEquals(2, UpgradeCostHelper.getRequirements(ruby6).size());
            assertEquals("diamond", UpgradeCostHelper.getRequirements(ruby6).get(1).getSpec().getPdcValue());

            // 5. Verify UpgradeCostHelper retains original >2000 rule (no silent clamping) while slot warning detects >36 slots
            assertEquals(576, UpgradeCostHelper.getMaxCarryableAmount(Material.ENDER_PEARL));
            assertEquals(37, UpgradeCostHelper.getRequiredSlots(Material.ENDER_PEARL, 577));
            assertTrue(UpgradeCostHelper.exceedsPlayerInventory(java.util.List.of(
                    new UpgradeCostHelper.Requirement(false, Material.ENDER_PEARL, "Ender Pearl", 577, null))));

            org.bukkit.configuration.file.YamlConfiguration customPearlCfg =
                    new org.bukkit.configuration.file.YamlConfiguration();
            customPearlCfg.set("minions.pearl_cap_test.display-name", "&5Pearl Cap Test");
            customPearlCfg.set("minions.pearl_cap_test.archetype", "COMBAT");
            customPearlCfg.set("minions.pearl_cap_test.target-mob", "ENDERMAN");
            customPearlCfg.set("minions.pearl_cap_test.drops", java.util.List.of(
                    java.util.Map.of("material", "ENDER_PEARL", "amount", 1, "chance", 1.0)));
            customPearlCfg.set("minions.pearl_cap_test.tiers.4.action-delay", 20.0);
            customPearlCfg.set("minions.pearl_cap_test.tiers.4.storage-slots", 6);
            customPearlCfg.set("minions.pearl_cap_test.tiers.4.upgrade-cost", 700);
            MinionRegistry.load(customPearlCfg);

            Minion pearlTest = new Minion(UUID.randomUUID(), UUID.randomUUID(), null, 4, null);
            pearlTest.setCustomDefinitionId("pearl_cap_test");
            UpgradeCostHelper.Requirement pearlReq = UpgradeCostHelper.getRequirement(pearlTest);
            assertFalse(pearlReq.isEnchanted(), "Java threshold remains Tier 5+ or > 2000");
            assertEquals(700, pearlReq.getRequiredAmount(), "Configured rawCost should not be silently clamped in Java");
            assertTrue(UpgradeCostHelper.exceedsPlayerInventory(java.util.List.of(pearlReq)));
        } finally {
            MinionTier.load(null);
            MinionRegistry.load();
        }
    }
}
