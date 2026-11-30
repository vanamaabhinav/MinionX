package com.minionx.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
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
 * - Startup-cached Sound and Particle resolution across 1.20.4 Enum and 1.21+ Registry APIs.
 */
public final class ServerCompatibilityUtil {

    private ServerCompatibilityUtil() {}

    private static volatile Particle blockParticle = resolveParticle("block", "BLOCK", "BLOCK_CRACK");
    private static volatile Particle happyParticle = resolveParticle("happy_villager", "HAPPY_VILLAGER", "VILLAGER_HAPPY");
    private static volatile Particle sweepParticle = resolveParticle("sweep_attack", "SWEEP_ATTACK");
    private static volatile Particle critParticle = resolveParticle("crit", "CRIT");
    private static volatile Particle puffParticle = resolveParticle("poof", "POOF", "CLOUD", "EXPLOSION_NORMAL");

    private static volatile Sound stonePlaceSound = resolveSound("block.stone.place", "BLOCK_STONE_PLACE");
    private static volatile Sound stoneBreakSound = resolveSound("block.stone.break", "BLOCK_STONE_BREAK");
    private static volatile Sound woodPlaceSound = resolveSound("block.wood.place", "BLOCK_WOOD_PLACE");
    private static volatile Sound woodBreakSound = resolveSound("block.wood.break", "BLOCK_WOOD_BREAK");
    private static volatile Sound grassPlaceSound = resolveSound("block.grass.place", "BLOCK_GRASS_PLACE");
    private static volatile Sound hoeTillSound = resolveSound("item.hoe.till", "ITEM_HOE_TILL");
    private static volatile Sound cropBreakSound = resolveSound("block.crop.break", "BLOCK_CROP_BREAK");
    private static volatile Sound attackSweepSound = resolveSound("entity.player.attack.sweep", "ENTITY_PLAYER_ATTACK_SWEEP");

    private static final Method SET_ITEM_MODEL_METHOD = resolveSetItemModelMethod();

    /**
     * Resolves and caches all particles and sounds once when the Bukkit server registry is online.
     * Safe no-op in headless tests when {@code Bukkit.getServer() == null}.
     */
    public static void init() {
        blockParticle = resolveParticle("block", "BLOCK", "BLOCK_CRACK");
        happyParticle = resolveParticle("happy_villager", "HAPPY_VILLAGER", "VILLAGER_HAPPY");
        sweepParticle = resolveParticle("sweep_attack", "SWEEP_ATTACK");
        critParticle = resolveParticle("crit", "CRIT");
        puffParticle = resolveParticle("poof", "POOF", "CLOUD", "EXPLOSION_NORMAL");

        stonePlaceSound = resolveSound("block.stone.place", "BLOCK_STONE_PLACE");
        stoneBreakSound = resolveSound("block.stone.break", "BLOCK_STONE_BREAK");
        woodPlaceSound = resolveSound("block.wood.place", "BLOCK_WOOD_PLACE");
        woodBreakSound = resolveSound("block.wood.break", "BLOCK_WOOD_BREAK");
        grassPlaceSound = resolveSound("block.grass.place", "BLOCK_GRASS_PLACE");
        hoeTillSound = resolveSound("item.hoe.till", "ITEM_HOE_TILL");
        cropBreakSound = resolveSound("block.crop.break", "BLOCK_CROP_BREAK");
        attackSweepSound = resolveSound("entity.player.attack.sweep", "ENTITY_PLAYER_ATTACK_SWEEP");
    }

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

    private static Particle resolveParticle(String mcKey, String... candidateNames) {
        if (Bukkit.getServer() != null && mcKey != null) {
            try {
                Particle p = Registry.PARTICLE_TYPE.get(NamespacedKey.minecraft(mcKey));
                if (p != null) return p;
            } catch (Throwable ignored) {}
        }
        for (String name : candidateNames) {
            try {
                return Particle.valueOf(name);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static Sound resolveSound(String mcKey, String... fieldCandidates) {
        if (Bukkit.getServer() != null && mcKey != null) {
            try {
                Sound s = Registry.SOUNDS.get(NamespacedKey.minecraft(mcKey));
                if (s != null) return s;
            } catch (Throwable ignored) {}
        }
        for (String name : fieldCandidates) {
            try {
                Object val = Sound.class.getField(name).get(null);
                if (val instanceof Sound s) return s;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    /**
     * Spawns block-break / block-crack particles safely across Paper 1.20.4 and 1.21+.
     */
    public static void spawnBlockBreakParticles(Location loc, org.bukkit.block.data.BlockData data, int count, double ox, double oy, double oz) {
        if (loc == null || loc.getWorld() == null || blockParticle == null || data == null) return;
        try {
            loc.getWorld().spawnParticle(blockParticle, loc, count, ox, oy, oz, data);
        } catch (Throwable ignored) {}
    }

    /**
     * Spawns happy villager / success growth particles safely across Paper 1.20.4 and 1.21+.
     */
    public static void spawnHappyParticles(Location loc, int count, double ox, double oy, double oz, double speed) {
        if (loc == null || loc.getWorld() == null || happyParticle == null) return;
        try {
            loc.getWorld().spawnParticle(happyParticle, loc, count, ox, oy, oz, speed);
        } catch (Throwable ignored) {}
    }

    /**
     * Spawns combat attack sweep + crit particles safely across Paper 1.20.4 and 1.21+.
     */
    public static void spawnCombatAttackParticles(Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        if (sweepParticle != null) {
            try {
                loc.getWorld().spawnParticle(sweepParticle, loc, 1, 0.0, 0.0, 0.0, 0.0);
            } catch (Throwable ignored) {}
        }
        if (critParticle != null) {
            try {
                loc.getWorld().spawnParticle(critParticle, loc, 6, 0.25, 0.25, 0.25, 0.05);
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Spawns summon puff particles safely across Paper 1.20.4 and 1.21+.
     */
    public static void spawnPuffParticles(Location loc, int count, double ox, double oy, double oz, double speed) {
        if (loc == null || loc.getWorld() == null || puffParticle == null) return;
        try {
            loc.getWorld().spawnParticle(puffParticle, loc, count, ox, oy, oz, speed);
        } catch (Throwable ignored) {}
    }

    /**
     * Plays a cached {@link Sound} if resolved for the active server version.
     */
    public static void playCachedSound(Location loc, Sound sound, float volume, float pitch) {
        if (loc == null || loc.getWorld() == null || sound == null) return;
        try {
            loc.getWorld().playSound(loc, sound, volume, pitch);
        } catch (Throwable ignored) {}
    }

    public static Particle getBlockParticle() { return blockParticle; }
    public static Particle getHappyParticle() { return happyParticle; }
    public static Particle getSweepParticle() { return sweepParticle; }
    public static Particle getPuffParticle() { return puffParticle; }

    public static Sound getStonePlaceSound() { return stonePlaceSound; }
    public static Sound getStoneBreakSound() { return stoneBreakSound; }
    public static Sound getWoodPlaceSound() { return woodPlaceSound; }
    public static Sound getWoodBreakSound() { return woodBreakSound; }
    public static Sound getGrassPlaceSound() { return grassPlaceSound; }
    public static Sound getHoeTillSound() { return hoeTillSound; }
    public static Sound getCropBreakSound() { return cropBreakSound; }
    public static Sound getAttackSweepSound() { return attackSweepSound; }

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
