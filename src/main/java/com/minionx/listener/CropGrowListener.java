package com.minionx.listener;

import com.minionx.MinionX;
import com.minionx.api.MinionDefinition;
import com.minionx.core.MinionManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.LeavesDecayEvent;

import java.util.function.Supplier;

/**
 * Protects minion standing locations and storage chests from crop growth/spread,
 * keeps Hypixel-style unwatered farmland and daylight mushroom spots stable,
 * and prevents vanilla leaf decay from littering items under active foraging minion canopies.
 */
public class CropGrowListener implements Listener {

    private final Supplier<MinionManager> managerSupplier;

    public CropGrowListener() {
        this(() -> MinionX.getInstance() != null ? MinionX.getInstance().getMinionManager() : null);
    }

    public CropGrowListener(Supplier<MinionManager> managerSupplier) {
        this.managerSupplier = managerSupplier;
    }

    private MinionManager getManager() {
        return managerSupplier != null ? managerSupplier.get() : null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockGrow(BlockGrowEvent event) {
        if (isProtectedMinionBlock(event.getBlock(), event.getNewState().getType())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockSpread(BlockSpreadEvent event) {
        if (isProtectedMinionBlock(event.getBlock(), event.getNewState().getType())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLeavesDecay(LeavesDecayEvent event) {
        MinionManager manager = getManager();
        if (manager != null && manager.isTrackedTreeBlock(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockFade(BlockFadeEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.FARMLAND || event.getNewState().getType() != Material.DIRT) {
            return;
        }
        MinionManager manager = getManager();
        if (manager == null) {
            return;
        }
        if (manager.findFarmingMinionCoveringBlock(block.getLocation(), -1, CropGrowListener::usesHypixelFarmland) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPhysics(BlockPhysicsEvent event) {
        Block block = event.getBlock();
        Material type = block.getType();
        if (type != Material.RED_MUSHROOM && type != Material.BROWN_MUSHROOM) {
            return;
        }
        Material below = block.getRelative(BlockFace.DOWN).getType();
        if (!isValidMushroomSoil(below)) {
            return;
        }
        MinionManager manager = getManager();
        if (manager == null) {
            return;
        }
        if (manager.findFarmingMinionCoveringBlock(block.getLocation(), 0,
                CropGrowListener::isMushroomMinion) != null) {
            event.setCancelled(true);
        }
    }

    private static boolean usesHypixelFarmland(MinionDefinition def) {
        Material target = def.getTargetBlock();
        return target == Material.WHEAT || target == Material.CARROTS || target == Material.CARROT
                || target == Material.POTATOES || target == Material.POTATO || target == Material.BEETROOTS
                || target == Material.PUMPKIN || target == Material.MELON
                || target == Material.PUMPKIN_STEM || target == Material.MELON_STEM;
    }

    private static boolean isMushroomMinion(MinionDefinition def) {
        Material target = def.getTargetBlock();
        return "mushroom".equalsIgnoreCase(def.getId())
                || target == Material.RED_MUSHROOM || target == Material.BROWN_MUSHROOM;
    }

    private static boolean isValidMushroomSoil(Material mat) {
        return mat == Material.PODZOL || mat == Material.MYCELIUM
                || mat == Material.DIRT || mat == Material.GRASS_BLOCK || mat == Material.COARSE_DIRT;
    }

    private boolean isProtectedMinionBlock(Block block, Material newType) {
        if (block == null || block.getWorld() == null) return false;

        // Check if the growing/spreading block is pumpkin or melon fruit
        if (newType == Material.PUMPKIN || newType == Material.MELON || newType == Material.CARVED_PUMPKIN
                || newType == Material.ATTACHED_PUMPKIN_STEM || newType == Material.ATTACHED_MELON_STEM) {
            MinionManager manager = getManager();
            if (manager == null) return false;

            Location loc = block.getLocation();

            // 1. Minion center standing feet block
            if (manager.getMinionAt(loc) != null) {
                return true;
            }

            // 2. Minion torso / head block (one block above standing point)
            Location below = loc.clone().subtract(0, 1, 0);
            if (manager.getMinionAt(below) != null) {
                return true;
            }

            // 3. Minion linked storage chest block and non-barrel lid clearance (Y + 1)
            if (manager.isStorageBlock(loc)) {
                return true;
            }
            if (manager.isStorageBlock(below) && block.getRelative(0, -1, 0).getType() != Material.BARREL) {
                return true;
            }
        }
        return false;
    }
}
