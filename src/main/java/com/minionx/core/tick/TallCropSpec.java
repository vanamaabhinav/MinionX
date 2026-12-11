package com.minionx.core.tick;

import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Specification object parameterizing tall vertical crop behavior (Sugar Cane and Cactus)
 * cleanly without boolean flag branches.
 */
public record TallCropSpec(
        Material cropMaterial,
        Predicate<Block> groundPredicate,
        BiPredicate<Block, Minion> spotPredicate,
        BiPredicate<Block, Minion> growthSegmentPredicate,
        int maxHeight) {

    public static TallCropSpec sugarCane() {
        return new TallCropSpec(
                Material.SUGAR_CANE,
                MinionWorkSafety::isValidCaneGround,
                (base, minion) -> true,
                (segment, minion) -> true,
                3);
    }

    public static TallCropSpec cactus(MinionManager minionManager) {
        return new TallCropSpec(
                Material.CACTUS,
                ground -> {
                    Material gm = ground.getType();
                    return gm == Material.SAND || gm == Material.RED_SAND;
                },
                (base, minion) -> {
                    int cx = (minion != null && minion.getLocation() != null) ? minion.getLocation().getBlockX() : 0;
                    int cz = (minion != null && minion.getLocation() != null) ? minion.getLocation().getBlockZ() : 0;
                    return Math.abs((base.getX() - cx) + (base.getZ() - cz)) % 2 == 0
                            && !MinionWorkSafety.hasOrthogonalCactusObstruction(base, minion, minionManager);
                },
                (segment, minion) -> !MinionWorkSafety.hasOrthogonalCactusObstruction(segment, minion, minionManager),
                3);
    }
}
