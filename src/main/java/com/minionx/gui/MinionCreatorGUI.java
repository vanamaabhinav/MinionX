package com.minionx.gui;

import com.minionx.api.MinionArchetype;
import com.minionx.api.MinionDefinition;
import com.minionx.api.MinionRegistry;
import com.minionx.api.MinionSkin;
import com.minionx.api.MinionSkinRegistry;
import com.minionx.api.MinionTier;
import com.minionx.util.ColorUtil;
import com.minionx.util.SkullUtil;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Builds the 54-slot In-Game Minion Creator Studio GUI.
 */
@SuppressWarnings("deprecation")
public class MinionCreatorGUI {

    public static final String TITLE = ColorUtil.color("&8Minion Creator Studio");

    public static void open(Player player, MinionCreatorSession session) {
        if (session == null) {
            session = new MinionCreatorSession("custom_minion");
        }

        MinionCreatorHolder holder = new MinionCreatorHolder(session);
        Inventory inv = Bukkit.createInventory(holder, 54, TITLE);

        ItemStack border = createPane(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) inv.setItem(i, border);

        // ==========================================
        // Row 0: Top Header & Identity Cards
        // ==========================================

        // Slot 2: Minion Identity (ID & Display Name)
        inv.setItem(2, createNamedItem(Material.NAME_TAG, ColorUtil.color("&eMinion Identity"),
                List.of(ColorUtil.color("&7Identifier: &f" + session.getId()),
                        ColorUtil.color("&7Display Name: &f" + session.getDisplayName()),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Unique configuration key and player-visible title."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to rename & configure ID via chat"))));

        // Slot 4: Live Minion Preview & Summary
        inv.setItem(4, createPreviewHead(session));

