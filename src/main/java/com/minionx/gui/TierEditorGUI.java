package com.minionx.gui;

import com.minionx.api.MinionTier;
import com.minionx.api.UpgradeRequirement;
import com.minionx.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * In-game Tier Studio GUI allowing server owners to browse, edit, create,
 * and configure minion tiers (action delays, storage capacities, upgrade costs,
 * and multi-item upgrade requirements) with direct serialization to tiers.yml / minions.yml.
 */
@SuppressWarnings("deprecation")
public class TierEditorGUI {

    public static final String OVERVIEW_TITLE = ColorUtil.color(ColorUtil.RAW_NAME + " &8- Tier Studio");
    public static final String MINION_OVERVIEW_PREFIX = ColorUtil.color("&8Tier Studio: ");
    public static final String EDITOR_TITLE_PREFIX = ColorUtil.color("&8Tier Editor: Tier ");
    public static final String MINION_EDITOR_PREFIX = ColorUtil.color("&8Tier Editor [");
    public static final String REQUIREMENTS_TITLE_PREFIX = ColorUtil.color("&8Tier Requirements [");
    public static final int TIERS_PER_PAGE = 45;

    public static final int[] REQUIREMENT_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    public static int getTotalOverviewPages(int maxTier) {
        return Math.max(1, (int) Math.ceil(Math.max(1, maxTier) / (double) TIERS_PER_PAGE));
    }

    public static void openOverview(Player player) {
        openOverview(player, null, 0);
    }

    public static void openOverview(Player player, String minionId) {
        openOverview(player, minionId, 0);
    }

