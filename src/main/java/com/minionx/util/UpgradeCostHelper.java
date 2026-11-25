package com.minionx.util;

import com.minionx.api.MinionDefinition;
import com.minionx.api.MinionTier;
import com.minionx.api.UpgradeRequirement;
import com.minionx.core.CompressionManager;
import com.minionx.core.Minion;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Helper to compute and validate minion tier upgrade requirements.
 * Supports configurable multi-item upgrade requirement lists, custom item
 * hooks,
 * and automatic fallback to regular drop items or Enchanted Super Compactor
 * items.
 */
@SuppressWarnings("deprecation")
public class UpgradeCostHelper {

    public static class Requirement {
        private final boolean enchanted;
        private final Material material;
        private final String displayName;
        private final int requiredAmount;
        private final CompressionManager.CompressionRecipe recipe;
        private final UpgradeRequirement spec;

        public Requirement(boolean enchanted, Material material, String displayName, int requiredAmount,
                CompressionManager.CompressionRecipe recipe) {
            this(enchanted, material, displayName, requiredAmount, recipe, null);
        }

        public Requirement(boolean enchanted, Material material, String displayName, int requiredAmount,
                CompressionManager.CompressionRecipe recipe, UpgradeRequirement spec) {
            this.enchanted = enchanted;
            this.material = material;
            this.displayName = displayName;
            this.requiredAmount = Math.max(1, requiredAmount);
            this.recipe = recipe;
            this.spec = spec;
        }

        public boolean isEnchanted() {
            return enchanted;
        }

        public Material getMaterial() {
            return material;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getRequiredAmount() {
            return requiredAmount;
        }

        public CompressionManager.CompressionRecipe getRecipe() {
            return recipe;
        }

        public UpgradeRequirement getSpec() {
            return spec;
        }
    }

    /**
     * Resolves the primary requirement for backward compatibility.
     *
     * @param minion Minion to evaluate
     * @return Primary Requirement
     */
    public static Requirement getRequirement(Minion minion) {
        List<Requirement> reqs = getRequirements(minion);
        return !reqs.isEmpty() ? reqs.get(0) : new Requirement(false, Material.COBBLESTONE, "cobblestone", 80, null);
    }

