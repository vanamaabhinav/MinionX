package com.minionx.api;

import com.minionx.util.ColorUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a single configurable item requirement needed to upgrade a minion tier.
 * Supports vanilla materials, custom display names, custom model data, and PersistentDataContainer keys.
 */
@SuppressWarnings("deprecation")
public class UpgradeRequirement {

    private final Material material;
    private final int amount;
    private final String displayName;
    private final int customModelData;
    private final String pdcKey;
    private final String pdcValue;

    public UpgradeRequirement(Material material, int amount) {
        this(material, amount, null, 0, null, null);
    }

    public UpgradeRequirement(Material material, int amount, String displayName) {
        this(material, amount, displayName, 0, null, null);
    }

    public UpgradeRequirement(Material material, int amount, String displayName, int customModelData, String pdcKey, String pdcValue) {
        this.material = material != null ? material : Material.COBBLESTONE;
        this.amount = Math.max(1, amount);
        this.displayName = displayName != null ? ColorUtil.color(displayName) : null;
        this.customModelData = customModelData;
        this.pdcKey = pdcKey;
        this.pdcValue = pdcValue;
    }

    public Material getMaterial() {
        return material;
    }

    public int getAmount() {
        return amount;
    }

    public String getDisplayName() {
        return displayName != null ? displayName : formatName(material);
    }

    public boolean hasCustomDisplayName() {
        return displayName != null && !displayName.isEmpty();
    }

    public int getCustomModelData() {
        return customModelData;
    }

    public String getPdcKey() {
        return pdcKey;
    }

    public String getPdcValue() {
        return pdcValue;
    }

