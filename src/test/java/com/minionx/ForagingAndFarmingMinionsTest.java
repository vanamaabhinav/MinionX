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
        assertTrue(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(1, 64, 0),
                        Material.DIRT),
                "Dirt at any light level should be valid for mushrooms after light requirement removal");
        assertTrue(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(2, 64, 0),
                        Material.GRASS_BLOCK),
                "Grass at daylight (light 15) must be valid for mushrooms");
        assertTrue(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(2, 64, 0),
                        Material.COARSE_DIRT),
                "Coarse dirt at daylight must be valid for mushrooms");
        assertTrue(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(2, 64, 0),
                        Material.PODZOL),
                "Podzol ignores light level");
        assertTrue(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(2, 64, 0),
                        Material.MYCELIUM),
                "Mycelium ignores light level");
        assertFalse(
                com.minionx.core.MinionTickTask.isValidMushroomLightSpot(grid.world.getBlockAt(0, 64, 0),
                        Material.STONE),
                "Stone must remain invalid mushroom ground");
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

        // Fill all 12 STEM_SLOTs ((dx + dz) % 2 == 0) with attached stems + 1 fruit on
        // FRUIT_SLOT (2, 1) so setup is complete and only steady-state fruit harvest can fire
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                if (Math.abs(dx + dz) % 2 == 0) {
                    grid.setBlock(dx, 63, dz, Material.FARMLAND);
                    grid.setBlock(dx, 64, dz, Material.ATTACHED_PUMPKIN_STEM, attachedData);
                } else {
                    grid.setBlock(dx, 63, dz, Material.GRASS_BLOCK);
                }
            }
        }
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

        // Spot 1 fails pre-check (roof STONE blocks 4-log trunk) -> enters cooldown & keeps sapling intact
        assertFalse(
                tickTask.growTree(minion, grid.world.getBlockAt(blockedSpot), Material.OAK_LOG, Material.OAK_LEAVES));
        assertEquals(Material.OAK_SAPLING, grid.getBlock(-2, 64, -2),
                "Failed growTree must restore sapling block after cooldown failure");
        assertTrue(minion.isTreeSpotOnCooldown(blockedSpot, System.currentTimeMillis()),
                "Failed sapling spot must enter cooldown");

        // On next tick, minion skips cooled-down (-2,-2) and grows open TRUNK_ANCHOR spot (2, 64, 2)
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

        // Custom Creator Studio Jungle Foraging Minion -> unified 1x1 layout (8/12/24 trees, spacing 2)
        MinionCreatorSession jungleSession = new MinionCreatorSession("custom_rainforest");
        jungleSession.setArchetype(MinionArchetype.FORAGING);
        jungleSession.setTargetMob(null);
        jungleSession.setTargetBlock(Material.JUNGLE_LOG);
        jungleSession.setExactDropItem(new ItemStack(Material.JUNGLE_LOG, 1));
        MinionDefinition customJungle = jungleSession.buildDefinition();

        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.TRUNK_ANCHOR,
                com.minionx.gui.MinionLayoutGUI.classifyTile(customJungle, 4, -2, -2));
        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.EMPTY_SAFETY_GAP,
                com.minionx.gui.MinionLayoutGUI.classifyTile(customJungle, 4, -3, -3));

        // Cocoa Beans blueprint places Jungle Log pillars + Cocoa Pod zones
        MinionDefinition cocoa = MinionRegistry.get("cocoa_beans");
        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.TRUNK_ANCHOR,
                com.minionx.gui.MinionLayoutGUI.classifyTile(cocoa, 2, -1, -1));
        assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.POD_SPACE,
                com.minionx.gui.MinionLayoutGUI.classifyTile(cocoa, 2, -1, 0));

        // Short lore dynamically resolves custom Jungle Minion spacing = 2 and 4 logs/chop
        MinionRegistry.register(customJungle);
        com.minionx.core.Minion customMinion = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null,
                1, null);
        customMinion.setCustomDefinitionId("custom_rainforest");
        java.util.List<String> lore = com.minionx.gui.MinionLayoutGUI.getShortStructureLore(customMinion);
        assertTrue(lore.stream().anyMatch(l -> l.contains("spacing") && l.contains("2")),
                "Custom 1x1 Jungle minion lore should advertise spacing 2 dynamically");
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

        // First 24 ticks must till, plant, and mature all 12 STEM_SLOTs to max age (7) with 0 premature harvests
        for (int i = 0; i < 24; i++) {
            minion.setLastActionTime(0L);
            tickTask.tickMinion(minion);
            assertEquals(0, minion.getTotalHarvested(), "Stems must plant and mature before harvesting");
            assertNotEquals(MinionState.NO_SPACE, minion.getState());
        }

        // Next 12 ticks must fill all 12 FRUIT_SLOTs while leaving FRUIT_SLOT ground as GRASS_BLOCK (untilled)
        for (int i = 0; i < 12; i++) {
            minion.setLastActionTime(0L);
            tickTask.tickMinion(minion);
            assertEquals(0, minion.getTotalHarvested(),
                    "Stem minion must fill open FRUIT_SLOTs during setup before starting harvest loop");
            assertNotEquals(MinionState.NO_SPACE, minion.getState(),
                    "Stem minion must never stall in NO_SPACE on plain dirt");
        }
        assertEquals(12L, grid.blocks.values().stream().filter(m -> m == Material.PUMPKIN).count(),
                "All 12 checkerboard FRUIT_SLOTs must have pumpkins before steady-state harvest begins");
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                if (Math.abs(dx + dz) % 2 == 0) {
                    assertEquals(Material.FARMLAND, grid.getBlock(dx, 63, dz),
                            "STEM_SLOT (" + dx + "," + dz + ") must be tilled to FARMLAND");
                    assertEquals(7,
                            ((org.bukkit.block.data.type.Farmland) grid.world.getBlockAt(dx, 63, dz).getBlockData())
                                    .getMoisture(),
                            "Hypixel stem FARMLAND must remain hydrated at moisture 7");
                } else {
                    assertEquals(Material.GRASS_BLOCK, grid.getBlock(dx, 63, dz),
                            "FRUIT_SLOT (" + dx + "," + dz + ") must remain plain dirt/grass, not tilled");
                }
            }
        }

        // Steady-state loop alternates Harvest <-> Spawn
        minion.setLastActionTime(0L);
        tickTask.tickMinion(minion);
        assertEquals(1, minion.getTotalHarvested(), "First harvest should fire once checkerboard setup completes");
        assertEquals(11L, grid.blocks.values().stream().filter(m -> m == Material.PUMPKIN).count());
        assertTrue(minion.getTotalStoredCount() > 0, "Pumpkin minion on plain dirt must enter harvest loop cleanly");

        minion.setLastActionTime(0L);
        tickTask.tickMinion(minion);
        assertEquals(1, minion.getTotalHarvested(), "Second steady-state tick must respawn instead of double-harvesting");
        assertEquals(12L, grid.blocks.values().stream().filter(m -> m == Material.PUMPKIN).count());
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

        // 20 spots planted with mature Age-7 Wheat, 2 clear Dirt/Grass spots, 2 empty Farmland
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
                } else if (idx == 21) {
                    grid.setBlock(dx, 63, dz, Material.DIRT);
                } else {
                    grid.setBlock(dx, 63, dz, Material.FARMLAND);
                }
                idx++;
            }
        }

        // First 4 ticks MUST fill all 4 unplanted spots (including (2, 2) with no water pocket)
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

        // Next 5 ticks must grow all 3 stalks up to height 3 BEFORE harvesting!
        for (int i = 0; i < 5; i++) {
            cane.setLastActionTime(0L);
            tickTask.tickMinion(cane);
            assertEquals(0, cane.getTotalHarvested(), "Sugar cane must grow all stalks to height 3 before harvesting");
        }
        assertEquals(Material.SUGAR_CANE, caneGrid.getBlock(2, 66, 0));
        assertEquals(Material.SUGAR_CANE, caneGrid.getBlock(1, 66, 1));
        assertEquals(Material.SUGAR_CANE, caneGrid.getBlock(0, 66, 1));

        // 6th tick harvests cleanly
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

    @Test
    public void testPart1HypixelNormalCropsLayoutNoClearingNoLightAndMoistureProtection() {
        MinionRegistry.load();

        // 1. Soil crop Hypixel Ideal Layout: no WATER_CHANNEL pockets at (2, 2) or (+-2, +-2) across 5x5/7x7/9x9
        for (String id : java.util.List.of("wheat", "carrot", "potato", "nether_wart", "mushroom")) {
            MinionDefinition def = MinionRegistry.get(id);
            assertNotNull(def, "Definition missing: " + id);
            for (int radius : new int[] { 2, 3, 4 }) {
                assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.TARGET_SPOT,
                        com.minionx.gui.MinionLayoutGUI.classifyTile(def, radius, 2, 2),
                        id + " must treat (2,2) as TARGET_SPOT without water channel at radius=" + radius);
                assertEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.TARGET_SPOT,
                        com.minionx.gui.MinionLayoutGUI.classifyTile(def, radius, -2, -2),
                        id + " must treat (-2,-2) as TARGET_SPOT without water channel at radius=" + radius);
            }
        }
        com.minionx.core.Minion loreWheat = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, null);
        loreWheat.setCustomDefinitionId("wheat");
        assertTrue(com.minionx.gui.MinionLayoutGUI.getShortStructureLore(loreWheat).stream()
                .noneMatch(line -> line.toLowerCase().contains("water pocket")),
                "Wheat structure guide must not require water pockets");

        // 2. Surface clutter (SHORT_GRASS, SNOW) is NOT auto-cleared by normal crops; dry farmland hydrates to 7;
        //    all clear plants mature to max before first harvest
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);
        FakeWorldGrid grid = new FakeWorldGrid();
        Location wheatLoc = new Location(grid.world, 0, 64, 0);
        com.minionx.core.Minion wheat = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, wheatLoc);
        wheat.setCustomDefinitionId("wheat");
        manager.register(wheat);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                grid.setBlock(dx, 63, dz, Material.DIRT);
            }
        }
        // Leave one dry Farmland tile at (1, 63, 0) with moisture 0 and clutter at (-2, 64, -2) & (-1, 64, -2)
        grid.setBlock(1, 63, 0, Material.FARMLAND, farmlandProxy(0));
        grid.setBlock(1, 64, 0, Material.WHEAT, ageableProxy(Material.WHEAT, 7));
        grid.setBlock(-2, 64, -2, Material.SHORT_GRASS);
        grid.setBlock(-1, 64, -2, Material.SNOW);

        // 22 clear spots (21 dirt -> 21 plant+till ticks, plus 21 immature crops -> 21 mature ticks = 42 ticks total)
        for (int i = 0; i < 42; i++) {
            wheat.setLastActionTime(0L);
            tickTask.tickMinion(wheat);
            assertEquals(0, wheat.getTotalHarvested(),
                    "Must finish tilling, planting, and maturing all 21 clear spots before harvesting");
        }
        assertEquals(Material.SHORT_GRASS, grid.getBlock(-2, 64, -2), "SHORT_GRASS must remain for player to clear");
        assertEquals(Material.SNOW, grid.getBlock(-1, 64, -2), "SNOW must remain for player to clear");
        assertEquals(7, ((org.bukkit.block.data.type.Farmland) grid.world.getBlockAt(1, 63, 0).getBlockData()).getMoisture(),
                "Dry farmland must be rehydrated to max moisture (7) without water blocks");

        // Next tick harvests first mature crop
        wheat.setLastActionTime(0L);
        tickTask.tickMinion(wheat);
        assertEquals(1, wheat.getTotalHarvested());

        // 3. Daylight Mushroom minion plants & harvests at light 15
        FakeWorldGrid mushGrid = new FakeWorldGrid();
        Location mushLoc = new Location(mushGrid.world, 0, 64, 0);
        com.minionx.core.Minion mushroom = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1, mushLoc);
        mushroom.setCustomDefinitionId("mushroom");
        manager.register(mushroom);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                mushGrid.setBlock(dx, 63, dz, Material.DIRT);
                mushGrid.setLight(dx, 64, dz, (byte) 15);
            }
        }
        for (int i = 0; i < 24; i++) {
            mushroom.setLastActionTime(0L);
            tickTask.tickMinion(mushroom);
            assertEquals(0, mushroom.getTotalHarvested(), "Mushroom must fill all 24 daylight Dirt tiles first");
        }
        mushroom.setLastActionTime(0L);
        tickTask.tickMinion(mushroom);
        assertEquals(1, mushroom.getTotalHarvested(), "Mushroom must harvest after filling daylight Dirt tiles");

        // 4. CropGrowListener protects dry farmland fade & daylight mushroom physics inside minion plots
        com.minionx.listener.CropGrowListener listener = new com.minionx.listener.CropGrowListener(() -> manager);
        Block fadeBlock = grid.world.getBlockAt(2, 63, 2); // Wheat Farmland floor
        org.bukkit.block.BlockState dirtState = (org.bukkit.block.BlockState) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.block.BlockState.class.getClassLoader(),
                new Class<?>[] { org.bukkit.block.BlockState.class },
                (proxy, method, args) -> "getType".equals(method.getName()) ? Material.DIRT : defaultValue(method.getReturnType()));
        org.bukkit.event.block.BlockFadeEvent fadeEvent = new org.bukkit.event.block.BlockFadeEvent(fadeBlock, dirtState);
        listener.onBlockFade(fadeEvent);
        assertTrue(fadeEvent.isCancelled(), "Dry farmland inside Wheat minion floor must not fade back to Dirt");

        Block mushBlock = mushGrid.world.getBlockAt(2, 64, 2);
        mushBlock.setType(Material.RED_MUSHROOM, false);
        org.bukkit.event.block.BlockPhysicsEvent mushPhysics = new org.bukkit.event.block.BlockPhysicsEvent(
                mushBlock, mushBlock.getBlockData());
        listener.onBlockPhysics(mushPhysics);
        assertTrue(mushPhysics.isCancelled(), "Daylight mushroom on valid soil inside Mushroom plot must not pop off");

        mushGrid.setBlock(2, 63, 2, Material.AIR); // Digging soil underneath must still allow pop-off
        org.bukkit.event.block.BlockPhysicsEvent unsupportedPhysics = new org.bukkit.event.block.BlockPhysicsEvent(
                mushBlock, mushBlock.getBlockData());
        listener.onBlockPhysics(unsupportedPhysics);
        assertFalse(unsupportedPhysics.isCancelled(), "Mushroom with AIR underneath should pop normally");
    }

    @Test
    public void testPart2HypixelStemCheckerboardNoWaterNoClearingAnd7x7Scaling() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);

        // 1. GUI layout parity: checkerboard across radius 2..4 with zero WATER_CHANNEL tiles (including (2,2) / (±2,±2))
        for (String id : java.util.List.of("pumpkin", "melon")) {
            MinionDefinition def = MinionRegistry.get(id);
            assertNotNull(def, "Definition missing: " + id);
            for (int r = 2; r <= 4; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx == 0 && dz == 0)
                            continue;
                        com.minionx.gui.MinionLayoutGUI.BlueprintRole role =
                                com.minionx.gui.MinionLayoutGUI.classifyTile(def, r, dx, dz);
                        assertNotEquals(com.minionx.gui.MinionLayoutGUI.BlueprintRole.WATER_CHANNEL, role,
                                id + " r=" + r + " must not have WATER_CHANNEL at (" + dx + "," + dz + ")");
                        com.minionx.gui.MinionLayoutGUI.BlueprintRole expected =
                                (Math.abs(dx + dz) % 2 == 0)
                                        ? com.minionx.gui.MinionLayoutGUI.BlueprintRole.STEM_SLOT
                                        : com.minionx.gui.MinionLayoutGUI.BlueprintRole.FRUIT_SLOT;
                        assertEquals(expected, role, "Checkerboard parity mismatch at (" + dx + "," + dz + ")");
                    }
                }
            }
        }

        // 2. Player-cleared rule: SHORT_GRASS on STEM_SLOT and SNOW on FRUIT_SLOT are NOT auto-cleared
        FakeWorldGrid clutterGrid = new FakeWorldGrid();
        com.minionx.core.Minion pumpkin = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                new Location(clutterGrid.world, 0, 64, 0));
        pumpkin.setCustomDefinitionId("pumpkin");
        manager.register(pumpkin);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                clutterGrid.setBlock(dx, 63, dz, Material.DIRT);
                if (dx == 2 && dz == 2) {
                    clutterGrid.setBlock(dx, 64, dz, Material.SHORT_GRASS);
                } else if (dx == 1 && dz == 0) {
                    clutterGrid.setBlock(dx, 64, dz, Material.SNOW);
                }
            }
        }
        pumpkin.setLastActionTime(0L);
        tickTask.tickMinion(pumpkin);
        assertEquals(Material.SHORT_GRASS, clutterGrid.getBlock(2, 64, 2),
                "STEM_SLOT clutter must NOT be cleared by stem minion");
        assertEquals(Material.SNOW, clutterGrid.getBlock(1, 64, 0),
                "FRUIT_SLOT clutter must NOT be cleared by stem minion");

        // 3. Dry stem FARMLAND fade protection in CropGrowListener
        com.minionx.listener.CropGrowListener listener = new com.minionx.listener.CropGrowListener(() -> manager);
        Block stemSoil = clutterGrid.world.getBlockAt(2, 63, 0);
        stemSoil.setType(Material.FARMLAND, false);
        org.bukkit.block.BlockState dirtState = (org.bukkit.block.BlockState) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.block.BlockState.class.getClassLoader(),
                new Class<?>[] { org.bukkit.block.BlockState.class },
                (proxy, method, args) -> "getType".equals(method.getName()) ? Material.DIRT : defaultValue(method.getReturnType()));
        org.bukkit.event.block.BlockFadeEvent fadeEvent = new org.bukkit.event.block.BlockFadeEvent(stemSoil, dirtState);
        listener.onBlockFade(fadeEvent);
        assertTrue(fadeEvent.isCancelled(), "Dry farmland inside Pumpkin minion plot must not fade to Dirt");

        // 4. Radius=3 (7x7) Melon minion: 24 mature STEM_SLOTs + FRUIT_SLOT MELON -> awards 5 MELON_SLICEs
        FakeWorldGrid melonGrid = new FakeWorldGrid();
        com.minionx.core.Minion melon = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                new Location(melonGrid.world, 0, 64, 0));
        melon.setCustomDefinitionId("melon");
        melon.setUpgrade1Id("minion_expander"); // radius = 3 -> 7x7 checkerboard (24 STEM_SLOTs, 24 FRUIT_SLOTs)
        melon.setTotalHarvested(1);
        melon.setLastActionWasPlace(true);
        manager.register(melon);

        int stemCount = 0;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                if (Math.abs(dx + dz) % 2 == 0) {
                    melonGrid.setBlock(dx, 63, dz, Material.FARMLAND);
                    melonGrid.setBlock(dx, 64, dz, Material.MELON_STEM, ageableProxy(Material.MELON_STEM, 7));
                    stemCount++;
                } else {
                    melonGrid.setBlock(dx, 63, dz, Material.GRASS_BLOCK);
                }
            }
        }
        assertEquals(24, stemCount, "7x7 checkerboard must have 24 STEM_SLOTs");
        melonGrid.setBlock(3, 64, 0, Material.MELON); // 3+0=3 odd FRUIT_SLOT on outer 7x7 ring
        melon.setLastActionTime(0L);
        tickTask.tickMinion(melon);
        assertEquals(Material.AIR, melonGrid.getBlock(3, 64, 0),
                "7x7 Melon minion must harvest MELON on outer ring FRUIT_SLOT");
        assertEquals(5, melon.getTotalStoredCount(),
                "Harvesting 1 Melon must award 5 MELON_SLICEs");
    }

    @Test
    public void testPart3SugarCaneNoWaterCactusMinionRelativeAndCocoaSetupLoop() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);

        // 1. Sugar Cane: Hypixel 7-water/18-cane Ideal Layout & adjacent water enforcement
        MinionDefinition caneDef = MinionRegistry.get("sugar_cane");
        int outerWatersR2 = 0;
        int caneSpotsR2 = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                com.minionx.gui.MinionLayoutGUI.BlueprintRole role =
                        com.minionx.gui.MinionLayoutGUI.classifyTile(caneDef, 2, dx, dz);
                if (role == com.minionx.gui.MinionLayoutGUI.BlueprintRole.WATER_CHANNEL) {
                    outerWatersR2++;
                } else if (role == com.minionx.gui.MinionLayoutGUI.BlueprintRole.TARGET_SPOT) {
                    caneSpotsR2++;
                }
            }
        }
        assertEquals(6, outerWatersR2, "5x5 Hypixel Sugar Cane layout must have 6 outer water slots (+1 under minion = 7)");
        assertEquals(18, caneSpotsR2, "5x5 Hypixel Sugar Cane layout must have 18 cane slots");

        // Verify 100% of TARGET_SPOTs across r=2,3,4 border a WATER_CHANNEL or center (0,0) water
        for (int r : new int[] { 2, 3, 4 }) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx == 0 && dz == 0)
                        continue;
                    if (com.minionx.gui.MinionLayoutGUI.classifyTile(caneDef, r, dx, dz)
                            == com.minionx.gui.MinionLayoutGUI.BlueprintRole.TARGET_SPOT) {
                        boolean hasAdjWater = false;
                        for (int[] off : new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } }) {
                            int nx = dx + off[0];
                            int nz = dz + off[1];
                            if (nx == 0 && nz == 0) {
                                hasAdjWater = true;
                            } else if (Math.abs(nx) <= r && Math.abs(nz) <= r
                                    && com.minionx.gui.MinionLayoutGUI.classifyTile(caneDef, r, nx, nz)
                                            == com.minionx.gui.MinionLayoutGUI.BlueprintRole.WATER_CHANNEL) {
                                hasAdjWater = true;
                            }
                        }
                        assertTrue(hasAdjWater, "r=" + r + " TARGET_SPOT (" + dx + "," + dz + ") must touch water");
                    }
                }
            }
        }

        FakeWorldGrid caneGrid = new FakeWorldGrid();
        com.minionx.core.Minion cane = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                new Location(caneGrid.world, 0, 64, 0));
        cane.setCustomDefinitionId("sugar_cane");
        manager.register(cane);

        // All dry SAND/DIRT without ANY water -> must refuse to plant and enter NO_SPACE
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                caneGrid.setBlock(dx, 63, dz, Material.SAND);
            }
        }
        cane.setLastActionTime(0L);
        tickTask.tickMinion(cane);
        assertEquals(MinionState.NO_SPACE, cane.getState(), "Sugar cane must NOT plant on dry sand without adjacent water");
        assertEquals(0L, caneGrid.blocks.values().stream().filter(m -> m == Material.SUGAR_CANE).count());

        // Apply Hypixel 7-water layout (center water under minion at 0,63,0 + 6 layout channels)
        caneGrid.setBlock(0, 63, 0, Material.WATER);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                if (com.minionx.gui.MinionLayoutGUI.isSugarCaneWaterTile(2, dx, dz)) {
                    caneGrid.setBlock(dx, 63, dz, Material.WATER);
                } else {
                    caneGrid.setBlock(dx, 63, dz, (Math.abs(dz) % 2 == 1) ? Material.SAND : Material.DIRT);
                }
            }
        }
        // Leave SHORT_GRASS clutter on (2, 64, 2) -> must NOT be auto-cleared
        caneGrid.setBlock(2, 64, 2, Material.SHORT_GRASS);

        // 17 clear hydrated spots * 3 height = 51 ticks of full height-3 setup before first harvest
        for (int i = 0; i < 51; i++) {
            cane.setLastActionTime(0L);
            tickTask.tickMinion(cane);
            assertEquals(0, cane.getTotalHarvested(), "Cane must finish 3-high setup before harvesting (tick " + i + ")");
        }
        assertEquals(Material.SHORT_GRASS, caneGrid.getBlock(2, 64, 2), "Player clutter must not be cleared");
        assertEquals(Material.SUGAR_CANE, caneGrid.getBlock(1, 66, 0),
                "(1,0) next to center water (0,0) must host 3-tall cane");

        // Steady-state 2-action Harvest <-> Grow loop
        cane.setLastActionTime(0L);
        tickTask.tickMinion(cane);
        assertEquals(1, cane.getTotalHarvested());
        cane.setLastActionTime(0L);
        tickTask.tickMinion(cane);
        assertEquals(1, cane.getTotalHarvested(), "Second tick in loop must regrow rather than double-harvest");

        // 2. Cactus at odd negative world coordinate (-5, 64, 2): minion-relative parity matches layout GUI
        FakeWorldGrid cactusGrid = new FakeWorldGrid();
        com.minionx.core.Minion cactus = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                new Location(cactusGrid.world, -5, 64, 2));
        cactus.setCustomDefinitionId("cactus");
        manager.register(cactus);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                cactusGrid.setBlock(-5 + dx, 63, 2 + dz, Material.SAND);
            }
        }
        // 12 even minion-relative spots * 3 height = 36 ticks setup -> 0 premature harvests
        for (int i = 0; i < 36; i++) {
            cactus.setLastActionTime(0L);
            tickTask.tickMinion(cactus);
            assertEquals(0, cactus.getTotalHarvested());
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                Material expected = (Math.abs(dx + dz) % 2 == 0) ? Material.CACTUS : Material.AIR;
                assertEquals(expected, cactusGrid.getBlock(-5 + dx, 66, 2 + dz),
                        "Cactus height-3 parity mismatch at offset (" + dx + "," + dz + ")");
            }
        }
        cactus.setLastActionTime(0L);
        tickTask.tickMinion(cactus);
        assertEquals(1, cactus.getTotalHarvested());

        // 3. Cocoa Beans: places 3-high Jungle Log pillars on TRUNK_ANCHOR (±1,±1), plants & matures pods, then loops
        FakeWorldGrid cocoaGrid = new FakeWorldGrid();
        com.minionx.core.Minion cocoa = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                new Location(cocoaGrid.world, 0, 64, 0));
        cocoa.setCustomDefinitionId("cocoa_beans");
        manager.register(cocoa);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                cocoaGrid.setBlock(dx, 63, dz, Material.GRASS_BLOCK);
            }
        }
        // First 4 ticks place the 4 TRUNK_ANCHOR Jungle Log pillars (Y..Y+2)
        for (int i = 0; i < 4; i++) {
            cocoa.setLastActionTime(0L);
            tickTask.tickMinion(cocoa);
            assertEquals(0, cocoa.getTotalHarvested());
        }
        for (int[] anchor : new int[][] { { -1, -1 }, { -1, 1 }, { 1, -1 }, { 1, 1 } }) {
            for (int dy = 0; dy <= 2; dy++) {
                assertEquals(Material.JUNGLE_LOG, cocoaGrid.getBlock(anchor[0], 64 + dy, anchor[1]),
                        "TRUNK_ANCHOR pillar missing log at (" + anchor[0] + "," + dy + "," + anchor[1] + ")");
            }
        }
        // Next 36 plant + 36 mature = 72 ticks complete full setup before first harvest
        for (int i = 0; i < 72; i++) {
            cocoa.setLastActionTime(0L);
            tickTask.tickMinion(cocoa);
            assertEquals(0, cocoa.getTotalHarvested(), "Cocoa must plant and mature all pods before first harvest");
        }
        cocoa.setLastActionTime(0L);
        tickTask.tickMinion(cocoa);
        assertEquals(1, cocoa.getTotalHarvested());
        assertEquals(3, cocoa.getTotalStoredCount(), "Harvesting 1 Cocoa pod must award 3 COCOA_BEANS");
        cocoa.setLastActionTime(0L);
        tickTask.tickMinion(cocoa);
        assertEquals(1, cocoa.getTotalHarvested(), "Second tick in cocoa steady loop must replant instead of double-harvesting");

        // 4. Boundary Jungle Log at (2, 64, 0) must NEVER place Cocoa pods outside workingRadius (at x=3)
        FakeWorldGrid edgeCocoaGrid = new FakeWorldGrid();
        com.minionx.core.Minion edgeCocoa = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                new Location(edgeCocoaGrid.world, 0, 64, 0));
        edgeCocoa.setCustomDefinitionId("cocoa_beans");
        manager.register(edgeCocoa);
        edgeCocoaGrid.setBlock(2, 64, 0, Material.JUNGLE_LOG);
        for (int i = 0; i < 6; i++) {
            edgeCocoa.setLastActionTime(0L);
            tickTask.tickMinion(edgeCocoa);
        }
        assertEquals(Material.AIR, edgeCocoaGrid.getBlock(3, 64, 0),
                "Cocoa minion must NEVER plant pods outside workingRadius boundary");
    }

    @Test
    public void testPart4HypixelForagingLayoutHybridTreesAndCompleteChop() {
        MinionRegistry.load();
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        com.minionx.core.MinionTickTask tickTask = new com.minionx.core.MinionTickTask(manager);

        // 1. All 6 foraging species match 8 / 12 / 24 TRUNK_ANCHOR counts across radius 2, 3, 4
        for (String id : java.util.List.of("oak", "birch", "spruce", "dark_oak", "acacia", "jungle")) {
            MinionDefinition def = MinionRegistry.get(id);
            assertNotNull(def);
            assertEquals(8, countAnchors(def, 2), id + " radius=2 must have 8 anchors");
            assertEquals(12, countAnchors(def, 3), id + " radius=3 must have 12 anchors");
            assertEquals(24, countAnchors(def, 4), id + " radius=4 must have 24 anchors");
        }

        // 2. Oak 5x5 full setup: plants strictly on 8 TRUNK_ANCHORs, ignores non-anchor clutter, grows 8 4-log trees
        FakeWorldGrid oakGrid = new FakeWorldGrid();
        com.minionx.core.Minion oak = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                new Location(oakGrid.world, 0, 64, 0));
        oak.setCustomDefinitionId("oak");
        manager.register(oak);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0)
                    continue;
                oakGrid.setBlock(dx, 63, dz, Material.GRASS_BLOCK);
            }
        }
        oakGrid.setBlock(1, 64, 1, Material.SHORT_GRASS); // non-anchor clutter must remain untouched
        oakGrid.setBlock(-1, 64, 0, Material.RAIL);

        // 8 plant + 8 grow = 16 setup ticks -> zero premature chops
        for (int i = 0; i < 16; i++) {
            oak.setLastActionTime(0L);
            tickTask.tickMinion(oak);
            assertEquals(0, oak.getTotalHarvested(), "Must finish planting and growing all 8 trees first (tick " + i + ")");
        }
        assertEquals(Material.SHORT_GRASS, oakGrid.getBlock(1, 64, 1), "Surface grass clutter must stay untouched");
        assertEquals(Material.RAIL, oakGrid.getBlock(-1, 64, 0), "Rails must stay untouched");

        long oakLogsPlaced = oakGrid.blocks.values().stream().filter(m -> m == Material.OAK_LOG).count();
        assertEquals(32L, oakLogsPlaced, "8 oak custom mini-trees must place exactly 4 logs each (32 logs total)");

        // Steady-state chop harvests 1 tree -> awards 4 logs; next tick replants at freed anchor
        oak.setLastActionTime(0L);
        tickTask.tickMinion(oak);
        assertEquals(4, oak.getTotalHarvested());
        assertEquals(4, oak.getTotalStoredCount());
        assertEquals(28L, oakGrid.blocks.values().stream().filter(m -> m == Material.OAK_LOG).count());

        // 3. Untracked 6-high leaf-bridged Oak tree (simulating post-restart tall tree) removes ALL logs & ALL leaves
        FakeWorldGrid tallGrid = new FakeWorldGrid();
        com.minionx.core.Minion tallOak = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                new Location(tallGrid.world, 0, 64, 0));
        tallOak.setCustomDefinitionId("oak");
        manager.register(tallOak);
        for (int dy = 0; dy <= 2; dy++) {
            tallGrid.setBlock(2, 64 + dy, 2, Material.OAK_LOG);
        }
        tallGrid.setBlock(2, 67, 2, Material.OAK_LEAVES); // leaf bridge across middle gap
        tallGrid.setBlock(2, 68, 2, Material.OAK_LOG);
        tallGrid.setBlock(2, 69, 2, Material.OAK_LOG);
        tallGrid.setBlock(3, 69, 2, Material.OAK_LEAVES);
        // Also place persistent player leaf that must NOT be removed
        org.bukkit.block.data.type.Leaves persistentLeafData = (org.bukkit.block.data.type.Leaves) java.lang.reflect.Proxy
                .newProxyInstance(
                        org.bukkit.block.data.type.Leaves.class.getClassLoader(),
                        new Class<?>[] { org.bukkit.block.data.type.Leaves.class },
                        (p, m, a) -> switch (m.getName()) {
                            case "isPersistent" -> true;
                            case "getMaterial" -> Material.OAK_LEAVES;
                            default -> defaultValue(m.getReturnType());
                        });
        tallGrid.setBlock(1, 65, 2, Material.OAK_LEAVES, persistentLeafData);

        tickTask.executeChop(tallOak, tallGrid.world.getBlockAt(2, 64, 2), MinionRegistry.get("oak"), Material.OAK_LOG,
                Material.OAK_LEAVES);
        assertEquals(0L, tallGrid.blocks.values().stream().filter(m -> m == Material.OAK_LOG).count(),
                "Tall leaf-bridged Oak tree chop must leave 0 floating logs");
        assertEquals(Material.AIR, tallGrid.getBlock(2, 67, 2), "Non-persistent canopy leaves must clean up");
        assertEquals(Material.AIR, tallGrid.getBlock(3, 69, 2), "Upper non-persistent canopy leaves must clean up");
        assertEquals(Material.OAK_LEAVES, tallGrid.getBlock(1, 65, 2), "Player persistent leaves must stay intact");

        // 4. All other 5 species (birch, spruce, dark_oak, acacia, jungle) grow deterministic 4-log 1x1 custom trees
        for (String id : java.util.List.of("birch", "spruce", "dark_oak", "acacia", "jungle")) {
            MinionDefinition def = MinionRegistry.get(id);
            FakeWorldGrid sg = new FakeWorldGrid();
            com.minionx.core.Minion m = new com.minionx.core.Minion(UUID.randomUUID(), UUID.randomUUID(), null, 1,
                    new Location(sg.world, 0, 64, 0));
            m.setCustomDefinitionId(id);
            manager.register(m);
            sg.setBlock(2, 63, 2, Material.DIRT);
            sg.setBlock(2, 64, 2, def.getSaplingMaterial());
            assertTrue(tickTask.growTree(m, sg.world.getBlockAt(2, 64, 2), def.getTargetBlock(), def.getLeafMaterial()),
                    id + " custom 1x1 tree must grow cleanly");
            long logCount = sg.blocks.values().stream().filter(mat -> mat == def.getTargetBlock()).count();
            long leafCount = sg.blocks.values().stream().filter(mat -> mat == def.getLeafMaterial()).count();
            assertEquals(4L, logCount, id + " custom mini-tree must contain exactly 4 logs");
            assertTrue(leafCount >= 6L, id + " custom mini-tree must generate full species leaf crown");
        }
    }

    private static int countAnchors(MinionDefinition def, int radius) {
        int count = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (com.minionx.gui.MinionLayoutGUI.classifyTile(def, radius, dx, dz)
                        == com.minionx.gui.MinionLayoutGUI.BlueprintRole.TRUNK_ANCHOR) {
                    count++;
                }
            }
        }
        return count;
    }

    private static org.bukkit.block.data.type.Farmland farmlandProxy(int initialMoisture) {
        final int[] moisture = { initialMoisture };
        return (org.bukkit.block.data.type.Farmland) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.block.data.type.Farmland.class.getClassLoader(),
                new Class<?>[] { org.bukkit.block.data.type.Farmland.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMoisture" -> moisture[0];
                    case "setMoisture" -> {
                        moisture[0] = (int) args[0];
                        yield null;
                    }
                    case "getMaximumMoisture" -> 7;
                    case "getMaterial" -> Material.FARMLAND;
                    default -> defaultValue(method.getReturnType());
                });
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

        private static org.bukkit.block.data.type.Cocoa cocoaProxy(int initialAge) {
            final int[] age = { initialAge };
            final org.bukkit.block.BlockFace[] facing = { org.bukkit.block.BlockFace.NORTH };
            return (org.bukkit.block.data.type.Cocoa) java.lang.reflect.Proxy.newProxyInstance(
                    org.bukkit.block.data.type.Cocoa.class.getClassLoader(),
                    new Class<?>[] { org.bukkit.block.data.type.Cocoa.class },
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getAge" -> age[0];
                        case "setAge" -> {
                            age[0] = (int) args[0];
                            yield null;
                        }
                        case "getMaximumAge" -> 2;
                        case "getFacing" -> facing[0];
                        case "setFacing" -> {
                            facing[0] = (org.bukkit.block.BlockFace) args[0];
                            yield null;
                        }
                        case "getMaterial" -> Material.COCOA;
                        default -> defaultValue(method.getReturnType());
                    });
        }

        void setBlock(int x, int y, int z, Material mat) {
            String k = key(x, y, z);
            blocks.put(k, mat);
            if (mat == Material.WHEAT || mat == Material.PUMPKIN_STEM || mat == Material.MELON_STEM
                    || mat == Material.CARROTS || mat == Material.POTATOES) {
                blockDataMap.put(k, ageableProxy(mat, 0));
            } else if (mat == Material.COCOA) {
                blockDataMap.put(k, cocoaProxy(0));
            } else if (mat == Material.FARMLAND) {
                blockDataMap.put(k, farmlandProxy(0));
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
                        case "setBlockData" -> {
                            if (args != null && args.length >= 1 && args[0] instanceof org.bukkit.block.data.BlockData bd) {
                                blockDataMap.put(key(x, y, z), bd);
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