package com.minionx.gui;

import com.minionx.MinionX;
import com.minionx.api.CustomFuel;
import com.minionx.api.CustomUpgrade;
import com.minionx.api.MinionDefinition;
import com.minionx.api.MinionTier;
import com.minionx.core.Minion;
import com.minionx.util.ColorUtil;
import com.minionx.util.SkullUtil;
import com.minionx.util.UpgradeCostHelper;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the authentic 54-slot Hypixel-style Minion chest interface.
 * Faithfully formatted with exact Hypixel layout and stained glass pane color codes:
 * - Top Row: Ideal Layout (Torch), Minion Head (Status), Next Tier (Gold Ingot)
 * - Left Modifiers: Green Pane (Skin), Orange Pane (Fuel), Yellow Pane (Shipping), Blue Panes (Upgrades)
 * - Middle-Right Storage Grid: 15 slots (21-25, 30-34, 39-43) with Red Panes for locked slots
 * - Bottom Row: Chest (Collect All), Diamond (Quick-Upgrade), Bedrock (Pickup Minion)
 * - Borders: Sleek Black Stained Glass Panes
 */
@SuppressWarnings("deprecation")
public class MinionGUI {

    /**
     * Creates and opens the Minion GUI for the player.
     */
    public static void open(Player player, Minion minion) {
        // Formatted Minion title without duplicate "Minion" word
        String title = ColorUtil.formatMinionTitle(minion.getDisplayName()) + " " + MinionTier.toRoman(minion.getTier());
        Inventory inv = Bukkit.createInventory(new MinionHolder(minion), 54, title);

        // Fillers: Sleek Black Stained Glass Pane
        ItemStack filler = createPane(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, filler);
        }

        inv.setItem(MinionGUIConfig.getIdealLayoutSlot(), createIdealLayoutItem(minion));
        inv.setItem(MinionGUIConfig.getHeadSlot(), createHeadItem(minion));
        inv.setItem(MinionGUIConfig.getNextTierSlot(), createNextTierInfoItem(minion, player));

        // Left Column: Modifiers & Automation (Colored Panes or Background Panes if Disabled)
        // Slot 10: Minion Skin
        int skinSlot = MinionGUIConfig.getSkinSlot();
        if (com.minionx.util.FeatureToggle.isSkinsEnabled()) {
            if (minion.hasSkin()) {
                inv.setItem(skinSlot, createActiveSkinItem(minion.getSkin()));
            } else {
                inv.setItem(skinSlot, createEmptySkinPane());
            }
        } else {
            inv.setItem(skinSlot, createPane(Material.BLACK_STAINED_GLASS_PANE, " "));
        }

        // Slot 19: Fuel
        int fuelSlot = MinionGUIConfig.getFuelSlot();
        if (com.minionx.util.FeatureToggle.isFuelsEnabled()) {
            if (minion.isFuelActive()) {
                inv.setItem(fuelSlot, createActiveFuelItem(minion));
            } else {
                inv.setItem(fuelSlot, createEmptyFuelPane());
            }
        } else {
            inv.setItem(fuelSlot, createPane(Material.BLACK_STAINED_GLASS_PANE, " "));
        }

        // Slot 28: Automated Shipping
        int shippingSlot = MinionGUIConfig.getAutomatedShippingSlot();
        if (com.minionx.util.FeatureToggle.isShippingEnabled()) {
            if (minion.getShippingId() != null) {
                inv.setItem(shippingSlot, createActiveShippingItem(minion));
            } else {
                inv.setItem(shippingSlot, createShippingPane());
            }
        } else {
            inv.setItem(shippingSlot, createPane(Material.BLACK_STAINED_GLASS_PANE, " "));
        }

        // Slots 37 & 46: Minion Upgrades
        int upg1Slot = MinionGUIConfig.getUpgrade1Slot();
        int upg2Slot = MinionGUIConfig.getUpgrade2Slot();
        if (com.minionx.util.FeatureToggle.isUpgradesEnabled()) {
            inv.setItem(upg1Slot, createUpgradeSlotItem(minion.getCustomUpgrade1(), 1));
            inv.setItem(upg2Slot, createUpgradeSlotItem(minion.getCustomUpgrade2(), 2));
        } else {
            inv.setItem(upg1Slot, createPane(Material.BLACK_STAINED_GLASS_PANE, " "));
            inv.setItem(upg2Slot, createPane(Material.BLACK_STAINED_GLASS_PANE, " "));
        }

