package com.minionx;

import com.minionx.api.*;
import com.minionx.gui.MinionCreatorSession;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MinionCreatorAndDefinitionTest {

    @Test
    public void testMinionCreatorSessionDefaults() {
        MinionCreatorSession session = new MinionCreatorSession("ruby");
        assertEquals("ruby", session.getId());
        assertEquals("&aRuby Minion", session.getDisplayName());
        assertEquals(MinionArchetype.MINER, session.getArchetype());
        assertEquals(Material.COBBLESTONE, session.getTargetBlock());
        assertEquals("ZOMBIE", session.getTargetMob());
        assertEquals(14.0, session.getActionDelay(), 0.01);
        assertEquals(1, session.getStorageSlots());
        assertEquals(2, session.getXpPerHarvest());
        assertFalse(session.isPerTierMode());
    }

    @Test
    public void testArchetypeToggleAndBuildDefinition() {
        MinionCreatorSession session = new MinionCreatorSession("goblin");
        session.setArchetype(MinionArchetype.COMBAT);
        session.setTargetMob("SkeletalKnight");
        session.setXpPerHarvest(10);
        session.setActionDelay(8.5);
        session.setStorageSlots(5);

        MinionDefinition def = session.buildDefinition();
        assertNotNull(def);
        assertEquals("goblin", def.getId());
        assertEquals(MinionArchetype.COMBAT, def.getArchetype());
        assertEquals("SkeletalKnight", def.getTargetMob());
        assertEquals(10, def.getXpPerHarvest());
        assertEquals(8.5, def.getDefaultActionDelay(), 0.01);
        assertEquals(5, def.getDefaultStorageSlots());
    }

    @Test
    public void testPerTierStyleOverrides() {
        MinionDefinition def = new MinionDefinition("paladin", "&ePaladin Minion", MinionArchetype.COMBAT,
                "default_skull", Material.LEATHER_CHESTPLATE, Color.fromRGB(100, 100, 100), new ItemStack(Material.STONE_SWORD),
                null, "ZOMBIE", new ItemStack(Material.ROTTEN_FLESH), 5, 12.0, 2);

        // Base style for Tier 1
        assertEquals("default_skull", def.getSkullTexture(1));
        assertEquals(Material.LEATHER_CHESTPLATE, def.getArmorMaterial(1));

        // Add Tier 11 override
        def.addTierStyle(11, new MinionDefinition.TierStyle("maxed_skull", Material.NETHERITE_CHESTPLATE,
                Color.fromRGB(50, 50, 50), new ItemStack(Material.NETHERITE_SWORD)));

        // Tier 1 still gets base style
        assertEquals("default_skull", def.getSkullTexture(1));
        assertEquals(Material.LEATHER_CHESTPLATE, def.getArmorMaterial(1));

        // Tier 11 gets override
        assertEquals("maxed_skull", def.getSkullTexture(11));
        assertEquals(Material.NETHERITE_CHESTPLATE, def.getArmorMaterial(11));
    }

    @Test
    public void testMinionRegistryDefaults() {
        MinionDefinition cobble = MinionRegistry.get("cobblestone");
        assertNotNull(cobble);
        assertEquals(MinionArchetype.MINER, cobble.getArchetype());
        assertEquals(Material.COBBLESTONE, cobble.getTargetBlock());

        MinionDefinition zombie = MinionRegistry.get("zombie");
        assertNotNull(zombie);
        assertEquals(MinionArchetype.COMBAT, zombie.getArchetype());
        assertEquals("ZOMBIE", zombie.getTargetMob());
    }

    @Test
    public void testSessionTierCycleWithinMaxTier() {
        MinionCreatorSession session = new MinionCreatorSession("custom_test");
        session.setMaxTier(7);
        assertEquals(7, session.getMaxTier());

        // Cycle through 1 to 7
        session.setSelectedTier(7);
        int next = session.getSelectedTier() + 1;
        if (next > session.getMaxTier()) next = 1;
        session.setSelectedTier(next);
        assertEquals(1, session.getSelectedTier());

        // Previous from 1 wraps to maxTier (7)
        int prev = session.getSelectedTier() - 1;
        if (prev < 1) prev = session.getMaxTier();
        session.setSelectedTier(prev);
        assertEquals(7, session.getSelectedTier());
    }

    @Test
    public void testSessionTierClampingWhenMaxTierLowered() {
        MinionCreatorSession session = new MinionCreatorSession("custom_clamp");
        session.setMaxTier(11);
        session.setSelectedTier(9);

        // Lower max tier to 5
        int newMax = 5;
        session.setMaxTier(newMax);
        if (session.getSelectedTier() > newMax) {
            session.setSelectedTier(newMax);
        }

        assertEquals(5, session.getMaxTier());
        assertEquals(5, session.getSelectedTier());
    }

    @Test
    public void testEffectiveSkullTextureInPerTierMode() {
        MinionCreatorSession session = new MinionCreatorSession("textured_minion");
        session.setSkullTexture("base_texture");
        session.setPerTierMode(true);
        session.setSelectedTier(3);
        session.setTierSkullTexture(3, "tier_3_texture");

        assertEquals("tier_3_texture", session.getEffectiveSkullTexture(3));
        // Tier 1 has no override so falls back to base
        assertEquals("base_texture", session.getEffectiveSkullTexture(1));
    }

    @Test
    public void testDynamicTierCapAndAutoClamp() {
        MinionCreatorSession session = new MinionCreatorSession("tier12_minion");
        session.setMaxTier(12);
        assertEquals(12, session.getMaxTier());

        session.setSelectedTier(12);
        assertEquals(12, session.getSelectedTier());

        // Lowering max tier automatically clamps selected tier
        session.setMaxTier(6);
        assertEquals(6, session.getMaxTier());
        assertEquals(6, session.getSelectedTier());
    }

    @Test
    public void testSpawnEggTargetResolutionAndBossGuards() {
        assertTrue(com.minionx.gui.MinionCreatorListener.isSpawnEgg(new ItemStack(Material.ZOMBIE_SPAWN_EGG)));
        assertFalse(com.minionx.gui.MinionCreatorListener.isSpawnEgg(new ItemStack(Material.EGG)));
        assertFalse(com.minionx.gui.MinionCreatorListener.isSpawnEgg(new ItemStack(Material.COBBLESTONE)));

        assertEquals(org.bukkit.entity.EntityType.GUARDIAN,
                com.minionx.gui.MinionCreatorListener.resolveMobFromSpawnEgg(new ItemStack(Material.GUARDIAN_SPAWN_EGG)));
        assertEquals(org.bukkit.entity.EntityType.WARDEN,
                com.minionx.gui.MinionCreatorListener.resolveMobFromSpawnEgg(new ItemStack(Material.WARDEN_SPAWN_EGG)));
        assertNotNull(com.minionx.gui.MinionCreatorListener.resolveMobFromSpawnEgg(new ItemStack(Material.MOOSHROOM_SPAWN_EGG)));

        assertTrue(com.minionx.gui.MinionCreatorListener.isAllowedMobTarget(org.bukkit.entity.EntityType.WARDEN));
        assertTrue(com.minionx.gui.MinionCreatorListener.isAllowedMobTarget(org.bukkit.entity.EntityType.BEE));
        assertFalse(com.minionx.gui.MinionCreatorListener.isAllowedMobTarget(org.bukkit.entity.EntityType.WITHER));
        assertFalse(com.minionx.gui.MinionCreatorListener.isAllowedMobTarget(org.bukkit.entity.EntityType.ENDER_DRAGON));
        assertFalse(com.minionx.gui.MinionCreatorListener.isAllowedMobTarget(org.bukkit.entity.EntityType.ARMOR_STAND));
    }

    @Test
    public void testApplyMobSpawnEggSetsTargetAndDefaultDropsWithoutEggDrop() {
        MinionCreatorSession session = new MinionCreatorSession("guardian_farm");
        session.setArchetype(MinionArchetype.COMBAT);

        assertTrue(com.minionx.gui.MinionCreatorListener.applyMobSpawnEgg(session, new ItemStack(Material.GUARDIAN_SPAWN_EGG)));
        assertEquals("GUARDIAN", session.getTargetMob());
        assertNull(session.getTargetBlock());
        assertEquals(Material.PRISMARINE_SHARD, session.getExactDropItem().getType());
        assertNotNull(session.getSecondaryDropItem());
        assertEquals(Material.COD, session.getSecondaryDropItem().getType());

        // Boss eggs must fail safely without mutating the session target
        assertFalse(com.minionx.gui.MinionCreatorListener.applyMobSpawnEgg(session, new ItemStack(Material.WITHER_SPAWN_EGG)));
        assertFalse(com.minionx.gui.MinionCreatorListener.applyMobSpawnEgg(session, new ItemStack(Material.ENDER_DRAGON_SPAWN_EGG)));
        assertEquals("GUARDIAN", session.getTargetMob());

        // Husbandry egg from farming crop clears targetBlock and sets animal drops
        MinionCreatorSession farmSession = new MinionCreatorSession("cow_farm");
        farmSession.setArchetype(MinionArchetype.FARMING);
        farmSession.setTargetBlock(Material.WHEAT);
        assertTrue(com.minionx.gui.MinionCreatorListener.applyMobSpawnEgg(farmSession, new ItemStack(Material.COW_SPAWN_EGG)));
        assertEquals("COW", farmSession.getTargetMob());
        assertNull(farmSession.getTargetBlock());
        assertEquals(Material.BEEF, farmSession.getExactDropItem().getType());
        assertEquals(Material.LEATHER, farmSession.getSecondaryDropItem().getType());

        // Unrecognized mob retains current non-egg drop rather than overwriting with spawn egg
        MinionCreatorSession exoticSession = new MinionCreatorSession("bee_farm");
        exoticSession.setArchetype(MinionArchetype.FARMING);
        exoticSession.setTargetBlock(Material.WHEAT);
        exoticSession.setExactDropItem(new ItemStack(Material.HONEY_BOTTLE));
        assertTrue(com.minionx.gui.MinionCreatorListener.applyMobSpawnEgg(exoticSession, new ItemStack(Material.ALLAY_SPAWN_EGG)));
        assertEquals("ALLAY", exoticSession.getTargetMob());
        assertEquals(Material.HONEY_BOTTLE, exoticSession.getExactDropItem().getType());
    }

    @Test
    public void testResolveMobEggIconFallbackAndAliases() {
        assertEquals(Material.ZOMBIE_SPAWN_EGG,
                com.minionx.gui.MinionCreatorGUI.resolveMobEggIcon("ZOMBIE", Material.SPAWNER));
        assertEquals(Material.MOOSHROOM_SPAWN_EGG,
                com.minionx.gui.MinionCreatorGUI.resolveMobEggIcon("MUSHROOM_COW", Material.LEAD));
        assertEquals(Material.SPAWNER,
                com.minionx.gui.MinionCreatorGUI.resolveMobEggIcon("SkeletalKnight", Material.SPAWNER));
        assertEquals(Material.LEAD,
                com.minionx.gui.MinionCreatorGUI.resolveMobEggIcon(null, Material.LEAD));
    }

    @Test
    public void testTypedMobNormalizationAndBrowserFiltering() {
        MinionCreatorSession session = new MinionCreatorSession("typed_mob_test");
        session.setArchetype(MinionArchetype.COMBAT);

        assertTrue(com.minionx.gui.MinionCreatorListener.applyTypedMobTarget(session, "warden"));
        assertEquals("WARDEN", session.getTargetMob());
        assertNull(session.getTargetBlock());
        assertEquals(Material.SCULK_CATALYST, session.getExactDropItem().getType());

        assertTrue(com.minionx.gui.MinionCreatorListener.applyTypedMobTarget(session, "iron golem"));
        assertEquals("IRON_GOLEM", session.getTargetMob());
        assertEquals(Material.IRON_INGOT, session.getExactDropItem().getType());

        // MythicMob exact casing is preserved when not a vanilla EntityType
        assertTrue(com.minionx.gui.MinionCreatorListener.applyTypedMobTarget(session, "SkeletalKnight"));
        assertEquals("SkeletalKnight", session.getTargetMob());

        // Disallowed boss entities must not overwrite previous target
        assertFalse(com.minionx.gui.MinionCreatorListener.applyTypedMobTarget(session, "WITHER"));
        assertFalse(com.minionx.gui.MinionCreatorListener.applyTypedMobTarget(session, "ender dragon"));
        assertEquals("SkeletalKnight", session.getTargetMob());

        java.util.List<org.bukkit.entity.EntityType> browseable = com.minionx.gui.MinionCreatorGUI.getBrowseableVanillaMobs();
        assertTrue(browseable.contains(org.bukkit.entity.EntityType.WARDEN));
        assertTrue(browseable.contains(org.bukkit.entity.EntityType.BEE));
        assertFalse(browseable.contains(org.bukkit.entity.EntityType.WITHER));
        assertFalse(browseable.contains(org.bukkit.entity.EntityType.ENDER_DRAGON));
        assertFalse(browseable.contains(org.bukkit.entity.EntityType.ARMOR_STAND));
    }

    @Test
    public void testTierStudioPaginationAndMultiItemRequirementsSession() {
        assertEquals(1, com.minionx.gui.TierEditorGUI.getTotalOverviewPages(12));
        assertEquals(1, com.minionx.gui.TierEditorGUI.getTotalOverviewPages(45));
        assertEquals(2, com.minionx.gui.TierEditorGUI.getTotalOverviewPages(46));
        assertEquals(2, com.minionx.gui.TierEditorGUI.getTotalOverviewPages(54));

        java.util.List<UpgradeRequirement> initial = java.util.List.of(
                new UpgradeRequirement(Material.REDSTONE, 64),
                new UpgradeRequirement(Material.IRON_INGOT, 16)
        );
        com.minionx.gui.TierEditorListener.TierEditSession editSession =
                new com.minionx.gui.TierEditorListener.TierEditSession("ruby", 2, 12.0, 3, 128, initial);

        // Existing requirements preserved & cloned safely
        assertEquals(2, editSession.requirements.size());
        assertEquals(64, editSession.requirements.get(0).getAmount());

        // Adding duplicate vanilla material merges quantities cleanly
        assertTrue(com.minionx.gui.TierEditorListener.addRequirementItem(editSession, new ItemStack(Material.REDSTONE, 32)));
        assertEquals(2, editSession.requirements.size());
        assertEquals(96, editSession.requirements.get(0).getAmount());

        // Adding distinct item appends entry
        assertTrue(com.minionx.gui.TierEditorListener.addRequirementItem(editSession, new ItemStack(Material.GOLD_INGOT, 8)));
        assertEquals(3, editSession.requirements.size());

        // Adjust & Middle-Click exact amount
        assertTrue(com.minionx.gui.TierEditorListener.adjustRequirementAmount(editSession, 2, -100));
        assertEquals(1, editSession.requirements.get(2).getAmount());
        assertTrue(com.minionx.gui.TierEditorListener.setRequirementAmount(editSession, 2, 2560));
        assertEquals(2560, editSession.requirements.get(2).getAmount());

        // Remove & Clear
        assertTrue(com.minionx.gui.TierEditorListener.removeRequirementAt(editSession, 1));
        assertEquals(2, editSession.requirements.size());
        com.minionx.gui.TierEditorListener.clearRequirements(editSession);
        assertTrue(editSession.requirements.isEmpty());
    }

    @Test
    public void testCustomMinionAutoUpgradeRequirementMatchesProducedCustomItem() {
        com.minionx.item.CustomItemSpec sulphurSpec = new com.minionx.item.CustomItemSpec(
                Material.RAW_GOLD, null, 1, 1.0, "&eSulphur Ore", null, 1001, false, null, null);
        java.util.List<MinionDefinition.DropEntry> drops = java.util.List.of(new MinionDefinition.DropEntry(sulphurSpec));
        MinionDefinition def = new MinionDefinition("test_sulphur_auto_req", "&eSulphur", MinionArchetype.MINER,
                null, Material.LEATHER_CHESTPLATE, Color.YELLOW, new ItemStack(Material.IRON_PICKAXE),
                Material.GOLD_ORE, null, drops, 2, 14.0, 1);
        def.setTierData(1, new MinionTier.TierData(14.0, 1, 80));
        def.setTierData(5, new MinionTier.TierData(11.0, 6, 2048));
        MinionRegistry.register(def);

        try {
            com.minionx.core.Minion m1 = new com.minionx.core.Minion(java.util.UUID.randomUUID(), MinionType.COBBLESTONE, 1);
            m1.setCustomDefinitionId("test_sulphur_auto_req");
            java.util.List<com.minionx.util.UpgradeCostHelper.Requirement> reqsT1 =
                    com.minionx.util.UpgradeCostHelper.getRequirements(m1);
            assertEquals(1, reqsT1.size());
            assertNotNull(reqsT1.get(0).getSpec());
            assertEquals(Material.RAW_GOLD, reqsT1.get(0).getMaterial());
            assertEquals(1001, reqsT1.get(0).getSpec().getCustomModelData());
            assertEquals(80, reqsT1.get(0).getRequiredAmount());
            assertFalse(reqsT1.get(0).isEnchanted());

            // Tier 5+ without a custom compressed recipe in recipes.yml should still require the produced custom item
            com.minionx.core.Minion m5 = new com.minionx.core.Minion(java.util.UUID.randomUUID(), MinionType.COBBLESTONE, 5);
            m5.setCustomDefinitionId("test_sulphur_auto_req");
            java.util.List<com.minionx.util.UpgradeCostHelper.Requirement> reqsT5 =
                    com.minionx.util.UpgradeCostHelper.getRequirements(m5);
            assertEquals(1, reqsT5.size());
            assertNotNull(reqsT5.get(0).getSpec());
            assertFalse(reqsT5.get(0).isEnchanted());
            assertEquals(2048, reqsT5.get(0).getRequiredAmount());
            assertEquals(1001, reqsT5.get(0).getSpec().getCustomModelData());
        } finally {
            MinionRegistry.unregister("test_sulphur_auto_req");
        }
    }

    @Test
    public void testHeadBrowserFamiliesAndBulkTierSkinCopy() {
        MinionRegistry.load(null);
        java.util.List<MinionDefinition> families = com.minionx.gui.MinionCreatorGUI.getBrowseableHeadFamilies();
        assertTrue(families.size() >= 36, "Expected all 36 skinned built-in minion families");

        MinionDefinition cobble = MinionRegistry.get("cobblestone");
        assertNotNull(cobble);

        MinionCreatorSession session = new MinionCreatorSession("my_cobble_clone");
        assertFalse(session.isPerTierMode());
        int copied = com.minionx.gui.MinionCreatorListener.applyFamilyTierSkins(session, cobble);
        assertEquals(12, copied);
        assertTrue(session.isPerTierMode(), "Copying all tier skins should enable Per-Tier Mode");
        assertEquals(12, session.getTierStyles().size());
        for (int t = 1; t <= 12; t++) {
            assertEquals(cobble.getSkullTexture(t), session.getEffectiveSkullTexture(t));
        }

        // Cosmetic skin copy (head-only vs full look)
        MinionCreatorSession skinSession = new MinionCreatorSession("styled_miner");
        MinionSkin cosmetic = new MinionSkin("knight", "&bKnight", "knight_tex",
                Color.fromRGB(10, 20, 30), Material.DIAMOND_CHESTPLATE, new ItemStack(Material.DIAMOND_SWORD), null);
        com.minionx.gui.MinionCreatorListener.applyCosmeticSkinToSession(skinSession, cosmetic, false);
        assertEquals("knight_tex", skinSession.getSkullTexture());
        assertEquals(Material.LEATHER_CHESTPLATE, skinSession.getArmorMaterial());

        com.minionx.gui.MinionCreatorListener.applyCosmeticSkinToSession(skinSession, cosmetic, true);
        assertEquals(Material.DIAMOND_CHESTPLATE, skinSession.getArmorMaterial());
        assertEquals(Material.DIAMOND_SWORD, skinSession.getHandItem().getType());
    }

    @Test
    public void testPistonDisplacementConflictBlocksPistonAffectingMinion() {
        com.minionx.core.MinionManager manager = new com.minionx.core.MinionManager();
        org.bukkit.Location minionLoc = new org.bukkit.Location(null, 10, 64, 10);
        com.minionx.core.Minion minion = new com.minionx.core.Minion(
                java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), MinionType.COBBLESTONE, 1, minionLoc);
        manager.register(minion);

        // 1. Piston adjacent at x=9 extending EAST directly into minion at x=10
        assertTrue(com.minionx.listener.MinionPlaceListener.isPistonDisplacementConflict(
                manager,
                new org.bukkit.Location(null, 9, 64, 10),
                org.bukkit.block.BlockFace.EAST,
                java.util.Collections.emptyList()));

        // 2. Piston pushing a slime/stone chain destination into minion at (10, 64, 10)
        assertTrue(com.minionx.listener.MinionPlaceListener.isPistonDisplacementConflict(
                manager,
                new org.bukkit.Location(null, 7, 64, 10),
                org.bukkit.block.BlockFace.EAST,
                java.util.List.of(
                        new org.bukkit.Location(null, 9, 64, 10),
                        new org.bukkit.Location(null, 10, 64, 10))));

        // 3. Piston extending AWAY (NORTH from (9, 64, 10) -> (9, 64, 9)) must NOT be blocked
        assertFalse(com.minionx.listener.MinionPlaceListener.isPistonDisplacementConflict(
                manager,
                new org.bukkit.Location(null, 9, 64, 10),
                org.bukkit.block.BlockFace.NORTH,
                java.util.List.of(new org.bukkit.Location(null, 9, 64, 9))));
    }
}
