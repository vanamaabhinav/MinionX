package com.minionx.core.tick;

import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.listener.MinionStorageListener;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.block.TileState;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * Pure, stateless block safety, storage protection, spacing, and ground/soil predicates
 * shared across minion tick handlers.
 */
public final class MinionWorkSafety {

    private MinionWorkSafety() {
    }

    public static boolean isNeverOverwriteMinerBlock(Material type) {
        if (type == null) {
            return true;
        }
        if (type == Material.TORCH || type == Material.WALL_TORCH
                || type == Material.RAIL
                || type == Material.LEVER
                || type == Material.REDSTONE_WIRE || type == Material.REPEATER
                || type == Material.COMPARATOR || type == Material.TRIPWIRE
                || type == Material.TRIPWIRE_HOOK || type == Material.DAYLIGHT_DETECTOR
                || type == Material.OBSERVER || type == Material.SCULK_SENSOR
                || type == Material.CALIBRATED_SCULK_SENSOR || type == Material.LIGHTNING_ROD) {
            return true;
        }
        String name = type.name();
        return name.endsWith("_TORCH")
                || name.endsWith("_WALL_TORCH")
                || name.endsWith("_SIGN")
                || name.endsWith("_RAIL")
                || name.endsWith("_BUTTON")
                || name.endsWith("_CARPET")
                || name.endsWith("_PRESSURE_PLATE");
    }

    public static boolean isAdjacentToTreeOrSapling(Block block, List<Block> saplings, List<Block> logs) {
        return isWithinTreeSpacing(block, saplings, logs, 1);
    }

    public static boolean isWithinTreeSpacing(Block block, List<Block> saplings, List<Block> logs,
            int exclusionRadius) {
        if (block == null) {
            return false;
        }
        int radius = Math.max(1, exclusionRadius);
        int bx = block.getX();
        int bz = block.getZ();

        if (saplings != null) {
            for (Block s : saplings) {
                if (s == null) {
                    continue;
                }
                if (s.getWorld() != null && !s.getWorld().equals(block.getWorld())) {
                    continue;
                }
                if (Math.abs(s.getX() - bx) <= radius && Math.abs(s.getZ() - bz) <= radius) {
                    return true;
                }
            }
        }

        if (logs != null) {
            for (Block l : logs) {
                if (l == null) {
                    continue;
                }
                if (l.getWorld() != null && !l.getWorld().equals(block.getWorld())) {
                    continue;
                }
                if (Math.abs(l.getX() - bx) <= radius && Math.abs(l.getZ() - bz) <= radius) {
                    return true;
                }
            }
        }

        return false;
    }

    public static boolean isReplaceableGroundCover(Material mat) {
        if (mat == null) {
            return false;
        }
        String name = mat.name();
        return mat == Material.SHORT_GRASS || mat == Material.TALL_GRASS || mat == Material.FERN
                || mat == Material.LARGE_FERN || mat == Material.DEAD_BUSH || mat == Material.SNOW
                || name.equals("GRASS");
    }

    public static boolean isSoilStatic(Material mat) {
        return mat == Material.DIRT || mat == Material.GRASS_BLOCK || mat == Material.COARSE_DIRT
                || mat == Material.PODZOL || mat == Material.ROOTED_DIRT || mat == Material.MOSS_BLOCK;
    }

    public static boolean isTillable(Material mat) {
        return mat == Material.DIRT || mat == Material.GRASS_BLOCK
                || mat == Material.COARSE_DIRT || mat == Material.ROOTED_DIRT
                || mat == Material.PODZOL;
    }

    public static boolean isValidFruitGround(Material mat) {
        return mat == Material.DIRT || mat == Material.GRASS_BLOCK
                || mat == Material.COARSE_DIRT || mat == Material.ROOTED_DIRT
                || mat == Material.PODZOL || mat == Material.MOSS_BLOCK;
    }

    public static boolean isValidCaneGround(Block ground) {
        if (ground == null) {
            return false;
        }
        Material groundMat = ground.getType();
        return (groundMat == Material.DIRT || groundMat == Material.GRASS_BLOCK
                || groundMat == Material.SAND || groundMat == Material.RED_SAND)
                && hasAdjacentWater(ground);
    }

    public static boolean hasAdjacentWater(Block ground) {
        if (ground == null) {
            return false;
        }
        for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST }) {
            if (ground.getRelative(face).getType() == Material.WATER) {
                return true;
            }
        }
        return false;
    }

    public static boolean isStorageBlock(Block block, Minion minion, MinionManager minionManager) {
        if (block == null) {
            return false;
        }
        if (minion != null && minion.hasLinkedStorage() && minion.getLinkedStorageLocation() != null) {
            Location sLoc = minion.getLinkedStorageLocation();
            if (block.getWorld() != null && block.getWorld().equals(sLoc.getWorld())
                    && block.getX() == sLoc.getBlockX()
                    && block.getY() == sLoc.getBlockY()
                    && block.getZ() == sLoc.getBlockZ()) {
                return true;
            }
        }
        if (minionManager != null && minionManager.isStorageBlock(block.getLocation())) {
            return true;
        }
        if (Bukkit.getServer() != null) {
            if (block.getState() instanceof TileState tile
                    && tile.getPersistentDataContainer().has(
                            MinionStorageListener.STORAGE_BLOCK_KEY,
                            PersistentDataType.BYTE)) {
                return true;
            }
            if (minionManager != null
                    && block.getState() instanceof Chest chest
                    && chest.getInventory().getHolder() instanceof DoubleChest doubleChest) {
                Location otherHalf = MinionStorageListener.resolveOtherDoubleChestHalf(doubleChest,
                        block.getLocation());
                if (otherHalf != null && minionManager.isStorageBlock(otherHalf)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isStorageClearanceBlocked(Block block, Minion minion, MinionManager minionManager) {
        if (block == null) {
            return true;
        }
        if (isStorageBlock(block, minion, minionManager)) {
            return true;
        }
        Block below = block.getRelative(BlockFace.DOWN);
        Material belowType = below.getType();
        if (belowType == Material.CHEST || belowType == Material.TRAPPED_CHEST || belowType == Material.ENDER_CHEST) {
            return true;
        }
        return belowType != Material.BARREL && isStorageBlock(below, minion, minionManager);
    }

    public static boolean isMinionOccupiedBlock(Block block, MinionManager minionManager) {
        if (block == null || minionManager == null) {
            return false;
        }
        return minionManager.getMinionAt(block.getLocation()) != null
                || minionManager.getMinionAt(block.getRelative(BlockFace.DOWN).getLocation()) != null;
    }

    public static boolean isUnsafeSpotForMinionWork(Block block, Minion minion, MinionManager minionManager) {
        return isStorageClearanceBlocked(block, minion, minionManager)
                || isMinionOccupiedBlock(block, minionManager);
    }

    public static boolean hasOrthogonalCactusObstruction(Block target, Minion minion, MinionManager minionManager) {
        if (target == null) {
            return true;
        }
        for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST }) {
            Block neighbor = target.getRelative(face);
            if (!neighbor.getType().isAir()
                    || isStorageBlock(neighbor, minion, minionManager)
                    || isMinionOccupiedBlock(neighbor, minionManager)) {
                return true;
            }
        }
        return false;
    }
}