    /**
     * Checks if a given item matches this upgrade requirement.
     *
     * @param stack Item stack to test
     * @return true if matching
     */
    public boolean matches(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR || stack.getAmount() <= 0) {
            return false;
        }
        if (stack.getType() != this.material) {
            return false;
        }
        if (customModelData > 0) {
            try {
                if (org.bukkit.Bukkit.getServer() == null || !stack.hasItemMeta() || !stack.getItemMeta().hasCustomModelData() || stack.getItemMeta().getCustomModelData() != customModelData) {
                    return false;
                }
            } catch (Exception ignored) {
                return false;
            }
        }
        if (displayName != null && !displayName.isEmpty()) {
            try {
                if (org.bukkit.Bukkit.getServer() == null || !stack.hasItemMeta() || !stack.getItemMeta().hasDisplayName()) {
                    return false;
                }
                String stackName = org.bukkit.ChatColor.stripColor(stack.getItemMeta().getDisplayName());
                String expectedName = org.bukkit.ChatColor.stripColor(displayName);
                if (!stackName.equalsIgnoreCase(expectedName)) {
                    return false;
                }
            } catch (Exception ignored) {
                return false;
            }
        }
        if (pdcKey != null && !pdcKey.isEmpty()) {
            try {
                if (org.bukkit.Bukkit.getServer() == null || !stack.hasItemMeta()) return false;
                var pdc = stack.getItemMeta().getPersistentDataContainer();
                var namespaced = org.bukkit.NamespacedKey.fromString(pdcKey);
                if (namespaced == null || !pdc.has(namespaced, org.bukkit.persistence.PersistentDataType.STRING)) {
                    return false;
                }
                if (pdcValue != null && !pdcValue.isEmpty()) {
                    String val = pdc.get(namespaced, org.bukkit.persistence.PersistentDataType.STRING);
                    if (!pdcValue.equals(val)) return false;
                }
            } catch (Exception ignored) {
                return false;
            }
        } else if ((displayName == null || displayName.isEmpty()) && customModelData <= 0) {
            // Plain vanilla item requirement: strictly reject items with compressed PDC tag, custom model data, or custom display names
            try {
                if (stack.hasItemMeta()) {
                    org.bukkit.inventory.meta.ItemMeta meta = stack.getItemMeta();
                    if (meta != null) {
                        if (meta.hasDisplayName() || meta.hasCustomModelData()) {
                            return false;
                        }
                        var pdc = meta.getPersistentDataContainer();
                        if (pdc.has(com.minionx.core.CompressionManager.COMPRESSED_KEY, org.bukkit.persistence.PersistentDataType.STRING)) {
                            return false;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return true;
    }

    public UpgradeRequirement withAmount(int newAmount) {
        return new UpgradeRequirement(material, Math.max(1, newAmount), displayName, customModelData, pdcKey, pdcValue);
    }

    public boolean isSameItemSpec(UpgradeRequirement other) {
        if (other == null || this.material != other.material || this.customModelData != other.customModelData) {
            return false;
        }
        String aName = this.displayName != null ? org.bukkit.ChatColor.stripColor(this.displayName) : "";
        String bName = other.displayName != null ? org.bukkit.ChatColor.stripColor(other.displayName) : "";
        if (!aName.equalsIgnoreCase(bName)) {
            return false;
        }
        String aKey = this.pdcKey != null ? this.pdcKey : "";
        String bKey = other.pdcKey != null ? other.pdcKey : "";
        String aVal = this.pdcValue != null ? this.pdcValue : "";
        String bVal = other.pdcValue != null ? other.pdcValue : "";
        return aKey.equals(bKey) && aVal.equals(bVal);
    }

    /**
     * Captures a requirement entry directly from an item stack (preserving display name,
     * CustomModelData, and string PDC tag when running on a live Bukkit server).
     */
    public static UpgradeRequirement fromItemStack(ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) {
            return null;
        }
        Material mat = stack.getType();
        int amt = Math.max(1, stack.getAmount());
        String disp = null;
        int cmd = 0;
        String pdcK = null;
        String pdcV = null;

        if (org.bukkit.Bukkit.getServer() != null && stack.hasItemMeta()) {
            try {
                org.bukkit.inventory.meta.ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    if (meta.hasDisplayName()) {
                        disp = meta.getDisplayName();
                    }
                    if (meta.hasCustomModelData()) {
                        cmd = meta.getCustomModelData();
                    }
                    var pdc = meta.getPersistentDataContainer();
                    if (pdc.has(com.minionx.core.CompressionManager.COMPRESSED_KEY, org.bukkit.persistence.PersistentDataType.STRING)) {
                        pdcK = com.minionx.core.CompressionManager.COMPRESSED_KEY.toString();
                        pdcV = pdc.get(com.minionx.core.CompressionManager.COMPRESSED_KEY, org.bukkit.persistence.PersistentDataType.STRING);
                    } else {
                        for (org.bukkit.NamespacedKey key : pdc.getKeys()) {
                            if (pdc.has(key, org.bukkit.persistence.PersistentDataType.STRING)) {
                                pdcK = key.toString();
                                pdcV = pdc.get(key, org.bukkit.persistence.PersistentDataType.STRING);
                                break;
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return new UpgradeRequirement(mat, amt, disp, cmd, pdcK, pdcV);
    }

    /**
     * Builds a representative {@link ItemStack} for GUI display (preserving name, CMD, and string PDC).
     */
    public ItemStack toDisplayItemStack() {
        ItemStack item = new ItemStack(material, Math.max(1, Math.min(64, amount)));
        if (org.bukkit.Bukkit.getServer() == null) {
            return item;
        }
        try {
            org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                if (displayName != null && !displayName.isEmpty()) {
                    meta.setDisplayName(displayName);
                }
                if (customModelData > 0) {
                    meta.setCustomModelData(customModelData);
                }
                if (pdcKey != null && !pdcKey.isEmpty() && pdcValue != null) {
                    org.bukkit.NamespacedKey nk = org.bukkit.NamespacedKey.fromString(pdcKey);
                    if (nk != null) {
                        meta.getPersistentDataContainer().set(nk, org.bukkit.persistence.PersistentDataType.STRING, pdcValue);
                    }
                }
                item.setItemMeta(meta);
            }
        } catch (Throwable ignored) {
        }
        return item;
    }

    public Map<String, Object> toConfigMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("item", material.name());
        map.put("amount", amount);
        if (displayName != null) {
            map.put("display-name", displayName);
        }
        if (customModelData > 0) {
            map.put("custom-model-data", customModelData);
        }
        if (pdcKey != null) {
            map.put("pdc-key", pdcKey);
            if (pdcValue != null) {
                map.put("pdc-value", pdcValue);
            }
        }
        return map;
    }

    public static UpgradeRequirement fromConfig(Map<?, ?> map) {
        if (map == null) return null;
        Object itemObj = map.get("item") != null ? map.get("item") : map.get("material");
        String matStr = itemObj != null ? itemObj.toString() : "COBBLESTONE";
        Material mat = Material.matchMaterial(matStr);
        if (mat == null) mat = Material.COBBLESTONE;

        int amount = 1;
        Object amtObj = map.get("amount") != null ? map.get("amount") : (map.get("quantity") != null ? map.get("quantity") : map.get("count"));
        if (amtObj instanceof Number num) {
            amount = num.intValue();
        } else if (amtObj != null) {
            try { amount = Integer.parseInt(amtObj.toString()); } catch (NumberFormatException ignored) {}
        }

        String displayName = map.get("display-name") != null ? map.get("display-name").toString() : null;
        int cmd = 0;
        if (map.get("custom-model-data") instanceof Number cNum) {
            cmd = cNum.intValue();
        }
        String pdcK = map.get("pdc-key") != null ? map.get("pdc-key").toString() : null;
        String pdcV = map.get("pdc-value") != null ? map.get("pdc-value").toString() : null;

        return new UpgradeRequirement(mat, amount, displayName, cmd, pdcK, pdcV);
    }

    private static String formatName(Material mat) {
        if (mat == null) return "Item";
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
}
