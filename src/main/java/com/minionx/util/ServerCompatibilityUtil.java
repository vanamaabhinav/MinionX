package com.minionx.util;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Utility for Paper/Purpur 1.20.4 - 1.21+ server optimizations and cross-version compatibility:
 * - ArmorStand#setCanTick(false): disables tick passes on minion visual armor stands to maximize server TPS.
 * - Entity#setRotation(yaw, pitch): direct lightweight entity rotation.
 * - Dynamic Particle dispatch: resolves 1.20.4 vs 1.21+ particle renames (e.g., BLOCK_CRACK -> BLOCK, VILLAGER_HAPPY -> HAPPY_VILLAGER)
 *   without embedding static enum field references that cause NoSuchFieldError on modern Paper 1.21 runtimes.
 */
public final class ServerCompatibilityUtil {

    private ServerCompatibilityUtil() {}

    private static final org.bukkit.Particle BLOCK_PARTICLE = resolveParticle("BLOCK", "BLOCK_CRACK");
    private static final org.bukkit.Particle HAPPY_PARTICLE = resolveParticle("HAPPY_VILLAGER", "VILLAGER_HAPPY");
    private static final Method SET_ITEM_MODEL_METHOD = resolveSetItemModelMethod();

    private static Method resolveSetItemModelMethod() {
        try {
            return ItemMeta.class.getMethod("setItemModel", NamespacedKey.class);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Returns whether the running server exposes {@code ItemMeta#setItemModel(NamespacedKey)} (Paper 1.21.4+).
     */
    public static boolean supportsItemModel() {
        return SET_ITEM_MODEL_METHOD != null;
    }

    /**
     * Builds a GUI display icon using {@link Material#PAPER} + {@code item_model} on 1.21.4+ so items
     * with hardcoded client-side hover descriptions (like Smithing Templates in 1.21.5+) display only
     * the custom button name and lore, falling back to {@code visualMaterial} with flags on older servers.
     */
    public static ItemStack createCleanDisplayItem(Material visualMaterial, String name, List<String> lore) {
        Material target = visualMaterial != null ? visualMaterial : Material.PAPER;
        if (SET_ITEM_MODEL_METHOD != null) {
            ItemStack paper = new ItemStack(Material.PAPER);
            ItemMeta meta = paper.getItemMeta();
            if (meta != null && applyCleanDisplayMeta(meta, target.getKey(), name, lore, SET_ITEM_MODEL_METHOD)) {
                paper.setItemMeta(meta);
                return paper;
            }
        }
        ItemStack fallback = new ItemStack(target);
        ItemMeta meta = fallback.getItemMeta();
        if (meta != null) {
            applyCleanDisplayMeta(meta, null, name, lore, null);
            fallback.setItemMeta(meta);
        }
        return fallback;
    }

    /**
     * Applies display name, lore, hide-tooltip flags, and optional {@code setItemModel(NamespacedKey)}
     * onto an existing {@link ItemMeta}. Package/public helper for clean testing.
     */
    @SuppressWarnings("deprecation")
    public static boolean applyCleanDisplayMeta(
            ItemMeta meta,
            NamespacedKey modelKey,
            String name,
            List<String> lore,
            Method setItemModelMethod) {
        if (meta == null) return false;
        boolean modelApplied = true;
        if (setItemModelMethod != null && modelKey != null) {
            try {
                setItemModelMethod.invoke(meta, modelKey);
            } catch (Throwable ignored) {
                modelApplied = false;
            }
        }
        if (name != null) meta.setDisplayName(name);
        if (lore != null) meta.setLore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ITEM_SPECIFICS, ItemFlag.HIDE_ATTRIBUTES);
        return modelApplied;
    }

    private static org.bukkit.Particle resolveParticle(String... candidateNames) {
        for (String name : candidateNames) {
            try {
                return org.bukkit.Particle.valueOf(name);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    /**
     * Spawns block-break / block-crack particles safely across Paper 1.20.4 and 1.21+.
     */
    public static void spawnBlockBreakParticles(Location loc, org.bukkit.block.data.BlockData data, int count, double ox, double oy, double oz) {
        if (loc == null || loc.getWorld() == null || BLOCK_PARTICLE == null || data == null) return;
        try {
            loc.getWorld().spawnParticle(BLOCK_PARTICLE, loc, count, ox, oy, oz, data);
        } catch (Throwable ignored) {}
    }

    /**
     * Spawns happy villager / success growth particles safely across Paper 1.20.4 and 1.21+.
     */
    public static void spawnHappyParticles(Location loc, int count, double ox, double oy, double oz, double speed) {
        if (loc == null || loc.getWorld() == null || HAPPY_PARTICLE == null) return;
        try {
            loc.getWorld().spawnParticle(HAPPY_PARTICLE, loc, count, ox, oy, oz, speed);
        } catch (Throwable ignored) {}
    }

    /**
     * Returns the resolved block crack particle (or null if unsupported).
     */
    public static org.bukkit.Particle getBlockParticle() {
        return BLOCK_PARTICLE;
    }

    /**
     * Returns the resolved happy villager particle (or null if unsupported).
     */
    public static org.bukkit.Particle getHappyParticle() {
        return HAPPY_PARTICLE;
    }

    /**
     * Disables server-side ticking and movement physics for minion visual armor stands on Paper servers.
     */
    public static void disableEntityTicking(Entity entity) {
        if (entity instanceof ArmorStand stand) {
            try {
                stand.setCanTick(false);
            } catch (Throwable ignored) {}
            try {
                stand.setCanMove(false);
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Rotates an entity to the given yaw and pitch.
     */
    public static void setEntityRotation(Entity entity, float yaw, float pitch, Location fallbackLoc) {
        if (entity == null) return;
        try {
            entity.setRotation(yaw, pitch);
        } catch (Throwable fallback) {
            Location targetLoc = fallbackLoc != null ? fallbackLoc.clone() : entity.getLocation();
            targetLoc.setYaw(yaw);
            targetLoc.setPitch(pitch);
            entity.teleport(targetLoc);
        }
    }
}