    public static void openOverview(Player player, String minionId, int page) {
        com.minionx.api.MinionDefinition def = minionId != null ? com.minionx.api.MinionRegistry.get(minionId) : null;
        int maxTier = def != null ? def.getMaxTier() : MinionTier.getMaxTier();
        int totalPages = getTotalOverviewPages(maxTier);
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));
        TierEditorListener.setOverviewSession(player.getUniqueId(), minionId, clampedPage);

        int size = 54;
        String title = def != null ? (MINION_OVERVIEW_PREFIX + def.getDisplayName()) : OVERVIEW_TITLE;
        Inventory inv = Bukkit.createInventory(null, size, title);

        ItemStack border = createItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < size; i++) {
            inv.setItem(i, border);
        }

        Material[] icons = {
                Material.COAL_BLOCK, Material.COPPER_BLOCK, Material.IRON_BLOCK, Material.GOLD_BLOCK,
                Material.REDSTONE_BLOCK, Material.LAPIS_BLOCK, Material.DIAMOND_BLOCK, Material.EMERALD_BLOCK,
                Material.NETHERITE_BLOCK, Material.AMETHYST_BLOCK, Material.BEACON, Material.NETHER_STAR,
                Material.END_CRYSTAL, Material.DRAGON_EGG, Material.CONDUIT
        };

        int startTier = (clampedPage * TIERS_PER_PAGE) + 1;
        int endTier = Math.min(maxTier, startTier + TIERS_PER_PAGE - 1);
        for (int tier = startTier; tier <= endTier; tier++) {
            double delay = def != null ? def.getActionDelay(tier) : MinionTier.getActionDelay(tier);
            int slots = def != null ? def.getStorageSlots(tier) : MinionTier.getStorageSlots(tier);
            int cost = def != null ? def.getUpgradeCost(tier) : MinionTier.getUpgradeCost(tier);
            MinionTier.TierData tierData = def != null ? def.getTierData(tier) : MinionTier.getTierData(tier);

            Material iconMat = icons[(tier - 1) % icons.length];
            List<String> lore = new ArrayList<>();
            lore.add(ColorUtil.color("&8----------------------------"));
            if (def != null) {
                lore.add(ColorUtil.color("&7Target: &e" + def.getDisplayName()));
            }
            lore.add(ColorUtil.color("&7Action Delay: &e" + String.format("%.1f", delay) + "s"));
            lore.add(ColorUtil.color("&7Storage: &e" + slots + " slots &7(" + (slots * 64) + " items)"));
            if (tierData != null && tierData.hasCustomRequirements()) {
                List<UpgradeRequirement> reqs = tierData.getRequirements();
                lore.add(ColorUtil.color("&7Upgrade Cost: &b" + reqs.size() + " custom item" + (reqs.size() == 1 ? "" : "s")));
                int previewCount = Math.min(3, reqs.size());
                for (int r = 0; r < previewCount; r++) {
                    UpgradeRequirement req = reqs.get(r);
                    lore.add(ColorUtil.color("  &8• &f" + req.getAmount() + "x " + req.getDisplayName()));
                }
                if (reqs.size() > 3) {
                    lore.add(ColorUtil.color("  &8... +" + (reqs.size() - 3) + " more"));
                }
            } else {
                lore.add(ColorUtil.color("&7Upgrade Cost: &a" + (cost > 0 ? (cost + " items") : "Max Tier")));
            }
            lore.add(ColorUtil.color("&8----------------------------"));
            lore.add(ColorUtil.color("&eLeft-Click to configure tier!"));
            if (def == null && tier > 12) {
                lore.add(ColorUtil.color("&cShift-Right-Click to delete custom tier!"));
            }

            int slot = tier - startTier;
            inv.setItem(slot, createItem(iconMat, ColorUtil.color("&6&lTier " + MinionTier.toRoman(tier) + " &7(Level " + tier + ")"), lore));
        }

        if (clampedPage > 0) {
            inv.setItem(48, createItem(Material.ARROW, ColorUtil.color("&e« Previous Page"),
                    List.of(ColorUtil.color("&7Go to page " + clampedPage + " of " + totalPages))));
        }

        if (def != null) {
            List<String> maxTierLore = List.of(
                    ColorUtil.color("&8----------------------------"),
                    ColorUtil.color("&7Current Max Tier: &eTier " + MinionTier.toRoman(def.getMaxTier()) + " &7(" + def.getMaxTier() + ")"),
                    ColorUtil.color("&7Page: &b" + (clampedPage + 1) + " / " + totalPages),
                    ColorUtil.color("&8----------------------------"),
                    ColorUtil.color("&aLeft-Click: &f+1 Max Tier"),
                    ColorUtil.color("&cRight-Click: &f-1 Max Tier"),
                    ColorUtil.color("&7Configures max tier cap for this minion in &fminions.yml&7.")
            );
            inv.setItem(49, com.minionx.util.ServerCompatibilityUtil.createCleanDisplayItem(
                    Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE,
                    ColorUtil.color("&6&lMax Tier: Tier " + MinionTier.toRoman(def.getMaxTier())), maxTierLore));
        } else {
            List<String> addLore = List.of(
                    ColorUtil.color("&7Click to create Tier &e" + (maxTier + 1) + "&7."),
                    ColorUtil.color("&7Page: &b" + (clampedPage + 1) + " / " + totalPages),
                    ColorUtil.color("&7Immediately saves to &ftiers.yml&7.")
            );
            inv.setItem(49, createItem(Material.ANVIL, ColorUtil.color("&a&l[+] Create Tier " + (maxTier + 1)), addLore));
        }

        if (clampedPage + 1 < totalPages) {
            inv.setItem(50, createItem(Material.ARROW, ColorUtil.color("&eNext Page »"),
                    List.of(ColorUtil.color("&7Go to page " + (clampedPage + 2) + " of " + totalPages))));
        }

        String returnTarget = def != null ? "Minion Studio" : "Operator Hub";
        inv.setItem(45, createItem(Material.ARROW, ColorUtil.color("&e« Back to " + returnTarget),
                List.of(ColorUtil.color("&7Return to " + returnTarget + "."),
                        ColorUtil.color("&8Unsaved changes in this studio session will be discarded."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to Return"))));

        player.openInventory(inv);
    }

    public static void openEditor(Player player, int tier, double delay, int slots, int cost) {
        openEditor(player, null, tier, delay, slots, cost, Collections.emptyList());
    }

    public static void openEditor(Player player, String minionId, int tier, double delay, int slots, int cost) {
        openEditor(player, minionId, tier, delay, slots, cost, Collections.emptyList());
    }

    public static void openEditor(Player player, TierEditorListener.TierEditSession session) {
        if (session == null) return;
        openEditor(player, session.minionId, session.tier, session.delay, session.slots, session.cost, session.requirements);
    }

    public static void openEditor(Player player, String minionId, int tier, double delay, int slots, int cost,
                                  List<UpgradeRequirement> requirements) {
        com.minionx.api.MinionDefinition def = minionId != null ? com.minionx.api.MinionRegistry.get(minionId) : null;
        String title = def != null
                ? (MINION_EDITOR_PREFIX + def.getId() + "] Tier " + MinionTier.toRoman(tier))
                : (EDITOR_TITLE_PREFIX + MinionTier.toRoman(tier));
        Inventory inv = Bukkit.createInventory(null, 27, title);

        ItemStack border = createItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, border);
        }

        // Action Delay - Slot 10
        List<String> delayLore = List.of(
                ColorUtil.color("&8----------------------------"),
                ColorUtil.color("&7Current Speed: &e" + String.format("%.1f", delay) + " seconds"),
                ColorUtil.color("&8----------------------------"),
                ColorUtil.color("&aLeft-Click: &f-0.5s &7(Faster)"),
                ColorUtil.color("&cRight-Click: &f+0.5s &7(Slower)"),
                ColorUtil.color("&aShift-Left: &f-0.1s"),
                ColorUtil.color("&cShift-Right: &f+0.1s")
        );
        inv.setItem(10, createItem(Material.CLOCK, ColorUtil.color("&6&lAction Delay: &e" + String.format("%.1f", delay) + "s"), delayLore));

        // Storage Slots - Slot 12
        List<String> slotLore = List.of(
                ColorUtil.color("&8----------------------------"),
                ColorUtil.color("&7Current: &e" + slots + " slots &7(" + (slots * 64) + " items)"),
                ColorUtil.color("&8----------------------------"),
                ColorUtil.color("&aLeft-Click: &f+1 slot"),
                ColorUtil.color("&cRight-Click: &f-1 slot"),
                ColorUtil.color("&aShift-Left: &f+3 slots"),
                ColorUtil.color("&cShift-Right: &f-3 slots")
        );
        inv.setItem(12, createItem(Material.CHEST, ColorUtil.color("&6&lStorage Slots: &e" + slots + " Slots"), slotLore));

        // Upgrade Cost - Slot 14
        List<String> costLore = List.of(
                ColorUtil.color("&8----------------------------"),
                ColorUtil.color("&7Current Cost: &a" + cost + " items"),
                ColorUtil.color("&8(Used when Custom Requirements list is empty)"),
                ColorUtil.color("&8----------------------------"),
                ColorUtil.color("&aLeft-Click: &f+64 items"),
                ColorUtil.color("&cRight-Click: &f-64 items"),
                ColorUtil.color("&aShift-Left: &f+512 items"),
                ColorUtil.color("&cShift-Right: &f-512 items")
        );
        inv.setItem(14, createItem(Material.EMERALD, ColorUtil.color("&6&lUpgrade Cost: &a" + cost + " items"), costLore));

        // Multi-Item Upgrade Requirements - Slot 16
        List<UpgradeRequirement> safeReqs = requirements != null ? requirements : Collections.emptyList();
        List<String> reqLore = new ArrayList<>();
        reqLore.add(ColorUtil.color("&8----------------------------"));
        if (safeReqs.isEmpty()) {
            reqLore.add(ColorUtil.color("&7Mode: &fAuto / Single-Cost Fallback"));
            reqLore.add(ColorUtil.color("&8Add custom items to require multiple"));
            reqLore.add(ColorUtil.color("&8ingredients for this tier upgrade."));
        } else {
            int totalSlots = 0;
            for (UpgradeRequirement r : safeReqs) {
                totalSlots += com.minionx.util.UpgradeCostHelper.getRequiredSlots(r.getMaterial(), r.getAmount());
            }
            reqLore.add(ColorUtil.color("&7Active Items: &b" + safeReqs.size()
                    + " &7(" + (totalSlots > 36 ? "&c" : "&e") + totalSlots + "/36 inv slots&7)"));
            if (totalSlots > com.minionx.util.UpgradeCostHelper.PLAYER_INVENTORY_SLOTS) {
                reqLore.add(ColorUtil.color("&c⚠ Exceeds 36-slot Player Inventory!"));
            }
            int previewLimit = Math.min(5, safeReqs.size());
            for (int i = 0; i < previewLimit; i++) {
                UpgradeRequirement r = safeReqs.get(i);
                int rSlots = com.minionx.util.UpgradeCostHelper.getRequiredSlots(r.getMaterial(), r.getAmount());
                reqLore.add(ColorUtil.color(" &7• &e" + r.getAmount() + "x " + r.getDisplayName() + " &8(" + rSlots + "s)"));
            }
            if (safeReqs.size() > 5) {
                reqLore.add(ColorUtil.color(" &8... +" + (safeReqs.size() - 5) + " more"));
            }
        }
        reqLore.add(ColorUtil.color("&8----------------------------"));
        reqLore.add(ColorUtil.color("&eClick to open Multi-Item Requirements Editor!"));
        inv.setItem(16, createItem(Material.CRAFTING_TABLE, ColorUtil.color("&b&lCustom Item Requirements &7(" + safeReqs.size() + ")"), reqLore));

        // Universal Back Button at Slot 18
        inv.setItem(18, createItem(Material.ARROW, ColorUtil.color("&e« Back to Overview"),
                List.of(ColorUtil.color("&7Return to Tier Studio overview."),
                        ColorUtil.color("&8Discard unapplied changes for this tier."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&eClick to Return"))));

        // Save & Apply - Slot 22
        List<String> saveLore = List.of(
                ColorUtil.color("&7Writes directly to &f" + (def != null ? "minions.yml" : "tiers.yml") + "&7"),
                ColorUtil.color("&7and instantly updates active minions."),
                ColorUtil.color("&eClick to confirm and save!")
        );
        inv.setItem(22, createItem(Material.LIME_CONCRETE, ColorUtil.color("&a&l✔ Save & Apply Changes"), saveLore));

        player.openInventory(inv);
    }

    /**
     * Opens the 54-slot Multi-Item Requirements Editor for the active {@link TierEditorListener.TierEditSession}.
     */
    public static void openRequirementsEditor(Player player, TierEditorListener.TierEditSession session) {
        if (session == null) return;
        String scope = session.minionId != null ? session.minionId : "global";
        String title = REQUIREMENTS_TITLE_PREFIX + scope + "] Tier " + MinionTier.toRoman(session.tier);
        Inventory inv = Bukkit.createInventory(null, 54, title);

        ItemStack border = createItem(Material.GRAY_STAINED_GLASS_PANE, " ", null);
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, border);
        }

        List<UpgradeRequirement> reqs = session.requirements;
        for (int i = 0; i < REQUIREMENT_SLOTS.length; i++) {
            int slot = REQUIREMENT_SLOTS[i];
            if (i < reqs.size()) {
                UpgradeRequirement req = reqs.get(i);
                ItemStack icon = req.toDisplayItemStack();
                ItemMeta meta = icon.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(ColorUtil.color("&e" + req.getDisplayName() + " &7(x" + req.getAmount() + ")"));
                    List<String> lore = new ArrayList<>();
                    lore.add(ColorUtil.color("&7Material: &f" + req.getMaterial().name()));
                    lore.add(ColorUtil.color("&7Required Amount: &a" + req.getAmount()));
                    if (req.getCustomModelData() > 0) {
                        lore.add(ColorUtil.color("&7Custom Model Data: &b" + req.getCustomModelData()));
                    }
                    if (req.getPdcKey() != null) {
                        lore.add(ColorUtil.color("&7PDC Tag: &b" + req.getPdcKey()));
                    }
                    lore.add(ColorUtil.color("&8----------------------------"));
                    lore.add(ColorUtil.color("&aLeft-Click: &f+1   &aShift-Left: &f+64"));
                    lore.add(ColorUtil.color("&cRight-Click: &f-1  &cShift-Right: &f-64"));
                    lore.add(ColorUtil.color("&bMiddle-Click: &fType exact amount in chat"));
                    lore.add(ColorUtil.color("&4Drop Key (Q): &cRemove item"));
                    meta.setLore(lore);
                    icon.setItemMeta(meta);
                }
                inv.setItem(slot, icon);
            } else {
                inv.setItem(slot, createItem(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                        ColorUtil.color("&a[+] Empty Requirement Slot"),
                        List.of(ColorUtil.color("&7Click with an item on your cursor,"),
                                ColorUtil.color("&7hotbar (1-9), or offhand (F) to add it!"))));
            }
        }

        inv.setItem(45, createItem(Material.ARROW, ColorUtil.color("&e« Back to Tier Editor"),
                List.of(ColorUtil.color("&7Keep edits in session and return."),
                        ColorUtil.color("&8Click Save & Apply in Tier Editor to persist."))));

        inv.setItem(49, createItem(Material.BARRIER, ColorUtil.color("&c&lClear All Requirements"),
                List.of(ColorUtil.color("&7Removes all custom item requirements"),
                        ColorUtil.color("&7and reverts to single-cost fallback."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&cClick to clear list"))));

        inv.setItem(50, createItem(Material.HOPPER, ColorUtil.color("&a&l[+] Add Requirement Item"),
                List.of(ColorUtil.color("&7Click this hopper while holding an item"),
                        ColorUtil.color("&7on your cursor, hotbar (1-9), or offhand (F)"),
                        ColorUtil.color("&7to add it to this tier's upgrade cost."),
                        ColorUtil.color("&7"),
                        ColorUtil.color("&8Active items: &b" + reqs.size() + " / " + REQUIREMENT_SLOTS.length))));

        inv.setItem(53, createItem(Material.BOOK, ColorUtil.color("&6Requirements Guide"),
                List.of(ColorUtil.color("&7• Drop any vanilla or custom item into an"),
                        ColorUtil.color("&7  empty slot or onto the Add Hopper."),
                        ColorUtil.color("&7• Preserves custom names, CMD & PDC tags."),
                        ColorUtil.color("&7• Remember to click &aSave & Apply &7back"),
                        ColorUtil.color("&7  in Tier Editor to write changes to YAML!"))));

        player.openInventory(inv);
    }

    private static ItemStack createItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null) meta.setLore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ITEM_SPECIFICS, ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }
}
