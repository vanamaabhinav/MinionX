package com.minionx;

import com.minionx.api.MinionSkin;
import com.minionx.visual.MinionVisual;
import org.bukkit.Color;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MinionArmorVisualTest {

    @Test
    @DisplayName("Should resolve full matching armor set for Leather armor")
    void testLeatherArmorResolution() {
        assertEquals(Material.LEATHER_CHESTPLATE, MinionVisual.getMatchingChestplate(Material.LEATHER_CHESTPLATE));
        assertEquals(Material.LEATHER_LEGGINGS, MinionVisual.getMatchingLeggings(Material.LEATHER_CHESTPLATE));
        assertEquals(Material.LEATHER_BOOTS, MinionVisual.getMatchingBoots(Material.LEATHER_CHESTPLATE));
    }

    @Test
    @DisplayName("Should resolve full matching armor set (Chestplate, Leggings, Boots) for Iron armor")
    void testIronArmorResolution() {
        assertEquals(Material.IRON_CHESTPLATE, MinionVisual.getMatchingChestplate(Material.IRON_CHESTPLATE));
        assertEquals(Material.IRON_LEGGINGS, MinionVisual.getMatchingLeggings(Material.IRON_CHESTPLATE));
        assertEquals(Material.IRON_BOOTS, MinionVisual.getMatchingBoots(Material.IRON_CHESTPLATE));
    }

    @Test
    @DisplayName("Should resolve full matching armor set (Chestplate, Leggings, Boots) for Diamond armor")
    void testDiamondArmorResolution() {
        assertEquals(Material.DIAMOND_CHESTPLATE, MinionVisual.getMatchingChestplate(Material.DIAMOND_CHESTPLATE));
        assertEquals(Material.DIAMOND_LEGGINGS, MinionVisual.getMatchingLeggings(Material.DIAMOND_CHESTPLATE));
        assertEquals(Material.DIAMOND_BOOTS, MinionVisual.getMatchingBoots(Material.DIAMOND_CHESTPLATE));
    }

    @Test
    @DisplayName("Should resolve full matching armor set (Chestplate, Leggings, Boots) for Netherite armor")
    void testNetheriteArmorResolution() {
        assertEquals(Material.NETHERITE_CHESTPLATE, MinionVisual.getMatchingChestplate(Material.NETHERITE_CHESTPLATE));
        assertEquals(Material.NETHERITE_LEGGINGS, MinionVisual.getMatchingLeggings(Material.NETHERITE_CHESTPLATE));
        assertEquals(Material.NETHERITE_BOOTS, MinionVisual.getMatchingBoots(Material.NETHERITE_CHESTPLATE));
    }

    @Test
    @DisplayName("Should resolve full matching armor set (Chestplate, Leggings, Boots) for Golden armor")
    void testGoldenArmorResolution() {
        assertEquals(Material.GOLDEN_CHESTPLATE, MinionVisual.getMatchingChestplate(Material.GOLDEN_CHESTPLATE));
        assertEquals(Material.GOLDEN_LEGGINGS, MinionVisual.getMatchingLeggings(Material.GOLDEN_CHESTPLATE));
        assertEquals(Material.GOLDEN_BOOTS, MinionVisual.getMatchingBoots(Material.GOLDEN_CHESTPLATE));
    }

    @Test
    @DisplayName("Should resolve full matching armor set (Chestplate, Leggings, Boots) for Chainmail armor")
    void testChainmailArmorResolution() {
        assertEquals(Material.CHAINMAIL_CHESTPLATE, MinionVisual.getMatchingChestplate(Material.CHAINMAIL_CHESTPLATE));
        assertEquals(Material.CHAINMAIL_LEGGINGS, MinionVisual.getMatchingLeggings(Material.CHAINMAIL_CHESTPLATE));
        assertEquals(Material.CHAINMAIL_BOOTS, MinionVisual.getMatchingBoots(Material.CHAINMAIL_CHESTPLATE));
    }

    @Test
    @DisplayName("Should deduce full set even if input armor material was Leggings or Boots")
    void testArmorResolutionFromLeggingsOrBootsInput() {
        assertEquals(Material.IRON_CHESTPLATE, MinionVisual.getMatchingChestplate(Material.IRON_LEGGINGS));
        assertEquals(Material.IRON_LEGGINGS, MinionVisual.getMatchingLeggings(Material.IRON_LEGGINGS));
        assertEquals(Material.IRON_BOOTS, MinionVisual.getMatchingBoots(Material.IRON_LEGGINGS));

        assertEquals(Material.DIAMOND_CHESTPLATE, MinionVisual.getMatchingChestplate(Material.DIAMOND_BOOTS));
        assertEquals(Material.DIAMOND_LEGGINGS, MinionVisual.getMatchingLeggings(Material.DIAMOND_BOOTS));
        assertEquals(Material.DIAMOND_BOOTS, MinionVisual.getMatchingBoots(Material.DIAMOND_BOOTS));
    }

    @Test
    @DisplayName("Should safely handle null or AIR materials")
    void testAirOrNullInput() {
        assertNull(MinionVisual.getMatchingChestplate(null));
        assertNull(MinionVisual.getMatchingLeggings(null));
        assertNull(MinionVisual.getMatchingBoots(null));

        assertNull(MinionVisual.getMatchingChestplate(Material.AIR));
        assertNull(MinionVisual.getMatchingLeggings(Material.AIR));
        assertNull(MinionVisual.getMatchingBoots(Material.AIR));
    }

    @Test
    @DisplayName("Custom skins with non-leather armor (Gold/Diamond) must not be overwritten to Leather")
    void testCustomSkinPreservesNonLeatherArmorEvenWithDefaultColor() {
        MinionSkin goldWithColor = new MinionSkin(
                "gold_knight", "Gold Knight", null,
                Color.fromRGB(240, 180, 40), Material.GOLDEN_CHESTPLATE, null, null);
        assertEquals(Material.GOLDEN_CHESTPLATE,
                MinionVisual.resolveSkinArmorMaterial(Material.LEATHER_CHESTPLATE, goldWithColor));

        MinionSkin diamondSkin = new MinionSkin(
                "diamond_guard", "Diamond Guard", null,
                null, Material.DIAMOND_CHESTPLATE, null, null);
        assertEquals(Material.DIAMOND_CHESTPLATE,
                MinionVisual.resolveSkinArmorMaterial(Material.LEATHER_CHESTPLATE, diamondSkin));

        // Color-only skin without explicit armor material still renders with Leather
        MinionSkin colorOnlySkin = new MinionSkin(
                "red_dye", "Red Dye", null,
                Color.RED, null, null, null);
        assertEquals(Material.LEATHER_CHESTPLATE,
                MinionVisual.resolveSkinArmorMaterial(Material.IRON_CHESTPLATE, colorOnlySkin));
    }

    @Test
    @DisplayName("Dispenser armor and player manipulation events on minion ArmorStands must be cancelled")
    void testDispenserArmorAndStandManipulateProtection() {
        org.bukkit.entity.ArmorStand minionStand = proxyArmorStand(java.util.UUID.randomUUID().toString());
        org.bukkit.entity.ArmorStand plainStand = proxyArmorStand(null);

        assertTrue(com.minionx.listener.MinionInteractListener.isMinionArmorStand(minionStand));
        assertFalse(com.minionx.listener.MinionInteractListener.isMinionArmorStand(plainStand));

        org.bukkit.block.Block dispenser = (org.bukkit.block.Block) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.block.Block.class.getClassLoader(),
                new Class<?>[]{org.bukkit.block.Block.class},
                (p, m, a) -> null);
        org.bukkit.entity.Player player = (org.bukkit.entity.Player) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.entity.Player.class.getClassLoader(),
                new Class<?>[]{org.bukkit.entity.Player.class},
                (p, m, a) -> null);

        com.minionx.listener.MinionInteractListener listener = new com.minionx.listener.MinionInteractListener();

        org.bukkit.event.block.BlockDispenseArmorEvent dispenseMinion =
                new org.bukkit.event.block.BlockDispenseArmorEvent(
                        dispenser, new org.bukkit.inventory.ItemStack(Material.DIAMOND_HELMET), minionStand);
        listener.onBlockDispenseArmor(dispenseMinion);
        assertTrue(dispenseMinion.isCancelled(), "Dispensing armor onto a minion ArmorStand must be cancelled");

        org.bukkit.event.block.BlockDispenseArmorEvent dispensePlain =
                new org.bukkit.event.block.BlockDispenseArmorEvent(
                        dispenser, new org.bukkit.inventory.ItemStack(Material.DIAMOND_HELMET), plainStand);
        listener.onBlockDispenseArmor(dispensePlain);
        assertFalse(dispensePlain.isCancelled(), "Dispensing armor onto a normal ArmorStand must remain allowed");

        org.bukkit.event.player.PlayerArmorStandManipulateEvent manipMinion =
                new org.bukkit.event.player.PlayerArmorStandManipulateEvent(
                        player, minionStand,
                        new org.bukkit.inventory.ItemStack(Material.SHIELD),
                        new org.bukkit.inventory.ItemStack(Material.AIR),
                        org.bukkit.inventory.EquipmentSlot.OFF_HAND,
                        org.bukkit.inventory.EquipmentSlot.HAND);
        listener.onArmorStandManipulate(manipMinion);
        assertTrue(manipMinion.isCancelled(), "Direct ArmorStand manipulation on a minion must be cancelled");

        org.bukkit.event.player.PlayerArmorStandManipulateEvent manipPlain =
                new org.bukkit.event.player.PlayerArmorStandManipulateEvent(
                        player, plainStand,
                        new org.bukkit.inventory.ItemStack(Material.SHIELD),
                        new org.bukkit.inventory.ItemStack(Material.AIR),
                        org.bukkit.inventory.EquipmentSlot.OFF_HAND,
                        org.bukkit.inventory.EquipmentSlot.HAND);
        listener.onArmorStandManipulate(manipPlain);
        assertFalse(manipPlain.isCancelled(), "Direct ArmorStand manipulation on a normal ArmorStand must remain allowed");
    }

    private static org.bukkit.entity.ArmorStand proxyArmorStand(String minionId) {
        org.bukkit.persistence.PersistentDataContainer pdc =
                (org.bukkit.persistence.PersistentDataContainer) java.lang.reflect.Proxy.newProxyInstance(
                        org.bukkit.persistence.PersistentDataContainer.class.getClassLoader(),
                        new Class<?>[]{org.bukkit.persistence.PersistentDataContainer.class},
                        (proxy, method, args) -> {
                            if ("get".equals(method.getName()) && args != null && args.length >= 2
                                    && MinionVisual.MINION_ENTITY_KEY.equals(args[0])) {
                                return minionId;
                            }
                            if ("has".equals(method.getName()) && args != null && args.length >= 1
                                    && MinionVisual.MINION_ENTITY_KEY.equals(args[0])) {
                                return minionId != null;
                            }
                            if ("isEmpty".equals(method.getName())) {
                                return minionId == null;
                            }
                            return null;
                        });
        return (org.bukkit.entity.ArmorStand) java.lang.reflect.Proxy.newProxyInstance(
                org.bukkit.entity.ArmorStand.class.getClassLoader(),
                new Class<?>[]{org.bukkit.entity.ArmorStand.class},
                (proxy, method, args) -> {
                    if ("getPersistentDataContainer".equals(method.getName())) {
                        return pdc;
                    }
                    if ("getUniqueId".equals(method.getName())) {
                        return java.util.UUID.randomUUID();
                    }
                    return null;
                });
    }
}