        // Middle Grid: Storage (Slots 21-25, 30-34, 39-43)
        int[] storageSlots = MinionGUIConfig.getStorageSlots();
        int unlockedSlots = minion.getStorageSlots();
        List<ItemStack> items = minion.getInventory();

        for (int i = 0; i < storageSlots.length; i++) {
            int slot = storageSlots[i];
            if (i < unlockedSlots) {
                if (i < items.size() && items.get(i) != null) {
                    inv.setItem(slot, items.get(i).clone());
                } else {
                    inv.setItem(slot, new ItemStack(Material.AIR)); // Empty unlocked storage slot
                }
            } else {
                inv.setItem(slot, createLockedStoragePane(minion, i));
            }
        }

        // Bottom Row: Quick Actions
        inv.setItem(MinionGUIConfig.getCollectAllSlot(), createCollectAllItem(minion));
        inv.setItem(MinionGUIConfig.getUpgradeTierSlot(), createQuickUpgradeItem(minion, player));
        inv.setItem(MinionGUIConfig.getPickupSlot(), createPickupItem());

        player.openInventory(inv);
    }

    private static ItemStack createIdealLayoutItem(Minion minion) {
        int r = minion != null ? minion.getWorkingRadius() : 2;
        int dim = (r * 2) + 1;
        int blocks = (dim * dim) - 1;
        int expanders = minion != null ? minion.getAreaExpansion() : 0;
        int maxRadius = com.minionx.util.FeatureToggle.getMaxWorkingRadius();
        int maxExpanders = Math.max(0, maxRadius - 2);
        int maxDim = (maxRadius * 2) + 1;

        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.color("&7Optimal Working Area: &a" + dim + "x" + dim + " &7(" + blocks + " blocks)"));
        lore.add(ColorUtil.color("&7Current Radius: &f" + r + " blocks"));
        lore.add(ColorUtil.color("&7Equipped Expanders: &e" + expanders + "/" + maxExpanders));
        lore.addAll(MinionLayoutGUI.getShortStructureLore(minion));
        if (expanders < maxExpanders) {
            lore.add(ColorUtil.color("&8• &7Equip &aMinion Expander &7for &a+" + (dim + 2) + "x" + (dim + 2)));
        } else {
            lore.add(ColorUtil.color("&8• &bMaximized Working Area (" + maxDim + "x" + maxDim + ")!"));
            lore.add(ColorUtil.color("&8• &7Only up to " + maxDim + "x" + maxDim + " (Radius " + maxRadius + ") is valid."));
        }
        lore.add(ColorUtil.color("&7"));
        lore.add(ColorUtil.color("&eClick to open visual Blueprint!"));

        return createNamedItem(Material.REDSTONE_TORCH, ColorUtil.color("&aIdeal Layout: &e" + dim + "x" + dim), lore);
    }

    private static ItemStack createHeadItem(Minion minion) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta != null) {
            String texture = null;
            MinionDefinition def = minion.getDefinition();
            if (def != null) {
                texture = def.getSkullTexture(minion.getTier());
            } else if (minion.getType() != null) {
                texture = minion.getType().getSkullTexture();
            }

            if (texture != null && !texture.isEmpty()) {
                SkullUtil.applySkin(meta, texture);
            }

            meta.setDisplayName(ColorUtil.color("&a" + ColorUtil.formatMinionTitle(minion.getDisplayName()) + " " + MinionTier.toRoman(minion.getTier())));

            FileConfiguration config = MinionX.getInstance() != null ? MinionX.getInstance().getConfig() : null;
            List<String> configuredLore = config != null ? config.getStringList("gui.head-lore") : null;

            List<String> lore = new ArrayList<>();
            if (configuredLore != null && !configuredLore.isEmpty()) {
                for (String line : configuredLore) {
                    lore.add(ColorUtil.color(line
                            .replace("%tier%", String.valueOf(minion.getTier()))
                            .replace("%tier_roman%", MinionTier.toRoman(minion.getTier()))
                            .replace("%minion_tier%", String.valueOf(minion.getTier()))
                            .replace("%minion_tier_roman%", MinionTier.toRoman(minion.getTier()))
                            .replace("%delay%", String.format("%.1f", minion.getEffectiveActionDelay()))
                            .replace("%harvested%", String.valueOf(minion.getTotalHarvested()))
                            .replace("%stored%", String.valueOf(minion.getTotalStoredCount()))
                            .replace("%capacity%", String.valueOf(minion.getMaxCapacity()))
                            .replace("%status%", minion.getState().getDisplayStatus())));
                }
            } else {
                lore.add(ColorUtil.color("&7Current Tier: &e" + MinionTier.toRoman(minion.getTier())));
                lore.add(ColorUtil.color("&7Time Between Actions: &a" + String.format("%.1f", minion.getEffectiveActionDelay()) + "s"));
                lore.add(ColorUtil.color("&7Max Storage: &e" + minion.getMaxCapacity() + " items &7(" + minion.getStorageSlots() + " slots)"));
                lore.add(ColorUtil.color("&7Total Harvested: &e" + minion.getTotalHarvested()));
                lore.add(ColorUtil.color("&7Items Stored: &f" + minion.getTotalStoredCount() + " &7/ &e" + minion.getMaxCapacity()));
                lore.add(ColorUtil.color("&7Status: " + minion.getState().getDisplayStatus()));
            }

            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack createNextTierInfoItem(Minion minion, Player player) {
        int currentTier = minion.getTier();
        if (currentTier >= minion.getMaxTier()) {
            return createNamedItem(Material.BEDROCK, ColorUtil.color("&cMax Tier Reached"),
                    List.of(ColorUtil.color("&7This minion has attained its"),
                            ColorUtil.color("&7highest possible tier (" + MinionTier.toRoman(currentTier) + ")!")));
        }

        int nextTier = currentTier + 1;
        MinionDefinition def = minion.getDefinition();
        double curDelay = minion.getBaseActionDelay();
        double nextDelay = def != null ? def.getActionDelay(nextTier) : MinionTier.getActionDelay(nextTier);
        int curCap = minion.getMaxCapacity();
        int nextCap = def != null ? def.getMaxCapacity(nextTier) : MinionTier.getMaxCapacity(nextTier);

        List<UpgradeCostHelper.Requirement> reqs = UpgradeCostHelper.getRequirements(minion);
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.color("&7Action Delay: &f" + String.format("%.1f", curDelay) + "s &8-> &a" + String.format("%.1f", nextDelay) + "s"));
        lore.add(ColorUtil.color("&7Storage: &f" + curCap + " &8-> &a" + nextCap));
        lore.add(ColorUtil.color("&7"));
        lore.add(ColorUtil.color("&7Crafting Requirements:"));
        for (UpgradeCostHelper.Requirement r : reqs) {
            int have = player != null ? UpgradeCostHelper.countMatchingItems(player, r) : 0;
            boolean met = have >= r.getRequiredAmount();
            String icon = met ? "&a✔" : "&c✖";
            String color = met ? "&a" : "&c";
            lore.add(ColorUtil.color(" &7• " + color + r.getRequiredAmount() + "x " + r.getDisplayName()
                    + (player != null ? " &7(Have: " + color + Math.min(have, r.getRequiredAmount()) + "&7/" + r.getRequiredAmount() + ") " + icon : "")));
        }
        if (UpgradeCostHelper.exceedsPlayerInventory(reqs)) {
            int totalSlots = UpgradeCostHelper.getTotalRequiredSlots(reqs);
            lore.add(ColorUtil.color("&c⚠ Exceeds 36-slot inventory (" + totalSlots + "/36 slots)!"));
        }
        lore.add(ColorUtil.color("&7"));
        lore.add(ColorUtil.color("&eClick or use Quick-Upgrade below to upgrade!"));

        return createNamedItem(Material.GOLD_INGOT, ColorUtil.color("&aNext Tier: &eTier " + MinionTier.toRoman(nextTier)), lore);
    }

    private static ItemStack createEmptySkinPane() {
        return createNamedItem(Material.LIME_STAINED_GLASS_PANE, ColorUtil.color("&aMinion Skin"),
                List.of(ColorUtil.color("&7A cosmetic slot where you can equip"),
                        ColorUtil.color("&7a skin to change the visual appearance"),
                        ColorUtil.color("&7of the minion on your island."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick with a skin item to equip!")));
    }

    public static ItemStack createActiveSkinItem(com.minionx.api.MinionSkin skin) {
        if (skin == null) return createEmptySkinPane();
        ItemStack item = com.minionx.item.MinionItemFactory.createSkinItem(skin);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&aCurrently Equipped"));
            lore.add(ColorUtil.color("&eClick to remove and retrieve skin."));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static ItemStack createEmptyFuelPane() {
        return createNamedItem(Material.ORANGE_STAINED_GLASS_PANE, ColorUtil.color("&6Fuel"),
                List.of(ColorUtil.color("&7A slot used for placing Fuel items"),
                        ColorUtil.color("&7(such as Coal or an Enchanted Lava Bucket)"),
                        ColorUtil.color("&7to boost the minion's production speed."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick or Shift-Click with fuel to insert!")));
    }

    private static ItemStack createActiveFuelItem(Minion minion) {
        CustomFuel fuel = minion.getCustomFuel();
        String name = fuel != null ? fuel.getDisplayName() : minion.getFuelId();
        int buff = fuel != null ? (int) (fuel.getSpeedBuff() * 100) : 0;
        String timeLeft = minion.isFuelPermanent() ? "Permanent" : minion.getFormattedFuelTimeRemaining();

        boolean destroyOnRemoval = MinionX.getInstance() != null &&
                MinionX.getInstance().getConfig().getBoolean("settings.destroy-temporary-fuel-on-removal", true);

        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.color("&7Speed Boost: &a+" + buff + "%"));
        lore.add(ColorUtil.color("&7Time Remaining: &e" + timeLeft));
        lore.add(ColorUtil.color("&7"));
        if (minion.isFuelPermanent()) {
            lore.add(ColorUtil.color("&eClick to retrieve fuel!"));
        } else if (destroyOnRemoval) {
            lore.add(ColorUtil.color("&cOne-Time Use Fuel:"));
            lore.add(ColorUtil.color("&7Removing this fuel will burn out"));
            lore.add(ColorUtil.color("&7and consume the active time!"));
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&eClick with more &f" + (fuel != null ? fuel.getDisplayName() : "fuel") + " &eto extend duration!"));
        } else {
            lore.add(ColorUtil.color("&eClick to retrieve fuel!"));
        }

        Material mat = (fuel != null && fuel.getMaterial() != null) ? fuel.getMaterial() : Material.LAVA_BUCKET;
        ItemStack fuelItem = createNamedItem(mat, ColorUtil.color("&aFuel Active: " + name), lore);
        if (fuel != null && fuelItem.hasItemMeta()) {
            ItemMeta meta = fuelItem.getItemMeta();
            if (meta != null) {
                if (fuel.getCustomModelData() > 0) {
                    meta.setCustomModelData(fuel.getCustomModelData());
                }
                if (fuel.isGlowing()) {
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.DURABILITY, 1, true);
                    meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
                }
                fuelItem.setItemMeta(meta);
            }
        }
        return fuelItem;
    }

    public static ItemStack createActiveShippingItem(Minion minion) {
        CustomUpgrade hopper = minion.getShippingUpgrade();
        String name = hopper != null ? hopper.getDisplayName() : "&eAutomated Shipping";
        String id = hopper != null ? hopper.getId() : "unknown";
        double ratio = (hopper != null && hopper.getSellRatio() > 0) ? hopper.getSellRatio() * 100.0 : 50.0;
        double coins = minion.getShippingCoins();

        FileConfiguration config = MinionX.getInstance() != null ? MinionX.getInstance().getConfig() : null;
        List<String> configuredLore = config != null ? config.getStringList("gui.shipping-equipped-lore") : null;

        List<String> lore = new ArrayList<>();
        if (hopper != null && hopper.getLore() != null && !hopper.getLore().isEmpty()) {
            for (String l : hopper.getLore()) {
                lore.add(ColorUtil.color(l));
            }
        }

        if (configuredLore != null && !configuredLore.isEmpty()) {
            for (String line : configuredLore) {
                lore.add(ColorUtil.color(line
                        .replace("%name%", ColorUtil.color(name))
                        .replace("%id%", id)
                        .replace("%ratio%", String.valueOf((int) Math.round(ratio)))
                        .replace("%coins%", String.format("%,.1f", coins))));
            }
        } else {
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&7Equipped: &f" + (hopper != null ? hopper.getDisplayName() : "Hopper")));
            lore.add(ColorUtil.color("&7Sell Ratio: &e" + (int) Math.round(ratio) + "% of NPC sell price"));
            lore.add(ColorUtil.color("&7Stored Coins: &6" + String.format("%,.1f", coins) + " coins"));
            lore.add(ColorUtil.color("&7"));
            if (coins > 0) {
                lore.add(ColorUtil.color("&eClick to collect stored coins!"));
            }
            lore.add(ColorUtil.color("&cShift-Click with empty hand to remove hopper!"));
        }

        Material mat = (hopper != null && hopper.getMaterial() != null) ? hopper.getMaterial() : Material.HOPPER;
        ItemStack item = createNamedItem(mat, ColorUtil.color(name), lore);
        if (hopper != null && Bukkit.getServer() != null && item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                if (hopper.getCustomModelData() > 0) {
                    meta.setCustomModelData(hopper.getCustomModelData());
                }
                if (hopper.isGlowing()) {
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.DURABILITY, 1, true);
                    meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
                }
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    private static ItemStack createShippingPane() {
        return createNamedItem(Material.YELLOW_STAINED_GLASS_PANE, ColorUtil.color("&eAutomated Shipping"),
                List.of(ColorUtil.color("&7A slot to equip hoppers (like the"),
                        ColorUtil.color("&7Budget Hopper or Enchanted Hopper)."),
                        ColorUtil.color("&7Automatically sells overflow resources for"),
                        ColorUtil.color("&7coins when minion and storage are full!"),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick with a hopper on cursor to equip!")));
    }

    public static ItemStack createUpgradeSlotItem(CustomUpgrade upgrade, int slotIndex) {
        if (upgrade == null) {
            return createNamedItem(Material.BLUE_STAINED_GLASS_PANE, ColorUtil.color("&9Minion Upgrade " + slotIndex),
                    List.of(ColorUtil.color("&7Utility slot for function-altering upgrades."),
                            ColorUtil.color("&7Equip items like a Super Compactor 3000,"),
                            ColorUtil.color("&7Diamond Spreading, Auto-Smelter,"),
                            ColorUtil.color("&7or Minion Expander!"),
                            ColorUtil.color("&7"),
                            ColorUtil.color("&eClick or Shift-Click with an upgrade to insert!")));
        }

        String name = upgrade.getDisplayName();
        String id = upgrade.getId();

        FileConfiguration config = MinionX.getInstance() != null ? MinionX.getInstance().getConfig() : null;
        List<String> configuredLore = config != null ? config.getStringList("gui.upgrade-equipped-lore") : null;

        List<String> lore = new ArrayList<>();
        if (upgrade.getLore() != null && !upgrade.getLore().isEmpty()) {
            for (String l : upgrade.getLore()) {
                lore.add(ColorUtil.color(l));
            }
        }

        if (configuredLore != null && !configuredLore.isEmpty()) {
            for (String line : configuredLore) {
                lore.add(ColorUtil.color(line
                        .replace("%name%", ColorUtil.color(name))
                        .replace("%id%", id)));
            }
        } else {
            lore.add(ColorUtil.color("&7"));
            lore.add(ColorUtil.color("&aCurrently Equipped"));
            lore.add(ColorUtil.color("&eClick to retrieve upgrade!"));
        }

        Material mat = upgrade.getMaterial() != null ? upgrade.getMaterial() : Material.IRON_INGOT;
        ItemStack item = createNamedItem(mat, ColorUtil.color(name), lore);
        if (Bukkit.getServer() != null && item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                if (upgrade.getCustomModelData() > 0) {
                    meta.setCustomModelData(upgrade.getCustomModelData());
                }
                if (upgrade.isGlowing()) {
                    meta.addEnchant(org.bukkit.enchantments.Enchantment.DURABILITY, 1, true);
                    meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
                }
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    private static ItemStack createLockedStoragePane(Minion minion, int slotIndex) {
        int unlockTier = getUnlockTierForStorageSlot(minion, slotIndex);
        if (unlockTier <= 0) {
            int maxSlots = minion.getDefinition() != null
                    ? minion.getDefinition().getStorageSlots(minion.getMaxTier())
                    : MinionTier.getStorageSlots(minion.getMaxTier());
            String maxRoman = MinionTier.toRoman(minion.getMaxTier());
            return createNamedItem(Material.GRAY_STAINED_GLASS_PANE, ColorUtil.color("&8Slot Unavailable"),
                    List.of(ColorUtil.color("&7Max storage for this minion is &e" + maxSlots + " slots"),
                            ColorUtil.color("&7at Max Tier &e" + maxRoman + "&7.")));
        }
        String roman = MinionTier.toRoman(unlockTier);
        return createNamedItem(Material.RED_STAINED_GLASS_PANE, ColorUtil.color("&cLocked Slot &7(Tier " + roman + ")"),
                List.of(ColorUtil.color("&7Requires &eTier " + roman + " &7to unlock!"),
                        ColorUtil.color("&7Upgrade this minion to unlock more storage.")));
    }

    public static int getUnlockTierForStorageSlot(Minion minion, int slotIndex) {
        for (int t = 1; t <= minion.getMaxTier(); t++) {
            int slotsAtTier = minion.getDefinition() != null ? minion.getDefinition().getStorageSlots(t) : MinionTier.getStorageSlots(t);
            if (slotsAtTier > slotIndex) {
                return t;
            }
        }
        return -1;
    }

    private static ItemStack createCollectAllItem(Minion minion) {
        int count = minion.getTotalStoredCount();
        return createNamedItem(Material.CHEST, ColorUtil.color("&aCollect All &7(" + count + ")"),
                List.of(ColorUtil.color("&7Clicking this gathers all the resources"),
                        ColorUtil.color("&7currently stored inside the minion and its"),
                        ColorUtil.color("&7storage and transfers them directly into your inventory."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to collect all!")));
    }

    private static ItemStack createQuickUpgradeItem(Minion minion, Player player) {
        int currentTier = minion.getTier();
        if (currentTier >= minion.getMaxTier()) {
            return createNamedItem(Material.BEDROCK, ColorUtil.color("&cMax Tier Reached"),
                    List.of(ColorUtil.color("&7This minion has attained its"),
                            ColorUtil.color("&7absolute maximum tier (" + MinionTier.toRoman(currentTier) + ")!")));
        }

        int nextTier = currentTier + 1;
        List<UpgradeCostHelper.Requirement> reqs = UpgradeCostHelper.getRequirements(minion);
        List<String> lore = new ArrayList<>();
        lore.add(ColorUtil.color("&7Clicking this instantly levels up the"));
        lore.add(ColorUtil.color("&7minion to &eTier " + MinionTier.toRoman(nextTier) + "&7, provided you have"));
        lore.add(ColorUtil.color("&7the required resources in your personal inventory."));
        lore.add(ColorUtil.color("&7"));
        lore.add(ColorUtil.color("&7Required Items:"));
        for (UpgradeCostHelper.Requirement r : reqs) {
            int have = player != null ? UpgradeCostHelper.countMatchingItems(player, r) : 0;
            boolean met = have >= r.getRequiredAmount();
            String icon = met ? "&a✔" : "&c✖";
            String color = met ? "&a" : "&c";
            lore.add(ColorUtil.color(" &7• " + color + r.getRequiredAmount() + "x " + r.getDisplayName()
                    + (player != null ? " &7(Have: " + color + Math.min(have, r.getRequiredAmount()) + "&7/" + r.getRequiredAmount() + ") " + icon : "")));
        }
        lore.add(ColorUtil.color("&7"));
        lore.add(ColorUtil.color("&eClick to quick-upgrade!"));

        return createNamedItem(Material.DIAMOND, ColorUtil.color("&aQuick-Upgrade Minion"), lore);
    }

    private static ItemStack createPickupItem() {
        return createNamedItem(Material.BEDROCK, ColorUtil.color("&cPickup Minion"),
                List.of(ColorUtil.color("&7Clicking this instantly un-places the"),
                        ColorUtil.color("&7minion and returns it, along with any equipped"),
                        ColorUtil.color("&7items or stored resources, back to your inventory."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&cClick to pickup minion!")));
    }

    private static ItemStack createPane(Material material, String name) {
        ItemStack item = new ItemStack(material);
        if (Bukkit.getServer() != null) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(name);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    private static ItemStack createNamedItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        if (Bukkit.getServer() != null) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(name);
                if (lore != null) {
                    meta.setLore(lore);
                }
                item.setItemMeta(meta);
            }
        }
        return item;
    }
}