        // Slot 6: Minion Archetype (MINER, COMBAT, FORAGING, FARMING)
        Material archMat;
        switch (session.getArchetype()) {
            case COMBAT -> archMat = Material.IRON_SWORD;
            case FORAGING -> archMat = Material.IRON_AXE;
            case FARMING -> archMat = Material.DIAMOND_HOE;
            default -> archMat = Material.DIAMOND_PICKAXE;
        }
        inv.setItem(6, createNamedItem(archMat, ColorUtil.color("&6Minion Archetype"),
                List.of(ColorUtil.color("&7Current: &e" + session.getArchetype().name()),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&7- &fMINER: &7Generates & mines blocks in 5x5 area"),
                        ColorUtil.color("&7- &fCOMBAT: &7Spawns & slays mobs (Vanilla/MythicMobs)"),
                        ColorUtil.color("&7- &fFORAGING: &7Plants saplings & chops wood trees"),
                        ColorUtil.color("&7- &fFARMING: &7Tills soil, grows crops & breeds livestock"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to cycle Archetype"))));

        // ==========================================
        // Row 1: Left (Target) | Mid (Drops) | Right (Visuals)
        // ==========================================

        // Slot 10: Target (Block, Mob, Wood, Crop, Animal)
        if (session.getArchetype() == MinionArchetype.MINER) {
            Material targetMat = session.getTargetBlock() != null ? session.getTargetBlock() : Material.COBBLESTONE;
            inv.setItem(10, createNamedItem(targetMat, ColorUtil.color("&aTarget Block (Miner)"),
                    List.of(ColorUtil.color("&7Target Block: &f" + targetMat.name()),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&8Block generated and mined within the minion's zone."),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&aClick with any solid block on cursor to set target"),
                            ColorUtil.color("&eOr click to cycle common ores"))));
        } else if (session.getArchetype() == MinionArchetype.COMBAT) {
            Material mobIcon = resolveMobEggIcon(session.getTargetMob(), Material.SPAWNER);
            inv.setItem(10, createNamedItem(mobIcon, ColorUtil.color("&cTarget Mob (Combat)"),
                    List.of(ColorUtil.color("&7Target Mob: &f" + session.getTargetMob()),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&8Mob spawned and slain for loot and combat XP."),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&aLeft-Click: &fCycle preset mobs"),
                            ColorUtil.color("&dRight-Click: &fEnter Vanilla Mob or MythicMob ID"),
                            ColorUtil.color("&eShift-Click: &fBrowse all Vanilla Mobs"),
                            ColorUtil.color("&bCursor Drop: &fClick with any Spawn Egg"))));
        } else if (session.getArchetype() == MinionArchetype.FORAGING) {
            Material woodMat = session.getTargetBlock() != null ? session.getTargetBlock() : Material.OAK_LOG;
            inv.setItem(10, createNamedItem(woodMat, ColorUtil.color("&2Target Wood (Foraging)"),
                    List.of(ColorUtil.color("&7Wood Log: &f" + woodMat.name()),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&8Tree type harvested and replanted by this minion."),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&aClick with any wood log on cursor to set target"),
                            ColorUtil.color("&eOr click to cycle vanilla log types"))));
        } else {
            if (session.getTargetMob() != null) {
                Material animalIcon = resolveMobEggIcon(session.getTargetMob(), Material.LEAD);
                inv.setItem(10, createNamedItem(animalIcon, ColorUtil.color("&eTarget Animal (Husbandry)"),
                        List.of(ColorUtil.color("&7Animal Mob: &f" + session.getTargetMob()),
                                ColorUtil.color("&7"),
                                ColorUtil.color("&8Livestock managed and harvested by this minion."),
                                ColorUtil.color("&7"),
                                ColorUtil.color("&aLeft-Click: &fCycle farm animals & crops"),
                                ColorUtil.color("&dRight-Click: &fEnter Vanilla Mob ID in chat"),
                                ColorUtil.color("&eShift-Click: &fBrowse all Vanilla Mobs"),
                                ColorUtil.color("&bCursor Drop: &fClick with any Spawn Egg"))));
            } else {
                Material cropMat = session.getTargetBlock() != null ? session.getTargetBlock() : Material.WHEAT;
                inv.setItem(10, createNamedItem(cropMat, ColorUtil.color("&eTarget Crop (Farming)"),
                        List.of(ColorUtil.color("&7Crop / Plant: &f" + cropMat.name()),
                                ColorUtil.color("&7"),
                                ColorUtil.color("&8Crop planted, grown, and harvested by this minion."),
                                ColorUtil.color("&7"),
                                ColorUtil.color("&aClick with crop/seed or Spawn Egg on cursor to set target"),
                                ColorUtil.color("&eShift-Click: &fBrowse all Vanilla Mobs"),
                                ColorUtil.color("&eOr click to cycle crops & animals"))));
            }
        }

        // Slot 12: Exact Primary Drop Item
        ItemStack drop = session.getExactDropItem().clone();
        ItemMeta dMeta = drop.getItemMeta();
        String dropDispName = dMeta != null && dMeta.hasDisplayName() ? dMeta.getDisplayName() : drop.getType().name();
        List<String> dLore = new ArrayList<>();
        dLore.add(ColorUtil.color("&7Primary Drop: &f" + dropDispName));
        dLore.add(ColorUtil.color("&7Amount: &fx" + drop.getAmount()));
        if (dMeta != null && dMeta.hasLore() && dMeta.getLore() != null && !dMeta.getLore().isEmpty()) {
            dLore.add(ColorUtil.color("&7Custom Lore:"));
            for (String l : dMeta.getLore()) {
                dLore.add(ColorUtil.color("  " + l));
            }
        }
        if (dMeta != null && dMeta.hasEnchants()) {
            dLore.add(ColorUtil.color("&7Enchantments: &b" + dMeta.getEnchants().size() + " active"));
        }
        if (drop.getType() == Material.PLAYER_HEAD) {
            String headTex = SkullUtil.extractTexture(drop);
            dLore.add(ColorUtil.color("&7Custom Head: &e" + (headTex != null ? "Textured" : "Steve / Vanilla")));
        }
        dLore.add(ColorUtil.color("&7"));
        dLore.add(ColorUtil.color("&8Guaranteed item produced on every minion harvest cycle."));
        dLore.add(ColorUtil.color("&8Preserves lore, NBT tags, enchants & custom model data."));
        dLore.add(ColorUtil.color("&7"));
        dLore.add(ColorUtil.color("&eClick with ANY custom item on cursor to set"));
        if (dMeta != null) {
            dMeta.setLore(dLore);
            drop.setItemMeta(dMeta);
        }
        inv.setItem(12, drop);

        // Slot 13: Secondary Drop Item (Optional)
        ItemStack secDrop = session.getSecondaryDropItem();
        if (secDrop != null && secDrop.getType() != Material.AIR) {
            ItemStack secClone = secDrop.clone();
            ItemMeta secMeta = secClone.getItemMeta();
            String secName = secMeta != null && secMeta.hasDisplayName() ? secMeta.getDisplayName() : secClone.getType().name();
            int pct = (int) Math.round(session.getSecondaryDropChance() * 100);
            List<String> sLore = new ArrayList<>();
            sLore.add(ColorUtil.color("&7Secondary Drop: &f" + secName));
            sLore.add(ColorUtil.color("&7Drop Chance: &e" + pct + "%"));
            if (secMeta != null && secMeta.hasLore() && secMeta.getLore() != null && !secMeta.getLore().isEmpty()) {
                sLore.add(ColorUtil.color("&7Custom Lore:"));
                for (String l : secMeta.getLore()) {
                    sLore.add(ColorUtil.color("  " + l));
                }
            }
            if (secMeta != null && secMeta.hasEnchants()) {
                sLore.add(ColorUtil.color("&7Enchantments: &b" + secMeta.getEnchants().size() + " active"));
            }
            if (secClone.getType() == Material.PLAYER_HEAD) {
                String headTex = SkullUtil.extractTexture(secClone);
                sLore.add(ColorUtil.color("&7Custom Head: &e" + (headTex != null ? "Textured" : "Steve / Vanilla")));
            }
            sLore.add(ColorUtil.color("&7"));
            sLore.add(ColorUtil.color("&8Bonus drop rolled on each harvest cycle."));
            sLore.add(ColorUtil.color("&7"));
            sLore.add(ColorUtil.color("&aLeft-Click: &fCycle Drop Chance (5%, 10%, 25%, 50%, 100%)"));
            sLore.add(ColorUtil.color("&cRight-Click: &fRemove Secondary Drop"));
            sLore.add(ColorUtil.color("&dClick with item on cursor to replace"));
            if (secMeta != null) {
                secMeta.setLore(sLore);
                secClone.setItemMeta(secMeta);
            }
            inv.setItem(13, secClone);
        } else {
            inv.setItem(13, createNamedItem(Material.GRAY_DYE, ColorUtil.color("&7Secondary Drop &8(None)"),
                    List.of(ColorUtil.color("&7Status: &fDisabled / No secondary drop"),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&8Optional bonus item produced alongside primary drops."),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&eClick with ANY item on cursor to add"),
                            ColorUtil.color("&7Examples: Apples/Saplings for Wood, Seeds for Wheat, Leather for Cow."))));
        }

        // Slot 15: Skull Texture / Head & Skin Display
        int selectedTier = session.getSelectedTier();
        String currentSkull = session.getEffectiveSkullTexture(selectedTier);
        List<String> skullLore = new ArrayList<>();
        skullLore.add(ColorUtil.color("&7Skin Display: &a" + (currentSkull != null ? "✔ Active on Preview" : "Default")));
        if (session.isPerTierMode()) {
            skullLore.add(ColorUtil.color("&bTarget Tier: &eTier " + selectedTier + " &7(" + session.getTierStyles().size() + " styled)"));
        }
        skullLore.add(ColorUtil.color("&7"));
        skullLore.add(ColorUtil.color("&8Head skin rendered on the minion armor stand."));
        skullLore.add(ColorUtil.color("&7"));
        skullLore.add(ColorUtil.color("&aLeft-Click: &fEnter skin name/Base64 in chat"));
        skullLore.add(ColorUtil.color("&eRight-Click: &fCycle preset heads"));
        skullLore.add(ColorUtil.color("&bShift-Click: &fBrowse Skins & Tier Head Families"));
        skullLore.add(ColorUtil.color("&dClick with Player Head on cursor to copy"));
        if (session.isPerTierMode()) {
            skullLore.add(ColorUtil.color("&3[Per-Tier Mode: Setting head specifically for Tier " + selectedTier + "]"));
        }
        String skullTitle = session.isPerTierMode() ? "&bSkull Texture (Tier " + selectedTier + ")" : "&bSkull Texture";
        ItemStack skullSlotItem = SkullUtil.createSkull(currentSkull);
        ItemMeta sSlotMeta = skullSlotItem.getItemMeta();
        if (sSlotMeta != null) {
            sSlotMeta.setDisplayName(ColorUtil.color(skullTitle));
            sSlotMeta.setLore(skullLore);
            skullSlotItem.setItemMeta(sSlotMeta);
        }
        inv.setItem(15, skullSlotItem);

        // Slot 16: Armor & Color
        inv.setItem(16, createArmorItem(session));

        // ==========================================
        // Row 2: Left (Speed) | Mid (XP & Storage) | Right (Tool & Style)
        // ==========================================

        // Slot 19: Action Delay / Speed
        inv.setItem(19, createNamedItem(Material.CLOCK, ColorUtil.color("&eAction Delay (Speed)"),
                List.of(ColorUtil.color("&7Current Delay: &e" + String.format("%.1f", session.getActionDelay()) + "s"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Interval between minion spawn/mine actions in seconds."),
                        ColorUtil.color("&8Lower values make the minion act faster."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&aLeft-Click: &f-1.0s &7(Faster)"),
                        ColorUtil.color("&cRight-Click: &f+1.0s &7(Slower)"),
                        ColorUtil.color("&eShift-Click: &f±0.1s Fine-tune"))));

        // Slot 21: Harvest XP
        inv.setItem(21, createNamedItem(Material.EXPERIENCE_BOTTLE, ColorUtil.color("&aHarvest XP Reward"),
                List.of(ColorUtil.color("&7XP Per Harvest: &a+" + session.getXpPerHarvest() + " XP"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Vanilla experience awarded directly when player collects."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&aLeft-Click: &f+1 XP"),
                        ColorUtil.color("&cRight-Click: &f-1 XP"),
                        ColorUtil.color("&eShift-Left-Click: &f+5 XP"))));

        // Slot 22: Internal Storage Slots
        inv.setItem(22, createNamedItem(Material.CHEST, ColorUtil.color("&6Storage Capacity"),
                List.of(ColorUtil.color("&7Internal Storage: &e" + session.getStorageSlots() + " slots &7(" + (session.getStorageSlots() * 64) + " items)"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Base inventory capacity of this minion without external chests."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&aLeft-Click: &f+1 Slot"),
                        ColorUtil.color("&cRight-Click: &f-1 Slot"),
                        ColorUtil.color("&eShift-Click: &fReset to 1 slot"))));

        // Slot 24: Hand Tool / Weapon
        ItemStack hand = session.getEffectiveHandItem(session.getSelectedTier()).clone();
        ItemMeta hMeta = hand.getItemMeta();
        if (hMeta != null) {
            String handTitle = session.isPerTierMode() ? "&eHand Tool / Weapon (Tier " + session.getSelectedTier() + ")" : "&eHand Tool / Weapon";
            hMeta.setDisplayName(ColorUtil.color(handTitle));
            List<String> lore = new ArrayList<>();
            lore.add(ColorUtil.color("&7Current: &f" + hand.getType().name()));
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&8Weapon or tool held in the minion's right hand."));
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&eClick with ANY tool/weapon on cursor to equip"));
            lore.add(ColorUtil.color("&7Or click with empty hand to cycle weapons/tools"));
            if (session.isPerTierMode()) {
                lore.add(ColorUtil.color("&3[Per-Tier Mode: Setting tool for Tier " + session.getSelectedTier() + "]"));
            }
            hMeta.setLore(lore);
            hand.setItemMeta(hMeta);
        }
        inv.setItem(24, hand);

        // Slot 25: Multi-Tier Style Mode Toggle
        inv.setItem(25, createNamedItem(Material.COMPARATOR, ColorUtil.color("&bMulti-Tier Style Mode"),
                List.of(ColorUtil.color("&7Mode: " + (session.isPerTierMode() ? "&bPer-Tier Overrides" : "&aAll Tiers Identical")),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8When enabled, lets you assign distinct head textures,"),
                        ColorUtil.color("&8armor colors, and tools to each tier individually."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to toggle Multi-Tier Style Mode"))));

        // ==========================================
        // Row 3: Tier Studio & Tier Carousel
        // ==========================================

        // Slot 31: Per-Minion Tier Studio
        inv.setItem(31, createNamedItem(Material.DIAMOND_BLOCK, ColorUtil.color("&bPer-Minion Tier Studio"),
                List.of(ColorUtil.color("&7Minion: &e" + session.getId()),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Open the detailed Tier Editor to configure custom action"),
                        ColorUtil.color("&8delays, storage capacities, and upgrade costs tier-by-tier."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to open Per-Minion Tier Studio"))));

        // Slot 33: Selected Tier Carousel
        inv.setItem(33, createNamedItem(Material.ANVIL,
                ColorUtil.color("&bTier Carousel: &eTier " + com.minionx.api.MinionTier.toRoman(session.getSelectedTier()) + " &7(" + session.getSelectedTier() + "/" + session.getMaxTier() + ")"),
                List.of(ColorUtil.color("&7Target Tier: &eTier " + session.getSelectedTier()),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Selects which tier is affected when editing Head Skin,"),
                        ColorUtil.color("&8Armor, and Hand Tool in Per-Tier Mode."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&aLeft-Click: &fNext Tier (+1)"),
                        ColorUtil.color("&cRight-Click: &fPrevious Tier (-1)"))));

        // Slot 34: Max Tier Cap
        inv.setItem(34, com.minionx.util.ServerCompatibilityUtil.createCleanDisplayItem(
                Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, ColorUtil.color("&6Max Tier Cap"),
                List.of(ColorUtil.color("&7Maximum Tier: &eTier " + com.minionx.api.MinionTier.toRoman(session.getMaxTier()) + " &7(" + session.getMaxTier() + ")"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Sets the highest attainable tier for this minion."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&aLeft-Click: &f+1 Max Tier"),
                        ColorUtil.color("&cRight-Click: &f-1 Max Tier"),
                        ColorUtil.color("&7Allows this minion to cap at Tier 5, 7, 10, 11, 12, etc."))));

        // ==========================================
        // Row 5: Navigation, Template Reset & Deployment
        // ==========================================

        // Slot 45: Universal Back Button
        inv.setItem(45, createNamedItem(Material.ARROW, ColorUtil.color("&e« Back to Operator Hub"),
                List.of(ColorUtil.color("&7Return to the main Operator Hub menu."),
                        ColorUtil.color("&8Unsaved studio changes will remain active in this session."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to Return"))));

        // Slot 48: Reset Template
        inv.setItem(48, createNamedItem(Material.REDSTONE, ColorUtil.color("&cReset Template"),
                List.of(ColorUtil.color("&7Reset all studio settings back to default values."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Clears custom drops, tier overrides, and tuned stats."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&cClick to Reset Template"))));

        // Slot 49: Save & Deploy (Tier I)
        inv.setItem(49, createNamedItem(Material.EMERALD_BLOCK, ColorUtil.color("&aSave & Deploy (Tier I)"),
                List.of(ColorUtil.color("&7Saves definition to minions.yml, registers"),
                        ColorUtil.color("&7into registry, and gives you a Tier I item!"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&aClick to Save & Deploy Tier I"))));

        // Slot 50: Deploy Maxed
        int maxT = session.getMaxTier();
        inv.setItem(50, createNamedItem(Material.NETHER_STAR, ColorUtil.color("&bDeploy Maxed &7(Tier " + com.minionx.api.MinionTier.toRoman(maxT) + ")"),
                List.of(ColorUtil.color("&7Saves and gives you a maxed Tier " + com.minionx.api.MinionTier.toRoman(maxT)),
                        ColorUtil.color("&7minion item for immediate testing."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&bClick to Deploy Max Tier"))));

        // Slot 53: Studio Guide & Shortcuts
        inv.setItem(53, createNamedItem(Material.BOOK, ColorUtil.color("&6Studio Guide & Shortcuts"),
                List.of(ColorUtil.color("&eQuick Controls:"),
                        ColorUtil.color("&7• Drag & drop items from cursor to equip"),
                        ColorUtil.color("&7• Shift-click to fine-tune delay & XP values"),
                        ColorUtil.color("&7• Toggle Multi-Tier Mode to customize each tier"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to print complete shortcut guide in chat"))));

        player.openInventory(inv);
    }

    private static ItemStack createPreviewHead(MinionCreatorSession session) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta != null) {
            String texture = session.getEffectiveSkullTexture(session.getSelectedTier());
            if (texture != null && !texture.isEmpty()) {
                SkullUtil.applySkin(meta, texture);
            }
            meta.setDisplayName(ColorUtil.color(session.getDisplayName()));

            String targetDesc;
            if (session.getArchetype() == MinionArchetype.COMBAT) {
                targetDesc = session.getTargetMob();
            } else if (session.getArchetype() == MinionArchetype.FARMING && session.getTargetMob() != null) {
                targetDesc = session.getTargetMob() + " (Animal)";
            } else {
                targetDesc = session.getTargetBlock() != null ? session.getTargetBlock().name() : "None";
            }

            ItemStack drop = session.getExactDropItem();
            String dropName = drop != null && drop.hasItemMeta() && drop.getItemMeta().hasDisplayName()
                    ? drop.getItemMeta().getDisplayName()
                    : (drop != null ? drop.getType().name() : "None");

            ItemStack secDrop = session.getSecondaryDropItem();
            String secDesc = secDrop != null
                    ? secDrop.getType().name() + " (" + (int) Math.round(session.getSecondaryDropChance() * 100) + "%)"
                    : "None";

            meta.setLore(List.of(
                    ColorUtil.color("&7Archetype: &e" + session.getArchetype().name()),
                    ColorUtil.color("&7Target: &e" + targetDesc),
                    ColorUtil.color("&7Exact Drop: &e" + dropName + " &7(x" + (drop != null ? drop.getAmount() : 1) + ")"),
                    ColorUtil.color("&7Secondary Drop: &e" + secDesc),
                    ColorUtil.color("&7Harvest XP: &a+" + session.getXpPerHarvest() + " XP"),
                    ColorUtil.color("&7Action Delay: &e" + String.format("%.1f", session.getActionDelay()) + "s"),
                    ColorUtil.color("&7Storage: &e" + session.getStorageSlots() + " slots (" + (session.getStorageSlots() * 64) + " items)"),
                    ColorUtil.color("&7Style Mode: &b" + (session.isPerTierMode() ? "Per-Tier (Tier " + session.getSelectedTier() + ")" : "All Tiers Identical")),
                    ColorUtil.color("&7Ideal Layout: &aAuto-Generated from Archetype & Target")
            ));
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack createArmorItem(MinionCreatorSession session) {
        int tier = session.getSelectedTier();
        Material curMat = session.getEffectiveArmorMaterial(tier);
        Color curCol = session.getEffectiveArmorColor(tier);

        ItemStack armor = new ItemStack(curMat);
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.color("&7Material: &e" + curMat.name()));
        if (armor.getItemMeta() instanceof LeatherArmorMeta lMeta) {
            lMeta.setColor(curCol);
            lMeta.setDisplayName(ColorUtil.color(session.isPerTierMode() ? "&dArmor & Color (Tier " + tier + ")" : "&dArmor & Color"));
            lore.add(ColorUtil.color("&7Color: &cR:" + curCol.getRed() + " &aG:" + curCol.getGreen() + " &bB:" + curCol.getBlue()));
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&aLeft-Click: &fCycle Armor (Leather / Iron / Diamond / Netherite)"));
            lore.add(ColorUtil.color("&eRight-Click: &fCycle Color Palette"));
            lore.add(ColorUtil.color("&dClick with Leather Chestplate or Dye on cursor to apply exact color!"));
            if (session.isPerTierMode()) {
                lore.add(ColorUtil.color("&3[Per-Tier Mode: Editing armor for Tier " + tier + "]"));
            }
            lMeta.setLore(lore);
            armor.setItemMeta(lMeta);
        } else {
            ItemMeta meta = armor.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ColorUtil.color(session.isPerTierMode() ? "&dArmor Material (Tier " + tier + ")" : "&dArmor Material"));
                lore.add(ColorUtil.color("&7"));
                lore.add(ColorUtil.color("&aLeft-Click: &fCycle Armor (Leather / Iron / Diamond / Netherite)"));
                if (session.isPerTierMode()) {
                    lore.add(ColorUtil.color("&3[Per-Tier Mode: Editing armor for Tier " + tier + "]"));
                }
                meta.setLore(lore);
                armor.setItemMeta(meta);
            }
        }
        return armor;
    }

    private static ItemStack createPane(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            item.setItemMeta(meta);
        }
        return item;
    }

    public static final int MOBS_PER_PAGE = 45;

    /**
     * Inventory holder tracking active Vanilla Mob Browser state and page index.
     */
    public static class MobBrowserHolder implements org.bukkit.inventory.InventoryHolder {
        private final MinionCreatorSession session;
        private final int page;

        public MobBrowserHolder(MinionCreatorSession session, int page) {
            this.session = session;
            this.page = Math.max(0, page);
        }

        public MinionCreatorSession getSession() {
            return session;
        }

        public int getPage() {
            return page;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    /**
     * Returns all farmable, living vanilla entity types sorted alphabetically for the Studio browser.
     */
    public static List<org.bukkit.entity.EntityType> getBrowseableVanillaMobs() {
        List<org.bukkit.entity.EntityType> mobs = new ArrayList<>();
        for (org.bukkit.entity.EntityType type : org.bukkit.entity.EntityType.values()) {
            if (MinionCreatorListener.isAllowedMobTarget(type)) {
                mobs.add(type);
            }
        }
        mobs.sort(java.util.Comparator.comparing(Enum::name));
        return mobs;
    }

    /**
     * Opens a paginated browser displaying every supported vanilla mob without requiring Spawn Eggs.
     */
    public static void openMobBrowser(Player player, MinionCreatorSession session, int page) {
        if (session == null) {
            return;
        }
        List<org.bukkit.entity.EntityType> mobs = getBrowseableVanillaMobs();
        int totalPages = Math.max(1, (int) Math.ceil(mobs.size() / (double) MOBS_PER_PAGE));
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));

        MobBrowserHolder holder = new MobBrowserHolder(session, clampedPage);
        Inventory inv = Bukkit.createInventory(holder, 54,
                ColorUtil.color("&8Select Vanilla Mob (" + (clampedPage + 1) + "/" + totalPages + ")"));

        ItemStack border = createPane(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, border);
        }

        int start = clampedPage * MOBS_PER_PAGE;
        int end = Math.min(mobs.size(), start + MOBS_PER_PAGE);
        for (int i = start; i < end; i++) {
            org.bukkit.entity.EntityType type = mobs.get(i);
            Material icon = resolveMobEggIcon(type.name(), Material.SPAWNER);
            boolean selected = type.name().equalsIgnoreCase(session.getTargetMob());
            List<String> lore = new ArrayList<>();
            lore.add(ColorUtil.color("&7Entity ID: &f" + type.name()));
            if (selected) {
                lore.add(ColorUtil.color("&a✔ Currently Selected"));
            }
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&eClick to set as minion target"));
            inv.setItem(i - start, createNamedItem(icon,
                    ColorUtil.color((selected ? "&a" : "&e") + formatEntityDisplay(type.name())), lore));
        }

        inv.setItem(45, createNamedItem(Material.ARROW, ColorUtil.color("&e« Back to Minion Studio"),
                List.of(ColorUtil.color("&7Return without changing mob."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to Return"))));

        if (clampedPage > 0) {
            inv.setItem(48, createNamedItem(Material.ARROW, ColorUtil.color("&e« Previous Page"),
                    List.of(ColorUtil.color("&7Go to page " + clampedPage + " of " + totalPages))));
        }

        inv.setItem(49, createNamedItem(Material.BOOK,
                ColorUtil.color("&bVanilla Mob Browser &7(" + (clampedPage + 1) + "/" + totalPages + ")"),
                List.of(ColorUtil.color("&7Available Mobs: &e" + mobs.size()),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Click any mob to assign it and auto-fill default loot."))));

        if (clampedPage + 1 < totalPages) {
            inv.setItem(50, createNamedItem(Material.ARROW, ColorUtil.color("&eNext Page »"),
                    List.of(ColorUtil.color("&7Go to page " + (clampedPage + 2) + " of " + totalPages))));
        }

        player.openInventory(inv);
    }

    private static String formatEntityDisplay(String name) {
        String[] parts = name.toLowerCase(java.util.Locale.ROOT).split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty()) {
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(" ");
            }
        }
        return sb.toString().trim();
    }

    /**
     * Resolves the matching vanilla Spawn Egg icon for a mob target, falling back cleanly
     * for MythicMob IDs or entities without spawn eggs.
     */
    public static Material resolveMobEggIcon(String targetMob, Material fallback) {
        if (targetMob == null || targetMob.trim().isEmpty()) {
            return fallback;
        }
        String normalized = targetMob.trim().toUpperCase(java.util.Locale.ROOT);
        if ("MUSHROOM_COW".equals(normalized) || "MOOSHROOM".equals(normalized)) {
            Material mat = Material.matchMaterial("MOOSHROOM_SPAWN_EGG");
            if (mat != null && mat.isItem()) return mat;
        } else if ("SNOWMAN".equals(normalized) || "SNOW_GOLEM".equals(normalized)) {
            Material mat = Material.matchMaterial("SNOW_GOLEM_SPAWN_EGG");
            if (mat != null && mat.isItem()) return mat;
        }
        Material egg = Material.matchMaterial(normalized + "_SPAWN_EGG");
        if (egg != null && egg.isItem()) {
            return egg;
        }
        return fallback;
    }

    public static final int HEADS_PER_PAGE = 45;
    public static final String SKIN_CATEGORY_COSMETIC = "__COSMETIC_SKINS__";

    /**
     * Inventory holder tracking grouped Head & Skin Browser navigation in Minion Studio.
     */
    public static class HeadBrowserHolder implements org.bukkit.inventory.InventoryHolder {
        private final MinionCreatorSession session;
        private final String category;
        private final int page;

        public HeadBrowserHolder(MinionCreatorSession session, String category, int page) {
            this.session = session;
            this.category = category;
            this.page = Math.max(0, page);
        }

        public MinionCreatorSession getSession() {
            return session;
        }

        public String getCategory() {
            return category;
        }

        public int getPage() {
            return page;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    /**
     * Returns built-in minion family IDs sorted alphabetically for grouped head selection.
     */
    public static List<MinionDefinition> getBrowseableHeadFamilies() {
        List<MinionDefinition> families = new ArrayList<>();
        for (MinionDefinition def : MinionRegistry.getAll()) {
            if (!MinionRegistry.isCustom(def.getId()) && def.getDefaultSkullTexture() != null) {
                families.add(def);
            }
        }
        families.sort(Comparator.comparing(MinionDefinition::getId));
        return families;
    }

    /**
     * Opens the grouped Head & Skin Display Browser in Minion Creator Studio.
     * Categories organize all tier skins per family (e.g., all Cobblestone tiers in one section)
     * plus a dedicated Cosmetic Skins section from skins.yml.
     */
    public static void openHeadBrowser(Player player, MinionCreatorSession session, String category, int page) {
        if (session == null) {
            return;
        }
        if (SKIN_CATEGORY_COSMETIC.equals(category)) {
            openCosmeticSkinsBrowser(player, session, page);
            return;
        }
        if (category != null && !category.isBlank()) {
            MinionDefinition fam = MinionRegistry.get(category);
            if (fam != null) {
                openFamilyHeadsBrowser(player, session, fam);
                return;
            }
        }

        List<MinionDefinition> families = getBrowseableHeadFamilies();
        int itemsPerPage = HEADS_PER_PAGE - 1; // Slot 0 reserved for Cosmetic Skins section on page 0
        int totalPages = Math.max(1, (int) Math.ceil(families.size() / (double) itemsPerPage));
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));

        HeadBrowserHolder holder = new HeadBrowserHolder(session, null, clampedPage);
        Inventory inv = Bukkit.createInventory(holder, 54,
                ColorUtil.color("&8Skin & Head Families (" + (clampedPage + 1) + "/" + totalPages + ")"));

        ItemStack border = createPane(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, border);
        }

        int slot = 0;
        if (clampedPage == 0) {
            List<MinionSkin> cosmeticSkins = new ArrayList<>(MinionSkinRegistry.getAll());
            String previewTex = !cosmeticSkins.isEmpty() ? cosmeticSkins.get(0).getSkullTexture() : session.getSkullTexture();
            inv.setItem(slot++, createSkullButton(previewTex,
                    ColorUtil.color("&d✦ Cosmetic Skins &8(" + cosmeticSkins.size() + " skins)"),
                    List.of(ColorUtil.color("&7Browse all themed cosmetic skins from &fskins.yml&7."),
                            ColorUtil.color("&7Includes matching armor colors and hand tools."),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&eClick to open Cosmetic Skins section"))));
        }

        int start = clampedPage * itemsPerPage;
        int end = Math.min(families.size(), start + (clampedPage == 0 ? itemsPerPage : HEADS_PER_PAGE));
        for (int i = start; i < end && slot < HEADS_PER_PAGE; i++) {
            MinionDefinition fam = families.get(i);
            int tierCount = Math.max(1, countDistinctTierHeads(fam));
            String famName = fam.getDisplayName().replaceAll("(?i)[§&][0-9A-FK-ORX]", "");
            inv.setItem(slot++, createSkullButton(fam.getSkullTexture(1),
                    ColorUtil.color("&a" + famName + " Skins &8(" + tierCount + " Tiers)"),
                    List.of(ColorUtil.color("&7All &e" + tierCount + " &7tier heads for &f" + famName + "&7 in one section."),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&aLeft-Click: &fBrowse Tier I–" + MinionTier.toRoman(fam.getMaxTier()) + " heads"),
                            ColorUtil.color("&bShift-Click: &fCopy ALL Tier Skins at once!"))));
        }

        inv.setItem(45, createNamedItem(Material.ARROW, ColorUtil.color("&e« Back to Minion Studio"),
                List.of(ColorUtil.color("&7Return without changing head skin."))));
        if (clampedPage > 0) {
            inv.setItem(48, createNamedItem(Material.ARROW, ColorUtil.color("&e« Previous Page"),
                    List.of(ColorUtil.color("&7Go to page " + clampedPage + " of " + totalPages))));
        }
        inv.setItem(49, createNamedItem(Material.BOOK,
                ColorUtil.color("&bSkin & Head Display Browser"),
                List.of(ColorUtil.color("&7Each minion family groups all its tier"),
                        ColorUtil.color("&7heads cleanly into a single section."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eShift-Click any family to copy all tiers!"))));
        if (clampedPage + 1 < totalPages) {
            inv.setItem(50, createNamedItem(Material.ARROW, ColorUtil.color("&eNext Page »"),
                    List.of(ColorUtil.color("&7Go to page " + (clampedPage + 2) + " of " + totalPages))));
        }

        player.openInventory(inv);
    }

    private static void openFamilyHeadsBrowser(Player player, MinionCreatorSession session, MinionDefinition family) {
        String famName = family.getDisplayName().replaceAll("(?i)[§&][0-9A-FK-ORX]", "");
        HeadBrowserHolder holder = new HeadBrowserHolder(session, family.getId(), 0);
        Inventory inv = Bukkit.createInventory(holder, 54,
                ColorUtil.color("&8" + famName + " Heads Section"));

        ItemStack border = createPane(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, border);
        }

        int maxT = Math.min(HEADS_PER_PAGE, Math.max(1, family.getMaxTier()));
        for (int t = 1; t <= maxT; t++) {
            String tex = family.getSkullTexture(t);
            String targetNote = session.isPerTierMode()
                    ? "for Tier " + session.getSelectedTier()
                    : "for All Tiers (base skin)";
            inv.setItem(t - 1, createSkullButton(tex,
                    ColorUtil.color("&e" + famName + " &7— &bTier " + MinionTier.toRoman(t)),
                    List.of(ColorUtil.color("&7Tier Number: &e" + t),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&aLeft-Click: &fApply head " + targetNote),
                            ColorUtil.color("&bShift-Click: &fCopy ALL " + famName + " Tier Skins!"))));
        }

        inv.setItem(45, createNamedItem(Material.ARROW, ColorUtil.color("&e« Back to Categories"),
                List.of(ColorUtil.color("&7Return to skin & head sections."))));
        inv.setItem(49, createNamedItem(Material.BOOK,
                ColorUtil.color("&b" + famName + " Section &8(" + maxT + " Tiers)"),
                List.of(ColorUtil.color("&7All " + famName + " tier heads appear together here."))));
        inv.setItem(50, createNamedItem(Material.NETHER_STAR,
                ColorUtil.color("&a&l[✦] Copy All " + famName + " Tier Skins"),
                List.of(ColorUtil.color("&7Enables &bPer-Tier Style Mode &7and copies"),
                        ColorUtil.color("&7every Tier I–" + MinionTier.toRoman(maxT) + " head from &f" + famName + "&7"),
                        ColorUtil.color("&7directly into your minion!"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&aClick to apply full Tier progression"))));

        player.openInventory(inv);
    }

    private static void openCosmeticSkinsBrowser(Player player, MinionCreatorSession session, int page) {
        List<MinionSkin> skins = new ArrayList<>(MinionSkinRegistry.getAll());
        skins.sort(Comparator.comparing(MinionSkin::getId));
        int totalPages = Math.max(1, (int) Math.ceil(skins.size() / (double) HEADS_PER_PAGE));
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));

        HeadBrowserHolder holder = new HeadBrowserHolder(session, SKIN_CATEGORY_COSMETIC, clampedPage);
        Inventory inv = Bukkit.createInventory(holder, 54,
                ColorUtil.color("&8Cosmetic Skins (" + (clampedPage + 1) + "/" + totalPages + ")"));

        ItemStack border = createPane(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, border);
        }

        int start = clampedPage * HEADS_PER_PAGE;
        int end = Math.min(skins.size(), start + HEADS_PER_PAGE);
        for (int i = start; i < end; i++) {
            MinionSkin skin = skins.get(i);
            List<String> lore = new ArrayList<>();
            lore.add(ColorUtil.color("&7ID: &f" + skin.getId()));
            if (skin.hasArmorMaterial()) {
                lore.add(ColorUtil.color("&7Armor: &e" + skin.getArmorMaterial().name()));
            }
            if (skin.hasHandItem()) {
                lore.add(ColorUtil.color("&7Tool: &e" + skin.getHandItem().getType().name()));
            }
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&aLeft-Click: &fCopy head skin only"));
            lore.add(ColorUtil.color("&bShift-Click: &fCopy full look (Head + Armor + Tool)"));
            inv.setItem(i - start, createSkullButton(skin.getSkullTexture(),
                    ColorUtil.color(skin.getDisplayName()), lore));
        }

        inv.setItem(45, createNamedItem(Material.ARROW, ColorUtil.color("&e« Back to Categories"),
                List.of(ColorUtil.color("&7Return to skin & head sections."))));
        if (clampedPage > 0) {
            inv.setItem(48, createNamedItem(Material.ARROW, ColorUtil.color("&e« Previous Page"),
                    List.of(ColorUtil.color("&7Go to page " + clampedPage + " of " + totalPages))));
        }
        inv.setItem(49, createNamedItem(Material.BOOK,
                ColorUtil.color("&dCosmetic Skins &7(" + (clampedPage + 1) + "/" + totalPages + ")"),
                List.of(ColorUtil.color("&7Total Skins: &e" + skins.size()))));
        if (clampedPage + 1 < totalPages) {
            inv.setItem(50, createNamedItem(Material.ARROW, ColorUtil.color("&eNext Page »"),
                    List.of(ColorUtil.color("&7Go to page " + (clampedPage + 2) + " of " + totalPages))));
        }

        player.openInventory(inv);
    }

    private static int countDistinctTierHeads(MinionDefinition fam) {
        Map<Integer, MinionDefinition.TierStyle> styles = fam.getTierStyles();
        if (styles == null || styles.isEmpty()) {
            return fam.getMaxTier();
        }
        int count = 0;
        for (int t = 1; t <= fam.getMaxTier(); t++) {
            if (fam.getSkullTexture(t) != null) {
                count++;
            }
        }
        return count;
    }

    private static ItemStack createSkullButton(String texture, String name, List<String> lore) {
        ItemStack skull = SkullUtil.createSkull(texture);
        ItemMeta meta = skull.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null) {
                meta.setLore(lore);
            }
            meta.addItemFlags(ItemFlag.HIDE_ITEM_SPECIFICS, ItemFlag.HIDE_ATTRIBUTES);
            skull.setItemMeta(meta);
        }
        return skull;
    }

    private static ItemStack createNamedItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null) {
                meta.setLore(lore);
            }
            meta.addItemFlags(ItemFlag.HIDE_ITEM_SPECIFICS, ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }
}