    /**
     * Resolves all required items needed to upgrade the given minion to the next
     * tier.
     * Checks per-minion tier overrides first, then global tier definitions, and
     * falls
     * back to the Super Compactor / drop item calculation.
     *
     * @param minion Minion to evaluate
     * @return List of Requirement items
     */
    public static List<Requirement> getRequirements(Minion minion) {
        if (minion == null) {
            return Collections.singletonList(new Requirement(false, Material.COBBLESTONE, "cobblestone", 80, null));
        }

        int currentTier = minion.getTier();
        MinionDefinition def = minion.getDefinition();

        // 1. Check per-minion tier override for multi-item requirements
        if (def != null) {
            MinionTier.TierData customTierData = def.getTierData(currentTier);
            if (customTierData != null && customTierData.hasCustomRequirements()) {
                List<Requirement> list = new ArrayList<>();
                for (UpgradeRequirement ur : customTierData.getRequirements()) {
                    list.add(new Requirement(false, ur.getMaterial(), ur.getDisplayName(), ur.getAmount(), null, ur));
                }
                return list;
            }
        }

        // 2. Check global tiers.yml for multi-item requirements
        MinionTier.TierData globalTierData = MinionTier.getTierData(currentTier);
        if (globalTierData != null && globalTierData.hasCustomRequirements()) {
            List<Requirement> list = new ArrayList<>();
            for (UpgradeRequirement ur : globalTierData.getRequirements()) {
                list.add(new Requirement(false, ur.getMaterial(), ur.getDisplayName(), ur.getAmount(), null, ur));
            }
            return list;
        }

        // 3. Fallback: Produced item / compressed drop calculation
        int rawCost = Math.max(1, minion.getUpgradeCost());
        ItemStack producedItem = (def != null && def.getExactDropItem() != null
                && def.getExactDropItem().getType() != Material.AIR)
                        ? def.getExactDropItem()
                        : null;
        com.minionx.item.CustomItemSpec producedSpec = (def != null && !def.getDrops().isEmpty())
                ? def.getDrops().get(0).getCustomItemSpec()
                : null;

        Material mat = minion.getType() != null ? minion.getType().getDropMaterial() : Material.COBBLESTONE;
        if (producedItem != null) {
            mat = producedItem.getType();
        } else if (producedSpec != null && producedSpec.getMaterial() != Material.AIR) {
            mat = producedSpec.getMaterial();
        }

        boolean isCustomProduced = (producedSpec != null && producedSpec.isCustom())
                || isCustomStackMeta(producedItem);

        CompressionManager.CompressionRecipe recipe = isCustomProduced
                ? (producedSpec != null && producedSpec.isCustom()
                        ? CompressionManager.getCustomRecipeForSpec(producedSpec)
                        : CompressionManager.getRecipe(producedItem))
                : CompressionManager.getRecipe(mat);

        boolean requireEnchanted = (currentTier >= 5 || rawCost > 640 || rawCost > getMaxCarryableAmount(mat))
                && (!isCustomProduced || recipe != null);

        if (requireEnchanted) {
            int inputRatio = recipe != null ? recipe.getInputAmount() : 160;
            int count = computeCompressedCount(currentTier, rawCost, inputRatio);
            Material reqMat = mat;
            String name = null;
            if (recipe != null) {
                if (recipe.getOutputSpec() != null && recipe.getOutputSpec().getMaterial() != Material.AIR) {
                    reqMat = recipe.getOutputSpec().getMaterial();
                }
                if (recipe.getOutputSpec() != null && recipe.getOutputSpec().getDisplayName() != null
                        && !recipe.getOutputSpec().getDisplayName().isEmpty()) {
                    name = ColorUtil.color(recipe.getOutputSpec().getDisplayName());
                } else {
                    try {
                        ItemStack out = recipe.createOutput();
                        reqMat = out.getType();
                        if (out.hasItemMeta() && out.getItemMeta() != null && out.getItemMeta().hasDisplayName()) {
                            name = out.getItemMeta().getDisplayName();
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (name == null || name.isBlank()) {
                name = ColorUtil.color("&aEnchanted " + formatName(mat));
            }
            count = Math.min(count, getMaxCarryableAmount(reqMat));
            return Collections.singletonList(new Requirement(true, reqMat, name, count, recipe));
        }

        if (isCustomProduced) {
            int safeRaw = Math.min(rawCost, getMaxCarryableAmount(mat));
            UpgradeRequirement producedReq = buildProducedUpgradeRequirement(producedSpec, producedItem, safeRaw);
            return Collections.singletonList(new Requirement(false, producedReq.getMaterial(),
                    producedReq.getDisplayName(), safeRaw, null, producedReq));
        }

        int safeRaw = Math.min(rawCost, getMaxCarryableAmount(mat));
        String name = formatName(mat).toLowerCase();
        return Collections.singletonList(new Requirement(false, mat, name, safeRaw, recipe));
    }

    public static final int PLAYER_INVENTORY_SLOTS = 36;

    public static int getMaxCarryableAmount(Material mat) {
        int maxStack = (mat != null && mat != Material.AIR) ? Math.max(1, mat.getMaxStackSize()) : 64;
        return PLAYER_INVENTORY_SLOTS * maxStack;
    }

    public static int getRequiredSlots(Material mat, int amount) {
        if (mat == null || mat == Material.AIR || amount <= 0) {
            return 0;
        }
        int maxStack = Math.max(1, mat.getMaxStackSize());
        return (int) Math.ceil(amount / (double) maxStack);
    }

    public static int getRequiredSlots(Requirement req) {
        return req != null ? getRequiredSlots(req.getMaterial(), req.getRequiredAmount()) : 0;
    }

    public static int getTotalRequiredSlots(List<Requirement> reqs) {
        if (reqs == null || reqs.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (Requirement r : reqs) {
            total += getRequiredSlots(r);
        }
        return total;
    }

    public static boolean exceedsPlayerInventory(List<Requirement> reqs) {
        return getTotalRequiredSlots(reqs) > PLAYER_INVENTORY_SLOTS;
    }

    private static int computeCompressedCount(int currentTier, int rawCost, int inputRatio) {
        if (rawCost <= 64 && currentTier >= 5) {
            return Math.max(1, rawCost);
        }
        if (rawCost >= 1024) {
            int standardCount = 8 * (1 << Math.min(10, currentTier - 5));
            if (Math.abs(rawCost - (standardCount * 128)) < (standardCount * 64)) {
                return standardCount;
            }
        }
        return Math.max(1, (int) Math.round((double) rawCost / inputRatio));
    }

    private static boolean isCustomStackMeta(ItemStack item) {
        if (org.bukkit.Bukkit.getServer() == null || item == null || !item.hasItemMeta()) {
            return false;
        }
        try {
            org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
            return meta != null && (meta.hasDisplayName() || meta.hasCustomModelData()
                    || !meta.getPersistentDataContainer().getKeys().isEmpty());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static UpgradeRequirement buildProducedUpgradeRequirement(
            com.minionx.item.CustomItemSpec spec, ItemStack item, int amount) {
        if (spec != null && spec.isCustom()) {
            int cmd = spec.getCustomModelData() != null ? spec.getCustomModelData() : 0;
            return new UpgradeRequirement(spec.getMaterial(), amount, spec.getDisplayName(), cmd,
                    spec.getPdcKey(), spec.getPdcValue());
        }
        UpgradeRequirement fromItem = UpgradeRequirement.fromItemStack(item);
        return fromItem != null ? fromItem.withAmount(amount) : new UpgradeRequirement(Material.COBBLESTONE, amount);
    }

    public static String formatName(Material mat) {
        if (mat == null)
            return "Item";
        String s = mat.name().replace('_', ' ').toLowerCase();
        String[] parts = s.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty()) {
                sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(" ");
            }
        }
        return sb.toString().trim();
    }

    public static int countMatchingItems(Player player, Requirement req) {
        if (player == null || req == null)
            return 0;
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getAmount() <= 0)
                continue;
            if (matches(item, req)) {
                count += item.getAmount();
            }
        }
        return count;
    }

    public static boolean hasEnoughItems(Player player, Requirement req) {
        return countMatchingItems(player, req) >= req.getRequiredAmount();
    }

    /**
     * Checks whether a player possesses all required items for an upgrade.
     *
     * @param player       Player to inspect
     * @param requirements List of item requirements
     * @return true if all items are present in sufficient quantities
     */
    public static boolean hasAllRequirements(Player player, List<Requirement> requirements) {
        if (player == null || requirements == null || requirements.isEmpty())
            return true;
        Map<Requirement, Integer> needed = new LinkedHashMap<>();
        for (Requirement r : requirements) {
            needed.put(r, needed.getOrDefault(r, 0) + r.getRequiredAmount());
        }
        for (Map.Entry<Requirement, Integer> entry : needed.entrySet()) {
            if (countMatchingItems(player, entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    public static boolean matches(ItemStack item, Requirement req) {
        if (item == null || item.getAmount() <= 0 || req == null)
            return false;

        // Custom upgrade requirement spec match
        if (req.getSpec() != null) {
            return req.getSpec().matches(item);
        }

        if (req.isEnchanted()) {
            if (req.getRecipe() != null) {
                try {
                    ItemStack template = req.getRecipe().createOutput();
                    if (item.getType() != template.getType())
                        return false;
                    if (template.hasItemMeta() && item.hasItemMeta()) {
                        org.bukkit.inventory.meta.ItemMeta tMeta = template.getItemMeta();
                        org.bukkit.inventory.meta.ItemMeta iMeta = item.getItemMeta();
                        if (tMeta != null && iMeta != null) {
                            var tPdc = tMeta.getPersistentDataContainer();
                            var iPdc = iMeta.getPersistentDataContainer();
                            if (tPdc.has(CompressionManager.COMPRESSED_KEY,
                                    org.bukkit.persistence.PersistentDataType.STRING)
                                    && iPdc.has(CompressionManager.COMPRESSED_KEY,
                                            org.bukkit.persistence.PersistentDataType.STRING)) {
                                String tVal = tPdc.get(CompressionManager.COMPRESSED_KEY,
                                        org.bukkit.persistence.PersistentDataType.STRING);
                                String iVal = iPdc.get(CompressionManager.COMPRESSED_KEY,
                                        org.bukkit.persistence.PersistentDataType.STRING);
                                if (tVal != null && tVal.equalsIgnoreCase(iVal)) {
                                    return true;
                                }
                            }
                        }
                    }
                    if (template.hasItemMeta() && template.getItemMeta() != null
                            && template.getItemMeta().hasDisplayName()) {
                        String reqName = ChatColor.stripColor(template.getItemMeta().getDisplayName());
                        if (item.hasItemMeta() && item.getItemMeta() != null && item.getItemMeta().hasDisplayName()) {
                            String itemName = ChatColor.stripColor(item.getItemMeta().getDisplayName());
                            return itemName.equalsIgnoreCase(reqName);
                        }
                        return false;
                    }
                } catch (Throwable ignored) {
                }
            }
            // Fallback for enchanted items
            if (item.getType() != req.getMaterial())
                return false;
            try {
                if (item.hasItemMeta() && item.getItemMeta() != null) {
                    if (item.getItemMeta().getPersistentDataContainer().has(CompressionManager.COMPRESSED_KEY,
                            org.bukkit.persistence.PersistentDataType.STRING)) {
                        return true;
                    }
                    if (item.getItemMeta().hasDisplayName()) {
                        return item.getItemMeta().getDisplayName().contains("Enchanted");
                    }
                }
            } catch (Throwable ignored) {
            }
            return false;
        } else {
            // Regular item: must match material and must NOT be an enchanted or custom item
            if (item.getType() != req.getMaterial())
                return false;
            try {
                if (item.hasItemMeta() && item.getItemMeta() != null) {
                    org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
                    if (meta.getPersistentDataContainer().has(CompressionManager.COMPRESSED_KEY,
                            org.bukkit.persistence.PersistentDataType.STRING)) {
                        return false;
                    }
                    if (meta.hasDisplayName()) {
                        String name = meta.getDisplayName();
                        if (name.contains("Enchanted")) {
                            return false;
                        }
                    }
                    if (meta.hasCustomModelData()) {
                        return false;
                    }
                }
            } catch (Throwable ignored) {
            }
            return true;
        }
    }

    public static void removeMatchingItems(Player player, Requirement req) {
        if (player == null || req == null)
            return;
        int remaining = req.getRequiredAmount();
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getAmount() <= 0)
                continue;
            if (matches(item, req)) {
                int take = Math.min(remaining, item.getAmount());
                item.setAmount(item.getAmount() - take);
                remaining -= take;
                if (remaining <= 0)
                    break;
            }
        }
    }

    /**
     * Deducts all required items from the player's personal inventory.
     *
     * @param player       Player from whom to remove items
     * @param requirements Requirements to consume
     */
    public static void removeAllRequirements(Player player, List<Requirement> requirements) {
        if (player == null || requirements == null)
            return;
        for (Requirement r : requirements) {
            removeMatchingItems(player, r);
        }
    }
}
