package com.minionx.core.tick;

import com.minionx.api.BonusDropEntry;
import com.minionx.api.CustomUpgrade;
import com.minionx.api.MinionDefinition;
import com.minionx.api.MinionUpgradeType;
import com.minionx.api.event.MinionHarvestEvent;
import com.minionx.core.CompressionManager;
import com.minionx.core.Minion;
import com.minionx.util.FeatureToggle;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles harvest drop resolution, auto-smelt transformation, spreading bonus rolls,
 * XP accounting, and {@link MinionHarvestEvent} dispatch.
 */
public final class MinionDropPipeline {

    private MinionDropPipeline() {
    }

    public static ItemStack determineDropItem(Minion minion, MinionDefinition def) {
        ItemStack drop = def.getExactDropItem();
        if (hasAutoSmelter(minion)) {
            return CompressionManager.applyAutoSmelt(drop);
        }
        return drop;
    }

    public static void awardHarvest(Minion minion, MinionDefinition def, int harvestCount, int xpPerCount) {
        awardCustomDropList(minion, def, def.rollDrops(harvestCount), harvestCount, xpPerCount);
    }

    public static void awardCustomDropList(Minion minion, MinionDefinition def, List<ItemStack> rolled,
            int harvestCount, int xpPerCount) {
        boolean hasSmelter = hasAutoSmelter(minion);

        List<ItemStack> finalDrops = new ArrayList<>();
        for (ItemStack item : rolled) {
            ItemStack drop = item.clone();
            if (hasSmelter) {
                drop = CompressionManager.applyAutoSmelt(drop);
            }
            finalDrops.add(drop);
        }

        if (FeatureToggle.isUpgradesEnabled()) {
            addSpreadingDrops(minion.getCustomUpgrade1(), finalDrops);
            addSpreadingDrops(minion.getCustomUpgrade2(), finalDrops);
        }

        int totalXp = (xpPerCount > 0 ? xpPerCount : 1) * harvestCount;

        MinionHarvestEvent event = new MinionHarvestEvent(minion, finalDrops, totalXp);
        if (Bukkit.getServer() != null) {
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return;
            }
        }

        for (ItemStack item : event.getDrops()) {
            minion.addItem(item);
        }
        minion.incrementHarvested(harvestCount);
        minion.addStoredXp(event.getXpGained());
    }

    private static boolean hasAutoSmelter(Minion minion) {
        return minion.hasUpgrade(MinionUpgradeType.AUTO_SMELTER)
                || minion.hasUpgradeBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SMELTER);
    }

    private static void addSpreadingDrops(CustomUpgrade upgrade, List<ItemStack> finalDrops) {
        if (upgrade == null || !upgrade.isSpreading()) {
            return;
        }
        for (BonusDropEntry b : upgrade.getSpreadingItems()) {
            if (Math.random() < b.getChance()) {
                finalDrops.add(b.createItemStack());
            }
        }
    }
}
