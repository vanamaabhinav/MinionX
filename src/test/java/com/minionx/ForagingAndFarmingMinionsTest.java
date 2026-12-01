package com.minionx;

import com.minionx.api.*;
import com.minionx.gui.MinionCreatorSession;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.Material;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ForagingAndFarmingMinionsTest {

    @Test
    public void testForagingMinionDefinitions() {
        MinionDefinition oak = MinionRegistry.get("oak");
        assertNotNull(oak, "Oak minion must be registered");
        assertEquals(MinionArchetype.FORAGING, oak.getArchetype());
        assertEquals(Material.OAK_LOG, oak.getTargetBlock());
        assertEquals(Material.OAK_SAPLING, oak.getSaplingMaterial());
        assertEquals(Material.OAK_LEAVES, oak.getLeafMaterial());
        assertTrue(oak.hasSecondaryDrop());
        assertEquals(Material.APPLE, oak.getSecondaryDropItem().getType());
        assertEquals(0.05, oak.getSecondaryDropChance(), 0.001);

        MinionDefinition birch = MinionRegistry.get("birch");
        assertNotNull(birch, "Birch minion must be registered");
        assertEquals(MinionArchetype.FORAGING, birch.getArchetype());
        assertEquals(Material.BIRCH_LOG, birch.getTargetBlock());
        assertEquals(Material.BIRCH_SAPLING, birch.getSaplingMaterial());
        assertEquals(Material.BIRCH_LEAVES, birch.getLeafMaterial());

        MinionDefinition darkOak = MinionRegistry.get("dark_oak");
        assertNotNull(darkOak, "Dark oak minion must be registered");
        assertEquals(MinionArchetype.FORAGING, darkOak.getArchetype());
        assertEquals(Material.DARK_OAK_LOG, darkOak.getTargetBlock());
        assertEquals(Material.DARK_OAK_SAPLING, darkOak.getSaplingMaterial());
        assertEquals(Material.DARK_OAK_LEAVES, darkOak.getLeafMaterial());
    }

    @Test
    public void testFarmingSoilCropDefinitions() {
        MinionDefinition wheat = MinionRegistry.get("wheat");
        assertNotNull(wheat, "Wheat minion must be registered");
        assertEquals(MinionArchetype.FARMING, wheat.getArchetype());
        assertEquals(Material.WHEAT, wheat.getTargetBlock());
        assertTrue(wheat.hasSecondaryDrop());
        assertEquals(Material.WHEAT_SEEDS, wheat.getSecondaryDropItem().getType());
        assertEquals(1.0, wheat.getSecondaryDropChance(), 0.001);

        MinionDefinition carrot = MinionRegistry.get("carrot");
        assertNotNull(carrot, "Carrot minion must be registered");
        assertEquals(MinionArchetype.FARMING, carrot.getArchetype());
        assertEquals(Material.CARROTS, carrot.getTargetBlock());
        assertEquals(3, carrot.getExactDropItem().getAmount());

        MinionDefinition potato = MinionRegistry.get("potato");
        assertNotNull(potato, "Potato minion must be registered");
        assertEquals(MinionArchetype.FARMING, potato.getArchetype());
        assertEquals(Material.POTATOES, potato.getTargetBlock());
        assertEquals(3, potato.getExactDropItem().getAmount());
        assertTrue(potato.hasSecondaryDrop());
        assertEquals(Material.POISONOUS_POTATO, potato.getSecondaryDropItem().getType());
        assertEquals(0.02, potato.getSecondaryDropChance(), 0.001);

        MinionDefinition netherWart = MinionRegistry.get("nether_wart");
        assertNotNull(netherWart, "Nether wart minion must be registered");
        assertEquals(MinionArchetype.FARMING, netherWart.getArchetype());
        assertEquals(Material.NETHER_WART, netherWart.getTargetBlock());
        assertEquals(2, netherWart.getDrops().size());
        assertEquals(2, netherWart.getDrops().get(0).getAmount());
        assertEquals(1.0, netherWart.getDrops().get(0).getChance(), 0.001);
        assertEquals(1, netherWart.getDrops().get(1).getAmount());
        assertEquals(0.5, netherWart.getDrops().get(1).getChance(), 0.001);
    }

    @Test
    public void testFarmingStemAndColumnAndMushroomDefinitions() {
        MinionDefinition pumpkin = MinionRegistry.get("pumpkin");
        assertNotNull(pumpkin, "Pumpkin minion must be registered");
        assertEquals(MinionArchetype.FARMING, pumpkin.getArchetype());
        assertEquals(Material.PUMPKIN, pumpkin.getTargetBlock());
        assertEquals(1, pumpkin.getExactDropItem().getAmount());

        MinionDefinition melon = MinionRegistry.get("melon");
        assertNotNull(melon, "Melon minion must be registered");
        assertEquals(MinionArchetype.FARMING, melon.getArchetype());
        assertEquals(Material.MELON, melon.getTargetBlock());
        assertEquals(Material.MELON_SLICE, melon.getExactDropItem().getType());
        assertEquals(5, melon.getExactDropItem().getAmount());

        MinionDefinition sugarCane = MinionRegistry.get("sugar_cane");
        assertNotNull(sugarCane, "Sugar cane minion must be registered");
        assertEquals(MinionArchetype.FARMING, sugarCane.getArchetype());
        assertEquals(Material.SUGAR_CANE, sugarCane.getTargetBlock());
        assertEquals(3, sugarCane.getExactDropItem().getAmount());

        MinionDefinition cactus = MinionRegistry.get("cactus");
        assertNotNull(cactus, "Cactus minion must be registered");
        assertEquals(MinionArchetype.FARMING, cactus.getArchetype());
        assertEquals(Material.CACTUS, cactus.getTargetBlock());
        assertEquals(3, cactus.getExactDropItem().getAmount());

        MinionDefinition mushroom = MinionRegistry.get("mushroom");
        assertNotNull(mushroom, "Unified mushroom minion must be registered");
        assertEquals(MinionArchetype.FARMING, mushroom.getArchetype());
        assertEquals(Material.RED_MUSHROOM, mushroom.getTargetBlock());
        assertEquals(2, mushroom.getDrops().size());
        assertEquals(0.5, mushroom.getDrops().get(0).getChance(), 0.001);
        assertEquals(0.5, mushroom.getDrops().get(1).getChance(), 0.001);
        assertNull(MinionRegistry.get("red_mushroom"), "Legacy red_mushroom should be consolidated into mushroom");
        assertNull(MinionRegistry.get("brown_mushroom"), "Legacy brown_mushroom should be consolidated into mushroom");

        MinionDefinition cocoa = MinionRegistry.get("cocoa_beans");
        assertNotNull(cocoa, "Cocoa Beans minion must be registered");
        assertEquals(MinionArchetype.FARMING, cocoa.getArchetype());
        assertEquals(Material.COCOA, cocoa.getTargetBlock());
        assertEquals(Material.COCOA_BEANS, cocoa.getExactDropItem().getType());
        assertEquals(3, cocoa.getExactDropItem().getAmount());
    }

    @Test
    public void testHusbandryAnimalDefinitions() {
        MinionDefinition cow = MinionRegistry.get("cow");
        assertNotNull(cow, "Cow minion must be registered");
        assertEquals(MinionArchetype.FARMING, cow.getArchetype());
        assertEquals("COW", cow.getTargetMob());
        assertEquals(Material.BEEF, cow.getExactDropItem().getType());
        assertTrue(cow.hasSecondaryDrop());
        assertEquals(Material.LEATHER, cow.getSecondaryDropItem().getType());
        assertEquals(0.5, cow.getSecondaryDropChance(), 0.001);

        MinionDefinition pig = MinionRegistry.get("pig");
        assertNotNull(pig, "Pig minion must be registered");
        assertEquals(MinionArchetype.FARMING, pig.getArchetype());
        assertEquals("PIG", pig.getTargetMob());
        assertEquals(Material.PORKCHOP, pig.getExactDropItem().getType());

        MinionDefinition chicken = MinionRegistry.get("chicken");
        assertNotNull(chicken, "Chicken minion must be registered");
        assertEquals(MinionArchetype.FARMING, chicken.getArchetype());
        assertEquals("CHICKEN", chicken.getTargetMob());
        assertEquals(Material.CHICKEN, chicken.getExactDropItem().getType());
        assertTrue(chicken.hasSecondaryDrop());
        assertEquals(Material.FEATHER, chicken.getSecondaryDropItem().getType());

        MinionDefinition sheep = MinionRegistry.get("sheep");
        assertNotNull(sheep, "Sheep minion must be registered");
        assertEquals(MinionArchetype.FARMING, sheep.getArchetype());
        assertEquals("SHEEP", sheep.getTargetMob());
        assertEquals(Material.MUTTON, sheep.getExactDropItem().getType());
        assertTrue(sheep.hasSecondaryDrop());
        assertEquals(Material.WHITE_WOOL, sheep.getSecondaryDropItem().getType());

        MinionDefinition rabbit = MinionRegistry.get("rabbit");
        assertNotNull(rabbit, "Rabbit minion must be registered");
        assertEquals(MinionArchetype.FARMING, rabbit.getArchetype());
        assertEquals("RABBIT", rabbit.getTargetMob());
        assertEquals(Material.RABBIT, rabbit.getExactDropItem().getType());
        assertTrue(rabbit.hasSecondaryDrop());
        assertEquals(Material.RABBIT_HIDE, rabbit.getSecondaryDropItem().getType());
    }

    @Test
    public void testCreatorSessionSecondaryDrops() {
        MinionCreatorSession session = new MinionCreatorSession("cherry_blossom");
        session.setArchetype(MinionArchetype.FORAGING);
        session.setTargetBlock(Material.CHERRY_LOG);
        session.setExactDropItem(new ItemStack(Material.CHERRY_LOG));
        session.setSecondaryDropItem(new ItemStack(Material.CHERRY_SAPLING));
        session.setSecondaryDropChance(0.15);

        MinionDefinition def = session.buildDefinition();
        assertNotNull(def);
        assertEquals("cherry_blossom", def.getId());
        assertEquals(MinionArchetype.FORAGING, def.getArchetype());
        assertEquals(Material.CHERRY_LOG, def.getTargetBlock());
        assertTrue(def.hasSecondaryDrop());
        assertEquals(Material.CHERRY_SAPLING, def.getSecondaryDropItem().getType());
        assertEquals(0.15, def.getSecondaryDropChance(), 0.001);
    }

    @Test
    public void testMinionRegistryIsCustom() {
        assertFalse(MinionRegistry.isCustom("oak"));
        assertFalse(MinionRegistry.isCustom("wheat"));
        assertFalse(MinionRegistry.isCustom("cow"));
        assertFalse(MinionRegistry.isCustom("cobblestone"));
        assertTrue(MinionRegistry.isCustom("mystic_cherry_tree"));
    }

    @Test
    public void testCreatorSessionFromDefinition() {
        MinionDefinition def = MinionRegistry.get("oak");
        assertNotNull(def);
        com.minionx.gui.MinionCreatorSession session = com.minionx.gui.MinionCreatorSession.fromDefinition(def);
        assertEquals(def.getId(), session.getId());
        assertEquals(def.getDisplayName(), session.getDisplayName());
        assertEquals(def.getArchetype(), session.getArchetype());
        assertEquals(def.getTargetBlock(), session.getTargetBlock());
        assertEquals(def.getDefaultActionDelay(), session.getActionDelay(), 0.001);
        assertEquals(def.getDefaultStorageSlots(), session.getStorageSlots());
    }

    @Test
    public void testKillAndPurgeAllManager() {
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        Location loc = new Location(null, 10, 60, 20);
        com.minionx.core.Minion m1 = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(),
                com.minionx.api.MinionType.COBBLESTONE, 1, loc);
        manager.register(m1);
        assertEquals(1, manager.getAllMinions().size());

        int purged = manager.killAndPurgeAll();
        assertEquals(1, purged);
        assertEquals(0, manager.getAllMinions().size());
        assertNull(manager.getMinionAt(loc));
    }

    private Block createMockBlock(int x, int z) {
        return (Block) java.lang.reflect.Proxy.newProxyInstance(
                Block.class.getClassLoader(),
                new Class<?>[] { Block.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("getX"))
                        return x;
                    if (method.getName().equals("getZ"))
                        return z;
                    if (method.getName().equals("getWorld"))
                        return null;
                    return null;
                });
    }

    @Test
    public void testSaplingNonAdjacentSpacing() {
        Block center = createMockBlock(0, 0);
        Block adjacentOrthogonal = createMockBlock(0, 1);
        Block adjacentDiagonal = createMockBlock(1, 1);
        Block nonAdjacent = createMockBlock(0, 2);
        Block farDiagonal = createMockBlock(2, 2);

        assertTrue(com.minionx.core.MinionTickTask.isAdjacentToTreeOrSapling(center,
                java.util.List.of(adjacentOrthogonal), java.util.List.of()));
        assertTrue(com.minionx.core.MinionTickTask.isAdjacentToTreeOrSapling(center, java.util.List.of(),
                java.util.List.of(adjacentDiagonal)));
        assertFalse(com.minionx.core.MinionTickTask.isAdjacentToTreeOrSapling(center, java.util.List.of(nonAdjacent),
                java.util.List.of()));
        assertFalse(com.minionx.core.MinionTickTask.isAdjacentToTreeOrSapling(center, java.util.List.of(),
                java.util.List.of(farDiagonal)));
        assertFalse(com.minionx.core.MinionTickTask.isAdjacentToTreeOrSapling(center, java.util.List.of(),
                java.util.List.of()));
    }

    @Test
    public void testNetherWartOnlineRollDropsAverage() {
        MinionRegistry.load();
        MinionDefinition netherWart = MinionRegistry.get("nether_wart");
        assertNotNull(netherWart);

        int trials = 2_000;
        long total = 0;
        for (int i = 0; i < trials; i++) {
            java.util.List<ItemStack> drops = netherWart.rollDrops(1);
            int harvestSum = 0;
            for (ItemStack stack : drops) {
                assertEquals(Material.NETHER_WART, stack.getType());
                harvestSum += stack.getAmount();
            }
            assertTrue(harvestSum == 2 || harvestSum == 3, "Nether wart harvest must roll 2 or 3, got " + harvestSum);
            total += harvestSum;
        }
        double mean = (double) total / trials;
        assertTrue(mean >= 2.35 && mean <= 2.65, "Nether wart online average expected ~2.5, got " + mean);
    }

    @Test
    public void testTrackedDarkOakChopExceedsSixteenLogsAndClearsIndex() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();
        grid.generateTreeResult = false;

        Location minionLoc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion minion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                minionLoc);
        minion.setCustomDefinitionId("dark_oak");
        manager.register(minion);

        // Simulate a Dark Oak tree with 20 logs (> 16 BFS cap) + 30 leaves = 50 tracked
        // blocks
        java.util.List<Location> treeBlocks = new java.util.ArrayList<>();
        for (int dy = 0; dy < 10; dy++) {
            for (int dx = 0; dx <= 1; dx++) {
                Location logLoc = new Location(grid.world, 2 + dx, 64 + dy, 2);
                grid.setBlock(logLoc.getBlockX(), logLoc.getBlockY(), logLoc.getBlockZ(), Material.DARK_OAK_LOG);
                treeBlocks.add(logLoc);
            }
        }
        for (int dy = 7; dy <= 9; dy++) {
            for (int ox = -1; ox <= 2; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    if (dy < 10 && (ox == 0 || ox == 1) && oz == 0)
                        continue;
                    Location leafLoc = new Location(grid.world, 2 + ox, 64 + dy, 2 + oz);
                    grid.setBlock(leafLoc.getBlockX(), leafLoc.getBlockY(), leafLoc.getBlockZ(),
                            Material.DARK_OAK_LEAVES);
                    treeBlocks.add(leafLoc);
                    if (treeBlocks.size() >= 50)
                        break;
                }
                if (treeBlocks.size() >= 50)
                    break;
            }
            if (treeBlocks.size() >= 50)
                break;
        }
        assertTrue(treeBlocks.size() > 30);

        Location baseLoc = new Location(grid.world, 2, 64, 2);
        minion.recordTrackedTree(baseLoc, treeBlocks);
        manager.registerTrackedTreeBlocks(minion.getMinionId(), treeBlocks);

        Location sampleLeaf = treeBlocks.get(treeBlocks.size() - 1);
        assertTrue(manager.isTrackedTreeBlock(sampleLeaf),
                "O(1) spatial index must track generated tree leaves before chop");

        MinionDefinition darkOakDef = MinionRegistry.get("dark_oak");
        tickTask.executeChop(minion, grid.world.getBlockAt(baseLoc), darkOakDef, Material.DARK_OAK_LOG,
                Material.DARK_OAK_LEAVES);

        for (Location loc : treeBlocks) {
            assertEquals(Material.AIR, grid.getBlock(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()),
                    "All 20+ Dark Oak logs and leaves must be cleared during tracked chop");
            assertFalse(manager.isTrackedTreeBlock(loc), "Spatial index must unregister all chopped tree blocks");
        }
        assertEquals(4, minion.getTotalStoredCount(), "Chopping Dark Oak must yield flat 4 logs");
    }

    @Test
    public void testMushroomAirLightCheck() {
        FakeWorldGrid grid = new FakeWorldGrid();
        grid.setLight(0, 64, 0, (byte) 5);
        grid.setLight(1, 64, 0, (byte) 6);
        grid.setLight(2, 64, 0, (byte) 15);

        assertTrue(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(0, 64, 0),
                        Material.DIRT),
                "Dirt at air light <= 5 should be valid for mushrooms");
        assertFalse(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(1, 64, 0),
                        Material.DIRT),
                "Dirt at air light > 5 must be rejected");
        assertFalse(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(1, 64, 0),
                        Material.GRASS_BLOCK),
                "Grass at air light > 5 must be rejected");
        assertTrue(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(2, 64, 0),
                        Material.PODZOL),
                "Podzol ignores light level");
        assertTrue(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(2, 64, 0),
                        Material.MYCELIUM),
                "Mycelium ignores light level");
    }

    @Test
    public void testDarkOakFallbackYieldsOnlyDarkOak() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();
        grid.generateTreeResult = false; // Force vanilla generateTree failure -> fallback

        Location minionLoc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion minion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                minionLoc);
        minion.setCustomDefinitionId("dark_oak");
        manager.register(minion);

        Location baseLoc = new Location(grid.world, 2, 64, 2);
        grid.setBlock(2, 63, 2, Material.DIRT);
        grid.setBlock(2, 64, 2, Material.DARK_OAK_SAPLING);

        boolean grown = tickTask.growTree(minion, grid.world.getBlockAt(baseLoc), Material.DARK_OAK_LOG,
                Material.DARK_OAK_LEAVES);
        assertTrue(grown, "Dark Oak fallback should succeed without substituting Oak");

        for (java.util.Map.Entry<String, Material> e : grid.blocks.entrySet()) {
            assertNotEquals(Material.OAK_LOG, e.getValue(), "Dark Oak fallback must NEVER place OAK_LOG");
            assertNotEquals(Material.OAK_LEAVES, e.getValue(), "Dark Oak fallback must NEVER place OAK_LEAVES");
        }
        assertEquals(Material.DARK_OAK_LOG, grid.getBlock(2, 64, 2));
        assertEquals(Material.DARK_OAK_LOG, grid.getBlock(2, 65, 2));
    }

    @Test
    public void testAttachedStemClassificationAndPhysicsFruitBreak() {
        MinionRegistry.load();
        org.bukkit.block.data.Directional attachedData = (org.bukkit.block.data.Directional) java.lang.reflect.Proxy
                .newProxyInstance(
                        org.bukkit.block.data.Directional.class.getClassLoader(),
                        new Class<?>[] { org.bukkit.block.data.Directional.class },
                        (proxy, method, args) -> method.getName().equals("getFacing") ? org.bukkit.block.BlockFace.NORTH
                                : defaultValue(method.getReturnType()));

        assertTrue(com.minionx.core.MinionTickTask.isMatureOrAttachedStem(
                Material.ATTACHED_PUMPKIN_STEM, attachedData, Material.PUMPKIN_STEM, Material.ATTACHED_PUMPKIN_STEM),
                "ATTACHED_PUMPKIN_STEM must be classified as mature without Ageable cast");
        assertTrue(com.minionx.core.MinionTickTask.isMatureOrAttachedStem(
                Material.ATTACHED_MELON_STEM, attachedData, Material.MELON_STEM, Material.ATTACHED_MELON_STEM),
                "ATTACHED_MELON_STEM must be classified as mature without Ageable cast");

        // Full stem tick with attached stem + ripe fruit next to it -> fruit
        // setType(AIR, true)
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();
        Location minionLoc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion minion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                minionLoc);
        minion.setCustomDefinitionId("pumpkin");
        manager.register(minion);

        // Fill all 5x5 ground with farmland and pre-place maxStems (6) attached stems + 1 fruit
        // so setup is complete and only steady-state fruit harvest can fire
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                grid.setBlock(dx, 63, dz, Material.FARMLAND);
            }
        }
        grid.setBlock(1, 64, 1, Material.ATTACHED_PUMPKIN_STEM, attachedData);
        grid.setBlock(-1, 64, -1, Material.ATTACHED_PUMPKIN_STEM, attachedData);
        grid.setBlock(-2, 64, -1, Material.ATTACHED_PUMPKIN_STEM, attachedData);
        grid.setBlock(-1, 64, 1, Material.ATTACHED_PUMPKIN_STEM, attachedData);
        grid.setBlock(-2, 64, 2, Material.ATTACHED_PUMPKIN_STEM, attachedData);
        grid.setBlock(1, 64, -2, Material.ATTACHED_PUMPKIN_STEM, attachedData);
        grid.setBlock(2, 64, 1, Material.PUMPKIN);
        minion.setTotalHarvested(1);
        minion.setLastActionWasPlace(true);

        tickTask.tickStemCropMinion(minion, MinionRegistry.get("pumpkin"), Material.PUMPKIN);

        assertEquals(Material.AIR, grid.getBlock(2, 64, 1), "Ripe fruit should be broken");
        assertTrue(grid.physicsResetKeys.contains("2:64:1"),
                "Fruit break must call setType(AIR, true) with physics so attached stems revert");
    }

    @Test
    public void testGenerateTreeFailureCooldownDoesNotStall() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();

        Location minionLoc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion minion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                minionLoc);
        minion.setCustomDefinitionId("oak");
        manager.register(minion);

        grid.setBlock(-2, 63, -2, Material.DIRT);
        grid.setBlock(2, 63, 2, Material.DIRT);
        Location blockedSpot = new Location(grid.world, -2, 64, -2);
        Location openSpot = new Location(grid.world, 2, 64, 2);
        grid.setBlock(-2, 64, -2, Material.OAK_SAPLING);
        grid.setBlock(-2, 65, -2, Material.STONE); // Solid roof block stops both vanilla generateTree and compact
                                                   // fallback
        grid.setBlock(2, 64, 2, Material.OAK_SAPLING);

        // Spot 1 fails both generateTree and compact fallback -> enters cooldown &
        // keeps sapling intact
        grid.generateTreeResult = false;
        assertFalse(
                tickTask.growTree(minion, grid.world.getBlockAt(blockedSpot), Material.OAK_LOG, Material.OAK_LEAVES));
        assertEquals(Material.OAK_SAPLING, grid.getBlock(-2, 64, -2),
                "Failed growTree must restore sapling block after cooldown failure");
        assertTrue(minion.isTreeSpotOnCooldown(blockedSpot, System.currentTimeMillis()),
                "Failed sapling spot must enter cooldown");

        // Now allow generateTree to succeed for non-cooldown open spot (2, 64, 2)
        grid.generateTreeHandler = (loc, pred) -> {
            if (loc.getBlockX() == -2)
                return false;
            grid.setBlock(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), Material.OAK_LOG);
            return true;
        };
        grid.generateTreeResult = true;

        minion.setLastActionWasPlace(false);
        tickTask.tickForagingMinion(minion, MinionRegistry.get("oak"));
        assertEquals(Material.OAK_LOG, grid.getBlock(openSpot.getBlockX(), openSpot.getBlockY(), openSpot.getBlockZ()),
                "Minion should skip blocked spot on cooldown and grow next valid sapling");
    }

    @Test
    public void testIdealLayoutShowcaseAndCustomMinionDynamicResolution() {
        // 5x5, 7x7, and 9x9 N/C/S viewport slicing always keeps Minion Head row (Z=0)
        // inside Rows 0..4
        for (int radius : new int[] { 2, 3, 4 }) {
            for (com.minionx.gui.MinionLayoutHolder.ViewportSlice slice : com.minionx.gui.MinionLayoutHolder.ViewportSlice
                    .values()) {
                int startZ = com.minionx.gui.MinionLayoutGUI.computeStartZ(radius, slice);
                int minionRow = -startZ;
                assertTrue(minionRow >= 0 && minionRow <= 4,
                        "Minion Head must stay visible inside rows 0..4 for radius=" + radius + ", slice=" + slice);
            }
        }

        // Custom Creator Studio Cactus Farming Minion -> automatically gets
        // checkerboard air safety gaps
        MinionCreatorSession cactusSession = new MinionCreatorSession("custom_thorny");
        cactusSession.setArchetype(MinionArchetype.FARMING);
        cactusSession.setTargetMob(null);
        cactusSession.setTargetBlock(Material.CACTUS);
        cactusSession.setExactDropItem(new ItemStack(Material.CACTUS, 3));
        MinionDefinition customCactus = cactusSession.buildDefinition();

        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.TARGET_SPOT,
                com.minionx.gui.MinionLayoutGUI.classifyTile(customCactus, 2, -2, -2));
        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.EMPTY_SAFETY_GAP,
                com.minionx.gui.MinionLayoutGUI.classifyTile(customCactus, 2, -2, -1));

        // Custom Creator Studio Jungle Foraging Minion -> automatically gets trunk
        // exclusion step 3
        MinionCreatorSession jungleSession = new MinionCreatorSession("custom_rainforest");
        jungleSession.setArchetype(MinionArchetype.FORAGING);
        jungleSession.setTargetMob(null);
        jungleSession.setTargetBlock(Material.JUNGLE_LOG);
        jungleSession.setExactDropItem(new ItemStack(Material.JUNGLE_LOG, 1));
        MinionDefinition customJungle = jungleSession.buildDefinition();

        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.TRUNK_ANCHOR,
                com.minionx.gui.MinionLayoutGUI.classifyTile(customJungle, 4, -3, -3));
        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.EMPTY_SAFETY_GAP,
                com.minionx.gui.MinionLayoutGUI.classifyTile(customJungle, 4, -2, -2));

        // Cocoa Beans blueprint places Jungle Log pillars + Cocoa Pod zones
        MinionDefinition cocoa = MinionRegistry.get("cocoa_beans");
        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.TRUNK_ANCHOR,
                com.minionx.gui.MinionLayoutGUI.classifyTile(cocoa, 2, -1, -1));
        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.POD_SPACE,
                com.minionx.gui.MinionLayoutGUI.classifyTile(cocoa, 2, -1, 0));

        // Short lore dynamically resolves custom Jungle Minion spacing = 3 and 4
        // logs/chop
        MinionRegistry.register(customJungle);
        com.minionx.core.Minion customMinion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null,
                1, null);
        customMinion.setCustomDefinitionId("custom_rainforest");
        java.util.List<String> lore = com.minionx.gui.MinionLayoutGUI.getShortStructureLore(customMinion);
        assertTrue(lore.stream().anyMatch(l -> l.contains("spacing") && l.contains("3")),
                "Custom Jungle minion lore should advertise spacing 3 dynamically");
    }

    @Test
    public void testPickupTransactionPreventsTickAndDialogueExpiresBeforeCooldown() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();

        Location loc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion minion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                loc);
        minion.setCustomDefinitionId("sugar_cane");
        manager.register(minion);

        // Even while action cooldown hasn't elapsed, expired dialogue must clear
        // promptly
        minion.speak("Hello!", -1000L);
        assertFalse(minion.hasActiveDialogue());
        minion.setLastActionTime(System.currentTimeMillis());
        assertFalse(tickTask.tickMinion(minion), "Action cooldown still active");
        assertNull(minion.getLastHologramText(), "Expired dialogue should clear before cooldown short-circuit");

        // Active pickup transaction or unregistered minion must never tick
        assertTrue(minion.tryAcquireTransaction());
        minion.setLastActionTime(0L);
        assertFalse(tickTask.tickMinion(minion), "Minion in pickup transaction must not tick");
        minion.releaseTransaction();

        manager.unregister(minion);
        assertFalse(tickTask.tickMinion(minion), "Unregistered minion must not tick or respawn holograms");
    }

    @Test
    public void testStemMinionWorksOnPlainDirtWithoutPreTilledFarmland() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();

        Location minionLoc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion minion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                minionLoc);
        minion.setCustomDefinitionId("pumpkin");
        manager.register(minion);

        // Plain grass/dirt around minion (zero pre-tilled farmland)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                grid.setBlock(dx, 63, dz, Material.GRASS_BLOCK);
            }
        }

        // First 12 ticks must plant all 6 stems and mature all 6 stems to max age (7) with 0 premature harvests
        for (int i = 0; i < 12; i++) {
            minion.setLastActionTime(0L);
            tickTask.tickMinion(minion);
            assertEquals(0, minion.getTotalHarvested(), "Stems must plant and mature before harvesting");
            assertNotEquals(MinionState.NO_SPACE, minion.getState());
        }

        // Produce pumpkins next to mature stems BEFORE entering the Harvest <-> Spawn loop
        boolean firstHarvestSeen = false;
        for (int i = 0; i < 12; i++) {
            int beforeHarvest = minion.getTotalHarvested();
            minion.setLastActionTime(0L);
            tickTask.tickMinion(minion);
            assertNotEquals(MinionState.NO_SPACE, minion.getState(),
                    "Stem minion must never stall in NO_SPACE on plain dirt");
            if (!firstHarvestSeen && minion.getTotalHarvested() > beforeHarvest) {
                firstHarvestSeen = true;
                long pumpkinsRemaining = grid.blocks.values().stream().filter(m -> m == Material.PUMPKIN).count();
                assertTrue(pumpkinsRemaining >= 1,
                        "Multiple stems must have produced pumpkins before the first harvest starts");
            }
        }
        assertTrue(minion.getTotalStoredCount() > 0, "Pumpkin minion on plain dirt must enter harvest loop cleanly");
    }

    @Test
    public void testWheatMinionFillsAllSpotsBeforeHarvestingEvenWhenEarlyCropsMature() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();

        Location minionLoc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion minion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                minionLoc);
        minion.setCustomDefinitionId("wheat");
        manager.register(minion);

        // 20 spots planted with mature Age-7 Wheat, 2 spots untilled (1 with
        // SHORT_GRASS), 2 empty Farmland
        int idx = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                if (idx < 20) {
                    grid.setBlock(dx, 63, dz, Material.FARMLAND);
                    grid.setBlock(dx, 64, dz, Material.WHEAT, ageableProxy(Material.WHEAT, 7));
                } else if (idx == 20) {
                    grid.setBlock(dx, 63, dz, Material.GRASS_BLOCK);
                    grid.setBlock(dx, 64, dz, Material.SHORT_GRASS);
                } else if (idx == 21) {
                    grid.setBlock(dx, 63, dz, Material.DIRT);
                } else {
                    grid.setBlock(dx, 63, dz, Material.FARMLAND);
                }
                idx++;
            }
        }

        // First 4 ticks MUST fill all 4 unplanted slots (including SHORT_GRASS dirt)
        // BEFORE harvesting any mature wheat!
        for (int t = 0; t < 4; t++) {
            minion.setLastActionTime(0L);
            tickTask.tickMinion(minion);
            assertEquals(0, minion.getTotalStoredCount(),
                    "Wheat minion must finish filling all 24 spots before harvesting");
        }

        // Next 4 ticks MUST mature all 4 newly planted wheat to max age (7) before harvesting!
        for (int t = 0; t < 4; t++) {
            minion.setLastActionTime(0L);
            tickTask.tickMinion(minion);
            assertEquals(0, minion.getTotalStoredCount(),
                    "Wheat minion must grow all 24 wheat to max age before starting harvest");
        }

        // Now all 24 spots must be FARMLAND + max-age (7) WHEAT
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                assertEquals(Material.FARMLAND, grid.getBlock(dx, 63, dz));
                assertEquals(Material.WHEAT, grid.getBlock(dx, 64, dz));
                org.bukkit.block.data.Ageable ag = (org.bukkit.block.data.Ageable) grid.world.getBlockAt(dx, 64, dz).getBlockData();
                assertEquals(7, ag.getAge(), "All 24 wheat must reach max growth state (age 7) before first harvest");
            }
        }

        // Next tick harvests #1 cleanly, then replants, then harvests #2 (2-action steady state)
        minion.setLastActionTime(0L);
        tickTask.tickMinion(minion);
        assertEquals(1, minion.getTotalHarvested());

        minion.setLastActionTime(0L);
        tickTask.tickMinion(minion);
        assertEquals(1, minion.getTotalHarvested(), "Second steady action replants harvested spot");

        minion.setLastActionTime(0L);
        tickTask.tickMinion(minion);
        assertEquals(2, minion.getTotalHarvested(), "Third steady action harvests again (2-action cadence)");
    }

    @Test
    public void testTreeMinionClearsSaplingAndUsesSpeciesPureFallbackForAllSpecies() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();
        grid.generateTreeResult = false; // Simulate tight canopy/wall causing vanilla generateTree failure

        Location minionLoc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion birch = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                minionLoc);
        birch.setCustomDefinitionId("birch");
        manager.register(birch);

        grid.setBlock(2, 63, 2, Material.GRASS_BLOCK);
        grid.setBlock(2, 64, 2, Material.BIRCH_SAPLING);
        // Simulate an adjacent tree leaf at trunk+1 to prove compact fallback replaces
        // non-unsafe leaves cleanly
        grid.setBlock(2, 65, 2, Material.BIRCH_LEAVES);

        boolean grown = tickTask.growTree(birch, grid.world.getBlockAt(2, 64, 2), Material.BIRCH_LOG,
                Material.BIRCH_LEAVES);
        assertTrue(grown, "Birch tree must grow via same-species compact fallback when vanilla generateTree fails");
        assertEquals(Material.BIRCH_LOG, grid.getBlock(2, 64, 2));
        assertEquals(Material.BIRCH_LOG, grid.getBlock(2, 65, 2));
        assertNotEquals(MinionState.NO_SPACE, birch.getState());
    }

    @Test
    public void testTreeAndCaneMinionsFinishFullGrowthSetupBeforeHarvesting() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);

        // 1. Oak minion with 1 grown tree + 2 remaining saplings must grow remaining saplings BEFORE chopping
        FakeWorldGrid oakGrid = new FakeWorldGrid();
        oakGrid.generateTreeResult = false;
        Location oakLoc = new Location(oakGrid.world, 0, 64, 0);
        com.minionx.core.Minion oak = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, oakLoc);
        oak.setCustomDefinitionId("oak");
        manager.register(oak);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                oakGrid.setBlock(dx, 63, dz, Material.DIRT);
            }
        }
        oakGrid.setBlock(-2, 64, -2, Material.OAK_LOG);
        oakGrid.setBlock(-2, 65, -2, Material.OAK_LOG);
        oakGrid.setBlock(2, 64, -2, Material.OAK_SAPLING);
        oakGrid.setBlock(-2, 64, 2, Material.OAK_SAPLING);
        oakGrid.setBlock(2, 64, 2, Material.OAK_SAPLING);
        oakGrid.setBlock(2, 64, 0, Material.STONE); // Fill spacing slots so only (-2,-2), (2,-2), (-2,2), (2,2) exist

        // Block other spots with STONE so nonAdjacentPlantable is empty and only the 3 saplings remain
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                oakGrid.setBlock(dx, 64, dz, Material.STONE);
            }
        }

        // First 3 ticks must grow all 3 saplings into logs BEFORE chopping!
        for (int i = 0; i < 3; i++) {
            oak.setLastActionTime(0L);
            tickTask.tickMinion(oak);
            assertEquals(0, oak.getTotalHarvested(), "Tree minion must grow remaining saplings before first chop");
        }
        assertEquals(Material.OAK_LOG, oakGrid.getBlock(2, 64, -2));
        assertEquals(Material.OAK_LOG, oakGrid.getBlock(-2, 64, 2));
        assertEquals(Material.OAK_LOG, oakGrid.getBlock(2, 64, 2));

        // 4th tick chops cleanly
        oak.setLastActionTime(0L);
        tickTask.tickMinion(oak);
        assertEquals(4, oak.getTotalHarvested());

        // 2. Sugar Cane with 1 tall stalk (harvestable) + 2 base-only stalks must grow remaining stalks first
        FakeWorldGrid caneGrid = new FakeWorldGrid();
        Location caneLoc = new Location(caneGrid.world, 0, 64, 0);
        com.minionx.core.Minion cane = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, caneLoc);
        cane.setCustomDefinitionId("sugar_cane");
        manager.register(cane);

        caneGrid.setBlock(1, 63, 0, Material.WATER);
        caneGrid.setBlock(0, 63, 2, Material.WATER);
        caneGrid.setBlock(2, 63, 0, Material.SAND);
        caneGrid.setBlock(1, 63, 1, Material.SAND);
        caneGrid.setBlock(0, 63, 1, Material.SAND);
        // 1 already height-2 stalk, 2 height-1 growable stalks
        caneGrid.setBlock(2, 64, 0, Material.SUGAR_CANE);
        caneGrid.setBlock(2, 65, 0, Material.SUGAR_CANE);
        caneGrid.setBlock(1, 64, 1, Material.SUGAR_CANE);
        caneGrid.setBlock(0, 64, 1, Material.SUGAR_CANE);

        // Next 2 ticks must grow both height-1 bases to height-2 BEFORE harvesting!
        cane.setLastActionTime(0L);
        tickTask.tickMinion(cane);
        assertEquals(0, cane.getTotalHarvested());
        cane.setLastActionTime(0L);
        tickTask.tickMinion(cane);
        assertEquals(0, cane.getTotalHarvested());
        assertEquals(Material.SUGAR_CANE, caneGrid.getBlock(1, 65, 1));
        assertEquals(Material.SUGAR_CANE, caneGrid.getBlock(0, 65, 1));

        // 3rd tick harvests cleanly
        cane.setLastActionTime(0L);
        tickTask.tickMinion(cane);
        assertEquals(1, cane.getTotalHarvested());
    }

    @Test
    public void testMinionStorageChestsAndLidClearanceNeverOverwritten() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);

        // 1. Pumpkin Minion with linked CHEST at (1,64,0) and buried CHEST at (-1,63,0) surrounded by stems
        FakeWorldGrid stemGrid = new FakeWorldGrid();
        Location pumpkinLoc = new Location(stemGrid.world, 0, 64, 0);
        com.minionx.core.Minion pumpkin = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, pumpkinLoc);
        pumpkin.setCustomDefinitionId("pumpkin");
        Location linkedChest = new Location(stemGrid.world, 1, 64, 0);
        pumpkin.linkStorage(linkedChest, "small_storage");
        manager.register(pumpkin);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                stemGrid.setBlock(dx, 63, dz, Material.DIRT);
            }
        }
        stemGrid.setBlock(1, 64, 0, Material.CHEST);
        stemGrid.setBlock(-1, 63, 0, Material.CHEST);
        // Pre-place 6 mature stems directly adjacent to (1,64,0) and (-1,64,0)
        int[][] stemCoords = { {1, 1}, {1, -1}, {2, 0}, {-1, 1}, {-1, -1}, {-2, 0} };
        for (int[] sc : stemCoords) {
            stemGrid.setBlock(sc[0], 63, sc[1], Material.FARMLAND);
            stemGrid.setBlock(sc[0], 64, sc[1], Material.PUMPKIN_STEM, ageableProxy(Material.PUMPKIN_STEM, 7));
        }

        for (int i = 0; i < 25; i++) {
            pumpkin.setLastActionTime(0L);
            tickTask.tickMinion(pumpkin);
            assertEquals(Material.CHEST, stemGrid.getBlock(1, 64, 0),
                    "Fruit spawning must never overwrite linked storage CHEST");
            assertEquals(Material.CHEST, stemGrid.getBlock(-1, 63, 0),
                    "Ground under farm must never overwrite chest at Y-1");
            assertEquals(Material.AIR, stemGrid.getBlock(-1, 64, 0),
                    "Chest lid clearance at Y+1 must stay AIR");
        }
        assertTrue(pumpkin.getTotalStoredCount() > 0, "Pumpkin minion should still harvest normally around storage");

        // 2. Oak Foraging Minion compact/sapling growth must preserve storage at (1,64,0) and lid AIR at (1,65,0)
        FakeWorldGrid oakGrid = new FakeWorldGrid();
        Location oakLoc = new Location(oakGrid.world, 0, 64, 0);
        com.minionx.core.Minion oak = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, oakLoc);
        oak.setCustomDefinitionId("oak");
        oak.linkStorage(new Location(oakGrid.world, 1, 64, 0), "small_storage");
        manager.register(oak);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                oakGrid.setBlock(dx, 63, dz, Material.DIRT);
            }
        }
        oakGrid.setBlock(1, 64, 0, Material.CHEST);
        for (int i = 0; i < 12; i++) {
            oak.setLastActionTime(0L);
            tickTask.tickMinion(oak);
            assertEquals(Material.CHEST, oakGrid.getBlock(1, 64, 0),
                    "Foraging minion must never overwrite storage chest");
            assertEquals(Material.AIR, oakGrid.getBlock(1, 65, 0),
                    "Foraging minion must preserve chest lid clearance");
        }

        // 3. Cobblestone Miner must protect buried chest lid and neighboring minion occupancy in working floor
        FakeWorldGrid minerGrid = new FakeWorldGrid();
        Location minerLoc = new Location(minerGrid.world, 0, 64, 0);
        com.minionx.core.Minion miner = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, minerLoc);
        miner.setCustomDefinitionId("cobblestone");
        Location minerChestBelowFloor = new Location(minerGrid.world, 1, 62, 0);
        miner.linkStorage(minerChestBelowFloor, "small_storage");
        manager.register(miner);

        com.minionx.core.Minion neighbor = new com.minionx.core.Minion(
                UUID.randomUUID(), UUID.randomUUID(), null, 1, new Location(minerGrid.world, -1, 63, 0));
        neighbor.setCustomDefinitionId("cobblestone");
        manager.register(neighbor);

        minerGrid.setBlock(1, 62, 0, Material.CHEST);
        for (int i = 0; i < 30; i++) {
            miner.setLastActionTime(0L);
            tickTask.tickMinion(miner);
            assertEquals(Material.AIR, minerGrid.getBlock(1, 63, 0),
                    "Miner must not place solid stone directly above a chest lid");
            assertEquals(Material.AIR, minerGrid.getBlock(-1, 63, 0),
                    "Miner must not place solid stone onto neighboring minion block");
        }
    }

    private static org.bukkit.block.data.Ageable ageableProxy(Material mat, int initialAge) {
        final int[] age = { initialAge };
        return (org.bukkit.block.data.Ageable) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.block.data.Ageable.class.getClassLoader(),
                new Class<?>[] { org.bukkit.block.data.Ageable.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAge" -> age[0];
                    case "setAge" -> {
                        age[0] = (int) args[0];
                        yield null;
                    }
                    case "getMaximumAge" -> 7;
                    case "getMaterial" -> mat;
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class)
            return false;
        if (type == byte.class)
            return (byte) 0;
        if (type == short.class)
            return (short) 0;
        if (type == int.class)
            return 0;
        if (type == long.class)
            return 0L;
        if (type == float.class)
            return 0f;
        if (type == double.class)
            return 0d;
        if (type == java.util.List.class || type == java.util.Collection.class)
            return java.util.Collections.emptyList();
        if (type == java.util.Set.class)
            return java.util.Collections.emptySet();
        return null;
    }

    private static class FakeWorldGrid {
        final java.util.Map<String, Material> blocks = new java.util.HashMap<>();
        final java.util.Map<String, org.bukkit.block.data.BlockData> blockDataMap = new java.util.HashMap<>();
        final java.util.Map<String, Byte> lightLevels = new java.util.HashMap<>();
        final java.util.Set<String> physicsResetKeys = new java.util.HashSet<>();
        boolean generateTreeResult = true;
        java.util.function.BiPredicate<Location, java.util.function.Predicate<org.bukkit.block.BlockState>> generateTreeHandler;
        final org.bukkit.World world;

        FakeWorldGrid() {
            this.world = (org.bukkit.World) java.lang.reflect.Proxy.newProxyInstance(
                    org.bukkit.World.class.getClassLoader(),
                    new Class<?>[] { org.bukkit.World.class },
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getName" -> "fake_world";
                        case "isChunkLoaded" -> true;
                        case "equals" -> args != null && args.length == 1 && args[0] == proxy;
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "getBlockAt" -> {
                            if (args.length == 1 && args[0] instanceof Location l) {
                                yield blockProxy(l.getBlockX(), l.getBlockY(), l.getBlockZ());
                            }
                            yield blockProxy((int) args[0], (int) args[1], (int) args[2]);
                        }
                        case "generateTree" -> {
                            if (generateTreeHandler != null && args != null && args.length >= 4) {
                                @SuppressWarnings("unchecked")
                                java.util.function.Predicate<org.bukkit.block.BlockState> pred = (java.util.function.Predicate<org.bukkit.block.BlockState>) args[3];
                                yield generateTreeHandler.test((Location) args[0], pred);
                            }
                            yield generateTreeResult;
                        }
                        default -> defaultValue(method.getReturnType());
                    });
        }

        private String key(int x, int y, int z) {
            return x + ":" + y + ":" + z;
        }

        void setBlock(int x, int y, int z, Material mat) {
            String k = key(x, y, z);
            blocks.put(k, mat);
            if (mat == Material.WHEAT || mat == Material.PUMPKIN_STEM || mat == Material.MELON_STEM
                    || mat == Material.CARROTS || mat == Material.POTATOES) {
                blockDataMap.put(k, ageableProxy(mat, 0));
            } else {
                blockDataMap.remove(k);
            }
        }

        void setBlock(int x, int y, int z, Material mat, org.bukkit.block.data.BlockData data) {
            blocks.put(key(x, y, z), mat);
            blockDataMap.put(key(x, y, z), data);
        }

        Material getBlock(int x, int y, int z) {
            return blocks.getOrDefault(key(x, y, z), Material.AIR);
        }

        void setLight(int x, int y, int z, byte level) {
            lightLevels.put(key(x, y, z), level);
        }

        Block blockProxy(int x, int y, int z) {
            return (Block) java.lang.reflect.Proxy.newProxyInstance(
                    Block.class.getClassLoader(),
                    new Class<?>[] { Block.class },
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getX" -> x;
                        case "getY" -> y;
                        case "getZ" -> z;
                        case "getWorld" -> world;
                        case "getLocation" -> new Location(world, x, y, z);
                        case "getType" -> getBlock(x, y, z);
                        case "setType" -> {
                            Material mat = (Material) args[0];
                            setBlock(x, y, z, mat);
                            if (args.length == 2 && Boolean.TRUE.equals(args[1]) && mat == Material.AIR) {
                                physicsResetKeys.add(key(x, y, z));
                            }
                            yield null;
                        }
                        case "getRelative" -> {
                            if (args.length == 1 && args[0] instanceof org.bukkit.block.BlockFace f) {
                                yield blockProxy(x + f.getModX(), y + f.getModY(), z + f.getModZ());
                            }
                            if (args.length == 3) {
                                yield blockProxy(x + (int) args[0], y + (int) args[1], z + (int) args[2]);
                            }
                            yield null;
                        }
                        case "getLightLevel" -> lightLevels.getOrDefault(key(x, y, z), (byte) 0);
                        case "getBlockData" -> blockDataMap.computeIfAbsent(key(x, y, z), k -> {
                            Material m = getBlock(x, y, z);
                            return (org.bukkit.block.data.BlockData) java.lang.reflect.Proxy.newProxyInstance(
                                    org.bukkit.block.data.BlockData.class.getClassLoader(),
                                    new Class<?>[] { org.bukkit.block.data.BlockData.class },
                                    (dp, dm, da) -> dm.getName().equals("getMaterial") ? m
                                            : defaultValue(dm.getReturnType()));
                        });
                        case "equals" -> {
                            if (args != null && args.length == 1 && args[0] instanceof Block other) {
                                yield other.getX() == x && other.getY() == y && other.getZ() == z;
                            }
                            yield false;
                        }
                        case "hashCode" -> key(x, y, z).hashCode();
                        default -> defaultValue(method.getReturnType());
                    });
        }
    }
}