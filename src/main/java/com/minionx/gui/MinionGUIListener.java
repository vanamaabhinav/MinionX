package com.minionx.gui;

import com.minionx.quarantine.QuarantineManager;
import com.minionx.listener.MinionStorageListener;

import com.minionx.MinionX;
import com.minionx.api.*;
import com.minionx.core.CollectionCommandHandler;
import com.minionx.core.Minion;
import com.minionx.hook.ProtectionHookManager;
import com.minionx.hook.SkillHook;
import com.minionx.item.MinionItemFactory;
import com.minionx.util.ColorUtil;
import com.minionx.util.FeatureToggle;
import com.minionx.util.UpgradeCostHelper;
import com.minionx.visual.MinionHologram;
import com.minionx.visual.MinionVisual;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import com.minionx.storage.MinionStorage;
import com.minionx.storage.DatabaseStorage;

/**
 * Handles clicks and interactions inside the Minion GUI.
 * Supports multi-item fuel stacking, one-time use fuel destruction toggle,
 * swift shift-click equipping, and smooth Bedrock/Java inventory navigation.
 */
public class MinionGUIListener implements Listener {

    private final Map<UUID, Long> clickDebounce = new java.util.concurrent.ConcurrentHashMap<>();

    @EventHandler
    public void onInventoryClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof MinionHolder holder) {
            clickDebounce.remove(event.getPlayer().getUniqueId());
            Minion minion = holder.getMinion();
            if (minion != null && MinionX.getInstance() != null && MinionX.getInstance().getMinionStorage() != null) {
                com.minionx.storage.DatabaseStorage.MinionSnapshot snap = com.minionx.storage.DatabaseStorage.MinionSnapshot.fromMinion(minion);
                MinionX.getInstance().getMinionStorage().submitMutation(snap, minion.getStateRevision());
                MinionX.getInstance().getMinionStorage().flushPendingMutationsAsync();
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder() instanceof MinionHolder)
                && !(event.getInventory().getHolder() instanceof MinionLayoutHolder)) {
            return;
        }

        // Cancel drag if it touches any top inventory slots (0 - 53)
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < 54) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof MinionLayoutHolder layoutHolder) {
            if (!(event.getWhoClicked() instanceof Player player)) return;
            event.setCancelled(true);
            int rawSlot = event.getRawSlot();
            if (rawSlot < 0 || rawSlot >= 54) return;
            Minion minion = layoutHolder.getMinion();
            if (minion == null) return;
            if (!ProtectionHookManager.canAccessMinion(player, minion)) {
                player.closeInventory();
                String msg = MinionX.getInstance().getMessage("no-island-access-permission", "&cYou do not have permission to access this minion!");
                ColorUtil.sendMessage(player, msg);
                return;
            }
            if (rawSlot == MinionLayoutGUI.SLOT_BACK) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
                MinionGUI.open(player, minion);
            } else if (minion.getWorkingRadius() >= 3 && rawSlot == MinionLayoutGUI.SLOT_PAN_NORTH) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                MinionLayoutGUI.open(player, minion, MinionLayoutHolder.ViewportSlice.NORTH);
            } else if (minion.getWorkingRadius() >= 3 && rawSlot == MinionLayoutGUI.SLOT_PAN_CENTER) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                MinionLayoutGUI.open(player, minion, MinionLayoutHolder.ViewportSlice.CENTER);
            } else if (minion.getWorkingRadius() >= 3 && rawSlot == MinionLayoutGUI.SLOT_PAN_SOUTH) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                MinionLayoutGUI.open(player, minion, MinionLayoutHolder.ViewportSlice.SOUTH);
            }
            return;
        }

        if (!(event.getInventory().getHolder() instanceof MinionHolder holder)) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        long now = System.currentTimeMillis();
        Long lastClick = clickDebounce.get(player.getUniqueId());
        if (lastClick != null && (now - lastClick) < 75L) {
            event.setCancelled(true);
            return;
        }
        clickDebounce.put(player.getUniqueId(), now);

        Minion minion = holder.getMinion();
        if (minion == null) return;

        // Verify island / region access permission
        if (!ProtectionHookManager.canAccessMinion(player, minion)) {
            event.setCancelled(true);
            player.closeInventory();
            String msg = MinionX.getInstance().getMessage("no-island-access-permission", "&cYou do not have permission to access this minion!");
            ColorUtil.sendMessage(player, msg);
            return;
        }

        int slot = event.getRawSlot();

        // 1. Bottom Player Inventory Click (slot >= 54)
        if (slot >= 54) {
            if (event.isShiftClick()) {
                ItemStack clicked = event.getCurrentItem();
                if (clicked == null || clicked.getType() == Material.AIR) {
                    event.setCancelled(false);
                    return;
                }

                // Shift-click Fuel item -> auto-deposit into fuel socket
                CustomFuel fuel = FuelRegistry.fromItemStack(clicked);
                if (fuel != null && FeatureToggle.isFuelsEnabled()) {
                    event.setCancelled(true);
                    handleFuelDeposit(player, minion, clicked, clicked.getAmount());
                    return;
                }

                // Shift-click Upgrade item -> auto-equip into first free upgrade slot OR automated shipping if auto-seller
                CustomUpgrade upgrade = UpgradeRegistry.fromItemStack(clicked);
                if (upgrade != null) {
                    if (upgrade.isAutoSeller()) {
                        if (FeatureToggle.isShippingEnabled()) {
                            event.setCancelled(true);
                            handleShippingShiftClick(player, minion, clicked, upgrade);
                            return;
                        }
                    } else if (FeatureToggle.isUpgradesEnabled()) {
                        event.setCancelled(true);
                        handleUpgradeShiftClick(player, minion, clicked, upgrade);
                        return;
                    }
                }

                // Shift-click Skin item -> auto-apply into skin slot
                String skinId = com.minionx.item.MinionItemFactory.getSkinId(clicked);
                if (skinId != null && FeatureToggle.isSkinsEnabled()) {
                    event.setCancelled(true);
                    handleSkinApply(player, minion, clicked, skinId);
                    return;
                }

                // Prevent arbitrary player items from being shift-clicked into the virtual Minion GUI (Issue 7 & 10)
                event.setCancelled(true);
                return;
            } else {
                // Allow normal item movement/pickup in player's own inventory
                event.setCancelled(false);
                return;
            }
        }

        // Click is within top minion GUI (0 <= slot <= 53)
        event.setCancelled(true);

        // Ideal Layout (Slot 3) -> Open visual 54-slot Blueprint Showcase GUI
        if (slot == MinionGUIConfig.getIdealLayoutSlot()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
            MinionLayoutGUI.open(player, minion);
            return;
        }

        // Next Tier Info (Slot 5)
        if (slot == MinionGUIConfig.getNextTierSlot()) {
            int nextTier = minion.getTier() + 1;
            if (nextTier > minion.getMaxTier()) {
                ColorUtil.sendMessage(player, "&cThis minion is already at the maximum tier (" + MinionTier.toRoman(minion.getMaxTier()) + ")!");
            } else {
                List<UpgradeCostHelper.Requirement> reqs = UpgradeCostHelper.getRequirements(minion);
                if (reqs.size() == 1) {
                    UpgradeCostHelper.Requirement req = reqs.get(0);
                    ColorUtil.sendMessage(player, "&e[Next Tier] Upgrade to Tier " + MinionTier.toRoman(nextTier) + " requires: &a" + req.getRequiredAmount() + "x " + req.getDisplayName() + " &7(Use Quick-Upgrade below!)");
                } else {
                    ColorUtil.sendMessage(player, "&e[Next Tier] Upgrade to Tier " + MinionTier.toRoman(nextTier) + " requires:");
                    for (UpgradeCostHelper.Requirement r : reqs) {
                        player.sendMessage(ColorUtil.color("&7 - &a" + r.getRequiredAmount() + "x " + r.getDisplayName()));
                    }
                }
            }
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
            return;
        }

        // Automated Shipping Slot Click (Slot 28)
        if (slot == MinionGUIConfig.getAutomatedShippingSlot()) {
            if (!FeatureToggle.isShippingEnabled()) return;
            handleShippingSlotClick(player, minion, event);
            return;
        }

        // Collect All Items & Claim Stored XP
        if (slot == MinionGUIConfig.getCollectAllSlot()) {
            handleCollectAll(player, minion);
            return;
        }

        // Quick-Upgrade Minion Tier
        if (slot == MinionGUIConfig.getUpgradeTierSlot()) {
            handleUpgrade(player, minion);
            return;
        }

        // Pickup Minion
        if (slot == MinionGUIConfig.getPickupSlot()) {
            handlePickup(player, minion);
            return;
        }

        // Fuel Slot Click
        if (slot == MinionGUIConfig.getFuelSlot()) {
            if (!FeatureToggle.isFuelsEnabled()) return;
            handleFuelSlot(player, minion, event);
            return;
        }

        // Upgrade Slot 1 Click
        if (slot == MinionGUIConfig.getUpgrade1Slot()) {
            if (!FeatureToggle.isUpgradesEnabled()) return;
            handleUpgradeSlot(player, minion, 1, event);
            return;
        }

        // Upgrade Slot 2 Click
        if (slot == MinionGUIConfig.getUpgrade2Slot()) {
            if (!FeatureToggle.isUpgradesEnabled()) return;
            handleUpgradeSlot(player, minion, 2, event);
            return;
        }

        // Minion Skin Slot Click
        if (slot == MinionGUIConfig.getSkinSlot()) {
            if (!FeatureToggle.isSkinsEnabled()) return;
            handleSkinSlot(player, minion, event);
            return;
        }

        // Storage Slot Clicks (Slots 21-25, 30-34, 39-43)
        int storageIndex = MinionGUIConfig.getStorageIndex(slot);
        if (storageIndex >= 0) {
            handleStorageSlotClick(player, minion, storageIndex);
        }
    }

    private void handleSkinSlot(Player player, Minion minion, org.bukkit.event.inventory.InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();
        String skinId = com.minionx.item.MinionItemFactory.getSkinId(cursor);

        if (skinId != null) {
            // Apply skin from cursor
            handleSkinApply(player, minion, cursor, skinId);
            return;
        }

        // Click with empty hand on active skin -> retrieve skin
        if (minion.hasSkin()) {
            if (player.getInventory().firstEmpty() == -1) {
                ColorUtil.sendMessage(player, "&cYour inventory is full! Make space to retrieve the minion skin.");
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }
            MinionSkin oldSkin = minion.getSkin();
            minion.setSkinId(null);
            ItemStack skinItem = com.minionx.item.MinionItemFactory.createSkinItem(oldSkin);
            giveOrDrop(player, skinItem);
            com.minionx.visual.MinionVisual.spawnOrUpdate(minion);
            MinionGUI.open(player, minion);
            ColorUtil.sendMessage(player, "&aRemoved &d" + oldSkin.getDisplayName() + " &afrom minion!");
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);
        } else {
            ColorUtil.sendMessage(player, "&7Place a Minion Skin into this slot to transform your minion's appearance!");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.2f);
        }
    }

    private void handleSkinApply(Player player, Minion minion, ItemStack skinItem, String skinId) {
        MinionSkin newSkin = MinionSkinRegistry.get(skinId);
        if (newSkin == null) return;

        // If minion already has a skin, return old skin first
        if (minion.hasSkin()) {
            if (player.getInventory().firstEmpty() == -1 && skinItem.getAmount() > 1) {
                ColorUtil.sendMessage(player, "&cYour inventory is full! Make space to receive the previous minion skin.");
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }
            MinionSkin oldSkin = minion.getSkin();
            ItemStack oldItem = com.minionx.item.MinionItemFactory.createSkinItem(oldSkin);
            giveOrDrop(player, oldItem);
        }

        minion.setSkinId(skinId);
        skinItem.setAmount(skinItem.getAmount() - 1);
        com.minionx.visual.MinionVisual.spawnOrUpdate(minion);
        MinionGUI.open(player, minion);
        ColorUtil.sendMessage(player, "&aApplied &d" + newSkin.getDisplayName() + " &ato minion!");
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.0f, 1.2f);
    }

    private void handleCollectAll(Player player, Minion minion) {
        if (!minion.tryAcquireTransaction()) {
            ColorUtil.sendMessage(player, "&cMinion is busy. Please try again.");
            return;
        }
        try {
            if (QuarantineManager.isQuarantined() && !QuarantineManager.canBypass(player)) {
                ColorUtil.sendMessage(player, "&c[Quarantine] Item collection is disabled during emergency quarantine mode!");
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }
            if (minion.getInventory().isEmpty() && minion.getStorageContents().isEmpty() && minion.getShippingCoins() <= 0) {
                ColorUtil.sendMessage(player, "&cYour minion has no items to collect!");
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }

            // Check if player has any room at all
            if (player.getInventory().firstEmpty() == -1 && !hasStackableRoom(player, minion)) {
                String fullMsg = MinionX.getInstance().getMessage("inventory-full", "&cYour inventory is full! Make space to collect items.");
                ColorUtil.sendMessage(player, fullMsg);
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }

            // Fire MinionCollectionEvent
            com.minionx.api.event.MinionCollectionEvent collectEvent = new com.minionx.api.event.MinionCollectionEvent(
                    player, minion, minion.getInventory(), minion.getStoredXp());
            org.bukkit.Bukkit.getPluginManager().callEvent(collectEvent);
            if (collectEvent.isCancelled()) {
                return;
            }

            int collectedCount = 0;
            boolean anyLeftover = false;

            // 1. Collect from minion internal inventory
            List<ItemStack> remainingInv = new ArrayList<>();
            for (ItemStack item : minion.getInventory()) {
                if (item == null || item.getType() == Material.AIR) continue;
                int originalAmount = item.getAmount();
                Material itemType = item.getType();
                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
                int delivered = originalAmount;
                if (!leftover.isEmpty()) {
                    anyLeftover = true;
                    int remaining = 0;
                    for (ItemStack left : leftover.values()) {
                        remaining += left.getAmount();
                    }
                    delivered = originalAmount - remaining;
                    ItemStack remStack = item.clone();
                    remStack.setAmount(remaining);
                    remainingInv.add(remStack);
                }
                if (delivered > 0) {
                    collectedCount += delivered;
                    CollectionCommandHandler.executeCollectionCommands(player, minion, itemType, delivered);
                    com.minionx.hook.CollectionsHook.recordCollection(player, minion, itemType, delivered);
                }
            }
            minion.getInventory().clear();
            minion.getInventory().addAll(remainingInv);

            // 2. Collect from linked minion storage chest
            List<ItemStack> remainingStore = new ArrayList<>();
            for (ItemStack item : minion.getStorageContents()) {
                if (item == null || item.getType() == Material.AIR) continue;
                int originalAmount = item.getAmount();
                Material itemType = item.getType();
                HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
                int delivered = originalAmount;
                if (!leftover.isEmpty()) {
                    anyLeftover = true;
                    int remaining = 0;
                    for (ItemStack left : leftover.values()) {
                        remaining += left.getAmount();
                    }
                    delivered = originalAmount - remaining;
                    ItemStack remStack = item.clone();
                    remStack.setAmount(remaining);
                    remainingStore.add(remStack);
                }
                if (delivered > 0) {
                    collectedCount += delivered;
                    CollectionCommandHandler.executeCollectionCommands(player, minion, itemType, delivered);
                    com.minionx.hook.CollectionsHook.recordCollection(player, minion, itemType, delivered);
                }
            }
            minion.getStorageContents().clear();
            minion.getStorageContents().addAll(remainingStore);

            // 3. Collect coins from Automated Shipping hopper
            if (minion.getShippingCoins() > 0) {
                collectShippingCoinsSafely(player, minion);
            }

            minion.wakeUp();
            if (minion.getState() == MinionState.FULL && !anyLeftover) {
                minion.setState(MinionState.IDLE);
                // Advance timing anchor so paused time is never credited
                minion.setLastActionTime(System.currentTimeMillis());
            }
            MinionHologram.updateHologram(minion);
            MinionVisual.spawnOrUpdate(minion);

            int xp = minion.claimStoredXp();
            if (xp > 0) {
                player.giveExp(xp);
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
            }

            grantSkillRewards(player, minion, collectedCount);

            String template = MinionX.getInstance().getMessage("collected", "&aCollected %amount% items and &e+%xp% XP &afrom your minion!");
            String msg = template.replace("%amount%", String.valueOf(collectedCount)).replace("%xp%", String.valueOf(xp));
            ColorUtil.sendMessage(player, msg);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);

            if (anyLeftover) {
                ColorUtil.sendMessage(player, "&eSome items could not fit in your inventory and remain safely inside the minion.");
            }

            minion.advanceStateRevision();
            MinionGUI.open(player, minion);
        } finally {
            minion.releaseTransaction();
        }
    }

    private void handleShippingSlotClick(Player player, Minion minion, InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();

        // 1. If a shipping hopper is currently equipped:
        if (minion.getShippingId() != null) {
            if (event.isShiftClick()) {
                CustomUpgrade hopper = minion.getShippingUpgrade();
                if (hopper != null && player.getInventory().firstEmpty() == -1) {
                    ColorUtil.sendMessage(player, "&cYour inventory is full! Make space to retrieve the hopper.");
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    return;
                }
                minion.setShippingId(null);

                // Collect accumulated coins
                if (minion.getShippingCoins() > 0) {
                    collectShippingCoinsSafely(player, minion);
                }

                if (hopper != null) {
                    giveOrDrop(player, MinionItemFactory.createUpgradeItem(hopper));
                    ColorUtil.sendMessage(player, "&aRemoved Automated Shipping hopper (&f" + hopper.getDisplayName() + "&a)!");
                }
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);
                MinionGUI.open(player, minion);
                return;
            } else {
                // Regular click: collect coins
                if (minion.getShippingCoins() > 0) {
                    collectShippingCoinsSafely(player, minion);
                    player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
                    MinionGUI.open(player, minion);
                    return;
                } else {
                    ColorUtil.sendMessage(player, "&7No coins accumulated yet! Overflow items will automatically sell for coins when storage is full.");
                    ColorUtil.sendMessage(player, "&7Shift-Click this slot to retrieve your hopper.");
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
                    return;
                }
            }
        }

        // 2. If no hopper equipped, check if cursor holds an auto-seller hopper:
        if (cursor != null && !cursor.getType().isAir()) {
            String upId = MinionItemFactory.getUpgradeId(cursor);
            CustomUpgrade upgrade = upId != null ? UpgradeRegistry.get(upId) : null;
            if (upgrade != null && upgrade.isAutoSeller()) {
                minion.setShippingId(upId);
                cursor.setAmount(cursor.getAmount() - 1);
                player.setItemOnCursor(cursor.getAmount() > 0 ? cursor : null);

                ColorUtil.sendMessage(player, "&aEquipped &f" + upgrade.getDisplayName() + " &ain Automated Shipping!");
                player.playSound(player.getLocation(), Sound.BLOCK_CHEST_LOCKED, 1.0f, 1.2f);
                MinionGUI.open(player, minion);
                return;
            }
        }

        ColorUtil.sendMessage(player, "&e[Automated Shipping] Place a Budget Hopper or Enchanted Hopper here to auto-sell overflow items!");
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
    }

    private void handleUpgrade(Player player, Minion minion) {
        int currentTier = minion.getTier();
        if (currentTier >= minion.getMaxTier()) {
            String maxMsg = MinionX.getInstance().getMessage("already-max-tier", "&cThis minion is already at maximum tier (%tier%)!")
                    .replace("%tier%", MinionTier.toRoman(minion.getMaxTier()));
            ColorUtil.sendMessage(player, maxMsg);
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        List<UpgradeCostHelper.Requirement> reqs = UpgradeCostHelper.getRequirements(minion);

        if (!UpgradeCostHelper.hasAllRequirements(player, reqs)) {
            if (reqs.size() == 1) {
                UpgradeCostHelper.Requirement req = reqs.get(0);
                String template = MinionX.getInstance().getMessage("not-enough-items", "&cYou need %cost%x %material% to upgrade to Tier %tier%!");
                String msg = template.replace("%cost%", String.valueOf(req.getRequiredAmount()))
                        .replace("%material%", req.getDisplayName())
                        .replace("%tier%", MinionTier.toRoman(currentTier + 1));
                ColorUtil.sendMessage(player, msg);
            } else {
                ColorUtil.sendMessage(player, "&cMissing required items to upgrade to Tier " + MinionTier.toRoman(currentTier + 1) + ":");
                for (UpgradeCostHelper.Requirement req : reqs) {
                    int have = UpgradeCostHelper.countMatchingItems(player, req);
                    if (have < req.getRequiredAmount()) {
                        int needed = req.getRequiredAmount() - have;
                        player.sendMessage(ColorUtil.color("&7 - &c" + needed + "x more " + req.getDisplayName()));
                    }
                }
            }
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        // Fire MinionUpgradeEvent
        com.minionx.api.event.MinionUpgradeEvent upgradeEvent = new com.minionx.api.event.MinionUpgradeEvent(
                player, minion, currentTier, currentTier + 1);
        org.bukkit.Bukkit.getPluginManager().callEvent(upgradeEvent);
        if (upgradeEvent.isCancelled()) {
            return;
        }

        UpgradeCostHelper.removeAllRequirements(player, reqs);
        minion.setTier(currentTier + 1);

        MinionHologram.updateHologram(minion);
        MinionVisual.spawnOrUpdate(minion);

        String template = MinionX.getInstance().getMessage("upgraded", "&aUpgraded to %minion% %tier%!");
        String msg = template.replace("%minion%", ColorUtil.formatMinionTitle(minion.getDisplayName()))
                .replace("%tier%", MinionTier.toRoman(minion.getTier()));
        ColorUtil.sendMessage(player, msg);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);

        MinionGUI.open(player, minion);
    }

    private void handlePickup(Player player, Minion minion) {
        if (!ProtectionHookManager.canPickupMinion(player, minion)) {
            String ownerName = minion.getOwnerId() != null ? Bukkit.getOfflinePlayer(minion.getOwnerId()).getName() : "Unknown";
            String msg = (MinionX.getInstance() != null
                    ? MinionX.getInstance().getMessage("cannot-pickup-coop",
                    "&cYou cannot pick up this minion! Only the minion owner (%owner%) or an admin can pick it up.")
                    : "&cYou cannot pick up this minion! Only the owner or an admin can pick it up.")
                    .replace("%owner%", ownerName != null ? ownerName : "Unknown");
            ColorUtil.sendMessage(player, msg);
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        player.closeInventory();

        if (!minion.tryAcquireTransaction()) {
            ColorUtil.sendMessage(player, "&cMinion is busy. Please try again.");
            return;
        }

        // 1. Anti-dupe check: verify minion is still registered
        if (MinionX.getInstance().getMinionManager().getMinionById(minion.getMinionId()) == null) {
            minion.releaseTransaction();
            return;
        }

        // Check if minion is undergoing automated shipping payout
        MinionStorage storage = MinionX.getInstance() != null ? MinionX.getInstance().getMinionStorage() : null;
        if (storage != null && storage.isPayoutActive(minion.getMinionId())) {
            ColorUtil.sendMessage(player, "&cCannot pick up minion while automated shipping payout is in progress.");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            minion.releaseTransaction();
            return;
        }

        if (storage != null && storage.isQuarantined(minion.getMinionId())) {
            ColorUtil.sendMessage(player, "&cCannot pick up minion: this minion is quarantined due to an unresolved transaction.");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            minion.releaseTransaction();
            return;
        }

        // Anti-loss check: require automated shipping coins to be collected before pickup
        if (minion.getClaimableShippingCoins() >= 0.0001) {
            ColorUtil.sendMessage(player, "&cPlease collect your accumulated Automated Shipping coins before picking up this minion.");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            minion.releaseTransaction();
            return;
        }

        if (QuarantineManager.isQuarantined() && !QuarantineManager.canBypass(player)) {
            ColorUtil.sendMessage(player, "&c[Quarantine] Minion pickup is disabled during emergency quarantine mode!");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            minion.releaseTransaction();
            return;
        }

        // Fire MinionPickupEvent
        com.minionx.api.event.MinionPickupEvent pickupEvent = new com.minionx.api.event.MinionPickupEvent(player, minion);
        org.bukkit.Bukkit.getPluginManager().callEvent(pickupEvent);
        if (pickupEvent.isCancelled()) {
            minion.releaseTransaction();
            return;
        }

        // 2. Preflight: Collect all candidate items that must be transferred to player
        List<ItemStack> itemsToTransfer = new ArrayList<>();

        // Placeable minion item
        ItemStack minionItem;
        if (minion.getCustomDefinitionId() != null) {
            MinionDefinition def = MinionRegistry.get(minion.getCustomDefinitionId());
            minionItem = MinionItemFactory.createCustomMinionItem(def, minion.getTier(), minion.getTotalHarvested());
        } else {
            minionItem = MinionItemFactory.createMinionItem(minion.getType(), minion.getTier(), minion.getTotalHarvested());
        }
        if (minionItem != null) itemsToTransfer.add(minionItem);

        // Equipped upgrades
        if (minion.getCustomUpgrade1() != null) {
            itemsToTransfer.add(MinionItemFactory.createUpgradeItem(minion.getCustomUpgrade1()));
        }
        if (minion.getCustomUpgrade2() != null) {
            itemsToTransfer.add(MinionItemFactory.createUpgradeItem(minion.getCustomUpgrade2()));
        }

        // Shipping upgrade
        if (minion.getShippingUpgrade() != null) {
            itemsToTransfer.add(MinionItemFactory.createUpgradeItem(minion.getShippingUpgrade()));
        }

        // Skin
        if (minion.hasSkin()) {
            itemsToTransfer.add(MinionItemFactory.createSkinItem(minion.getSkin()));
        }

        // Fuel
        if (minion.isFuelActive()) {
            CustomFuel fuel = minion.getCustomFuel();
            if (fuel != null) {
                if (fuel.isPermanent()) {
                    itemsToTransfer.add(MinionItemFactory.createFuelItem(fuel));
                } else {
                    boolean destroyOnRemoval = MinionX.getInstance().getConfig()
                            .getBoolean("settings.destroy-temporary-fuel-on-removal", true);
                    if (!destroyOnRemoval) {
                        itemsToTransfer.add(MinionItemFactory.createFuelItem(fuel));
                    }
                }
            }
        }

        // Linked storage chest item
        if (minion.hasLinkedStorage()) {
            CustomMinionStorage st = minion.getLinkedStorage();
            if (st != null) {
                itemsToTransfer.add(MinionItemFactory.createStorageItem(st));
            }
        }

        // Internal inventory items
        for (ItemStack item : minion.getInventory()) {
            if (item != null && item.getType() != Material.AIR) {
                itemsToTransfer.add(item.clone());
            }
        }

        // Linked storage contents
        for (ItemStack item : minion.getStorageContents()) {
            if (item != null && item.getType() != Material.AIR) {
                itemsToTransfer.add(item.clone());
            }
        }

        // 3. Preflight capacity check across ALL candidate items
        if (!canHoldAll(player.getInventory(), itemsToTransfer)) {
            ColorUtil.sendMessage(player, "&cYour inventory cannot hold all items from this minion! Make room before picking it up.");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            minion.releaseTransaction();
            return;
        }

        // 4. Validate and serialize escrow payload
        List<String> serializedPayload = new ArrayList<>();
        for (ItemStack stack : itemsToTransfer) {
            YamlConfiguration yc = new YamlConfiguration();
            yc.set("item", stack);
            serializedPayload.add(com.minionx.util.MinionPayloadUtil.escapeItemPayload(yc.saveToString()));
        }
        int storedXp = minion.getStoredXp();
        String rawPayloadStr = String.join(";;;ITEM;;;", serializedPayload);
        String payloadStr = (storedXp > 0) ? "XP:" + storedXp + ";;;PAYLOAD:::" + rawPayloadStr : rawPayloadStr;

        // 5. Phase 1: Atomic Minion Removal & Escrow Commit (MINION_REMOVED) dispatched asynchronously
        String operationId = UUID.randomUUID().toString();
        UUID minionId = minion.getMinionId();
        UUID playerUuid = player.getUniqueId();
        long stateRevision = minion.getStateRevision();

        if (storage == null) {
            minion.releaseTransaction();
            return;
        }

        try {
            storage.getPersistenceExecutor().submit(() -> {
                DatabaseStorage.PickupRemovalResult removalResult;
                try {
                    // Ensure the minion snapshot is synced to persistence before executing atomic removal
                    com.minionx.storage.DatabaseStorage.MinionSnapshot snap = com.minionx.storage.DatabaseStorage.MinionSnapshot.fromMinion(minion);
                    storage.submitMutation(snap, stateRevision);
                    storage.flushPendingMutationsSync();

                    removalResult = storage.executePickupRemoval(
                            operationId,
                            minionId,
                            playerUuid,
                            stateRevision,
                            payloadStr
                    );
                } catch (Throwable t) {
                    removalResult = DatabaseStorage.PickupRemovalResult.UNKNOWN_OUTCOME;
                }
                DatabaseStorage.PickupRemovalResult finalRemovalResult = removalResult;

                Runnable onServerThread = () -> {
                    try {
                        if (finalRemovalResult != DatabaseStorage.PickupRemovalResult.COMMITTED_NOW &&
                            finalRemovalResult != DatabaseStorage.PickupRemovalResult.ALREADY_COMMITTED_MINION_REMOVED) {
                            if (finalRemovalResult == DatabaseStorage.PickupRemovalResult.ALREADY_DELIVERY_ATTEMPTED) {
                                if (player.isOnline()) ColorUtil.sendMessage(player, "&cPickup delivery is already in progress or attempted.");
                            } else if (finalRemovalResult == DatabaseStorage.PickupRemovalResult.ALREADY_COMPLETED) {
                                if (player.isOnline()) ColorUtil.sendMessage(player, "&eThis minion pickup has already been completed.");
                            } else if (finalRemovalResult == DatabaseStorage.PickupRemovalResult.UNKNOWN_OUTCOME) {
                                if (player.isOnline()) ColorUtil.sendMessage(player, "&cPickup transaction outcome is uncertain. Minion has been quarantined pending reconciliation.");
                            } else {
                                if (player.isOnline()) ColorUtil.sendMessage(player, "&cFailed to initiate secure pickup transaction. Please try again.");
                            }
                            minion.releaseTransaction();
                            return;
                        }

                        // Clean up runtime visual and manager entities immediately upon confirmed removal
                        if (MinionX.getInstance() != null && MinionX.getInstance().getMinionManager() != null) {
                            MinionX.getInstance().getMinionManager().unregister(minion);
                        }
                        MinionVisual.remove(minion);
                        MinionHologram.remove(minion);
                        if (minion.hasLinkedStorage()) {
                            MinionStorageListener.removeStorageOnMinionRemoval(minion, false);
                        }

                        // 6. Phase 2: Claim Delivery Attempt asynchronously
                        storage.getPersistenceExecutor().submit(() -> {
                            boolean claimed = false;
                            try {
                                claimed = storage.claimDeliveryAttempt(operationId);
                            } catch (Throwable t) {
                                claimed = false;
                            }
                            boolean finalClaimed = claimed;

                            Runnable onClaimComplete = () -> {
                                try {
                                    if (!finalClaimed) {
                                        storage.quarantineMinion(minionId);
                                        storage.getPersistenceExecutor().submit(() -> {
                                            try {
                                                storage.updatePendingOperationState(operationId, "DELIVERY_CLAIM_FAILED", payloadStr);
                                            } catch (Exception ignored) {}
                                        });
                                        if (player.isOnline()) {
                                            ColorUtil.sendMessage(player, "&cPickup delivery attempt claim failed. Your minion items are safely held in escrow (Operation: " + operationId + "). Contact staff for recovery.");
                                        }
                                        return;
                                    }

                                    // Offline player protection: if player disconnected during async DB calls, do NOT deliver or consume XP!
                                    if (player == null || !player.isOnline()) {
                                        storage.quarantineMinion(minionId);
                                        storage.getPersistenceExecutor().submit(() -> {
                                            try {
                                                storage.updatePendingOperationState(
                                                        operationId, "DELIVERY_FAILED_OFFLINE", payloadStr);
                                            } catch (Exception ignored) {}
                                        });
                                        if (MinionX.getInstance() != null) {
                                            MinionX.getInstance().getLogger().warning("Pickup delivery aborted for " + minionId +
                                                    ": player disconnected. Items and " + storedXp + " XP preserved in operation " + operationId);
                                        }
                                        return;
                                    }

                                    List<ItemStack> leftoverItems = new ArrayList<>();
                                    List<ItemStack> deliveredItems = new ArrayList<>();
                                    for (ItemStack item : itemsToTransfer) {
                                        int origCount = item.getAmount();
                                        ItemStack itemClone = item.clone();
                                        HashMap<Integer, ItemStack> left = player.getInventory().addItem(itemClone);
                                        if (!left.isEmpty()) {
                                            leftoverItems.addAll(left.values());
                                            int leftoverCount = 0;
                                            for (ItemStack stack : left.values()) {
                                                if (stack != null) {
                                                    leftoverCount += stack.getAmount();
                                                }
                                            }
                                            int deliveredCount = origCount - leftoverCount;
                                            if (deliveredCount > 0) {
                                                ItemStack d = item.clone();
                                                d.setAmount(deliveredCount);
                                                deliveredItems.add(d);
                                            }
                                        } else {
                                            ItemStack d = item.clone();
                                            d.setAmount(origCount);
                                            deliveredItems.add(d);
                                        }
                                    }

                                    // 7. Phase 3: Explicit Delivery Confirmation / Leftover Quarantine
                                    if (leftoverItems.isEmpty()) {
                                        // Full delivery confirmed! Claim XP safely now that inventory delivery succeeded
                                        int xp = minion.claimStoredXp();
                                        if (xp > 0 && player.isOnline()) {
                                            player.giveExp(xp);
                                        }

                                        // Mark COMPLETED asynchronously and only remove pending operation if positively confirmed
                                        storage.getPersistenceExecutor().submit(() -> {
                                            boolean completed = false;
                                            try {
                                                completed = storage.completeDelivery(operationId);
                                            } catch (Throwable t) {
                                                completed = false;
                                            }
                                            if (completed) {
                                                try {
                                                    storage.removePendingOperation(operationId);
                                                } catch (Exception ignored) {}
                                            } else {
                                                // If completeDelivery fails, mark operation payload to record XP_GRANTED so recovery never double-grants!
                                                try {
                                                    String xpGrantedPayload = "XP_GRANTED:" + xp + ";;;PAYLOAD:::" + rawPayloadStr;
                                                    storage.updatePendingOperationState(operationId, "DELIVERY_ATTEMPTED", xpGrantedPayload);
                                                } catch (Exception ignored) {}
                                                if (MinionX.getInstance() != null) {
                                                    MinionX.getInstance().getLogger().warning("completeDelivery unconfirmed for operation " + operationId + ". Retaining recovery record with XP_GRANTED flag.");
                                                }
                                            }
                                        });
                                        if (player.isOnline()) {
                                            String pickupMsg = MinionX.getInstance().getMessage("picked-up", "&eYou picked up your %minion% Minion!")
                                                    .replace("%minion%", minion.getDisplayName())
                                                    .replace("%type%", minion.getDisplayName());
                                            ColorUtil.sendMessage(player, pickupMsg);
                                            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 0.8f);
                                        }
                                    } else {
                                        // Partial delivery: serialize leftovers and delivered items
                                        List<String> remPayload = new ArrayList<>();
                                        for (ItemStack rem : leftoverItems) {
                                            YamlConfiguration yc = new YamlConfiguration();
                                            yc.set("item", rem);
                                            remPayload.add(com.minionx.util.MinionPayloadUtil.escapeItemPayload(yc.saveToString()));
                                        }
                                        String leftoversStr = String.join(";;;ITEM;;;", remPayload);

                                        List<String> delPayload = new ArrayList<>();
                                        for (ItemStack del : deliveredItems) {
                                            YamlConfiguration yc = new YamlConfiguration();
                                            yc.set("item", del);
                                            delPayload.add(com.minionx.util.MinionPayloadUtil.escapeItemPayload(yc.saveToString()));
                                        }
                                        String deliveredStr = String.join(";;;ITEM;;;", delPayload);

                                        String leftoverPayloadWithXp = (storedXp > 0) ? "XP:" + storedXp + ";;;PAYLOAD:::" + leftoversStr : leftoversStr;
                                        storage.getPersistenceExecutor().submit(() -> {
                                            boolean updated = false;
                                            try {
                                                updated = storage.updatePendingOperationState(
                                                        operationId, "QUARANTINED_LEFTOVERS", leftoverPayloadWithXp);
                                            } catch (Throwable t) {
                                                updated = false;
                                            }
                                            boolean finalUpdated = updated;
                                            boolean fallbackPersisted = false;
                                            if (!finalUpdated) {
                                                // Failed to record leftovers: mark AMBIGUOUS_PARTIAL_DELIVERY with full ledger + XP!
                                                try {
                                                    String auditLedger = (storedXp > 0 ? "XP:" + storedXp + ";;;PAYLOAD:::" : "") +
                                                            "DELIVERED:::" + deliveredStr + ";;;LEFTOVER:::" + leftoversStr;
                                                    fallbackPersisted = storage.updatePendingOperationState(
                                                            operationId, "AMBIGUOUS_PARTIAL_DELIVERY", auditLedger);
                                                } catch (Exception ignored) {}
                                            }
                                            boolean finalFallbackPersisted = fallbackPersisted;
                                            Runnable onLeftoverResult = () -> {
                                                storage.quarantineMinion(minionId);
                                                if (finalUpdated) {
                                                    if (player.isOnline()) {
                                                        ColorUtil.sendMessage(player, "&eMinion picked up! Some items did not fit in your inventory and are safely held in escrow (Operation: " + operationId + ").");
                                                        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 0.8f);
                                                    }
                                                } else if (finalFallbackPersisted) {
                                                    if (player.isOnline()) {
                                                        ColorUtil.sendMessage(player, "&cCRITICAL: Some items did not fit and saving to escrow failed! Operation " + operationId + " is quarantined as AMBIGUOUS_PARTIAL_DELIVERY for administrator audit.");
                                                    }
                                                } else {
                                                    if (player.isOnline()) {
                                                        ColorUtil.sendMessage(player, "&cCRITICAL: Some items did not fit, saving to escrow failed, and emergency fallback write could not be confirmed! Operation " + operationId + " remains in unconfirmed ambiguous state with delivery blocked.");
                                                    }
                                                    if (MinionX.getInstance() != null) {
                                                        MinionX.getInstance().getLogger().severe("[MinionX Escrow Audit] CRITICAL: Pickup leftover persistence AND emergency fallback write both failed for op " + operationId);
                                                    }
                                                }
                                            };
                                            if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                                                Bukkit.getScheduler().runTask(MinionX.getInstance(), onLeftoverResult);
                                            } else {
                                                onLeftoverResult.run();
                                            }
                                        });
                                    }
                                } finally {
                                    minion.releaseTransaction();
                                }
                            };

                            if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                                Bukkit.getScheduler().runTask(MinionX.getInstance(), onClaimComplete);
                            } else {
                                onClaimComplete.run();
                            }
                        });
                    } catch (Throwable t) {
                        minion.releaseTransaction();
                    }
                };

                if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                    Bukkit.getScheduler().runTask(MinionX.getInstance(), onServerThread);
                } else {
                    onServerThread.run();
                }
            });
        } catch (Throwable t) {
            minion.releaseTransaction();
        }
    }

    private void collectShippingCoinsSafely(Player player, Minion minion) {
        double coins = minion.getClaimableShippingCoins();
        if (coins < 0.0001) return;
        double normalizedCoins = java.math.BigDecimal.valueOf(coins).setScale(4, java.math.RoundingMode.HALF_UP).doubleValue();
        if (normalizedCoins < 0.0001) return;

        if (!com.minionx.hook.EconomyHook.hasEconomy()) {
            ColorUtil.sendMessage(player, "&cNo Vault economy provider is active. Stored shipping coins remain safely preserved.");
            return;
        }

        MinionStorage storage = MinionX.getInstance() != null ? MinionX.getInstance().getMinionStorage() : null;
        if (storage == null) return;

        if (storage.isQuarantined(minion.getMinionId())) {
            ColorUtil.sendMessage(player, "&cCannot collect shipping coins: this minion is quarantined due to an unresolved transaction.");
            return;
        }

        // 1. Acquire main-thread payout lock
        if (!storage.acquirePayoutLock(minion.getMinionId())) {
            ColorUtil.sendMessage(player, "&cAutomated shipping payout is already in progress for this minion.");
            return;
        }

        // 2. Main-Thread State Ownership: capture pre-payout snapshot before reserving live balance
        long dbRev = minion.getStateRevision();
        com.minionx.storage.DatabaseStorage.MinionSnapshot prePayoutSnapshot =
                com.minionx.storage.DatabaseStorage.MinionSnapshot.fromMinion(minion);
        if (!minion.reserveClaimableCoins(normalizedCoins)) {
            storage.releasePayoutLock(minion.getMinionId());
            return;
        }

        String opId = "payout-" + UUID.randomUUID();
        UUID minionId = minion.getMinionId();
        UUID playerUuid = player.getUniqueId();

        // 3. Flush pre-payout snapshot and dispatch atomic reservation across YAML/SQLite/MySQL
        storage.getPersistenceExecutor().submit(() -> {
            DatabaseStorage.PayoutReservationResult reservationResult =
                    storage.syncPrePayoutAndReserveAtomic(prePayoutSnapshot, opId, minionId, playerUuid, normalizedCoins, dbRev);
            if (reservationResult == DatabaseStorage.PayoutReservationResult.UNKNOWN_OUTCOME) {
                // Ambiguous commit, attempted replay, or rollback failure: keep payout lock and retain reserved balance!
                Runnable quarantineNotify = () -> {
                    if (player.isOnline()) {
                        ColorUtil.sendMessage(player, "&cPayout ledger outcome is uncertain. Minion has been quarantined pending reconciliation.");
                    }
                };
                if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                    Bukkit.getScheduler().runTask(MinionX.getInstance(), quarantineNotify);
                } else {
                    quarantineNotify.run();
                }
                return;
            }

            if (reservationResult == DatabaseStorage.PayoutReservationResult.ALREADY_CONFIRMED) {
                // Payout was already completed previously: restore tentatively reserved live balance and release lock
                Runnable alreadyConfirmedTask = () -> {
                    minion.restoreReservedCoins();
                    storage.releasePayoutLock(minionId);
                    if (player.isOnline()) {
                        ColorUtil.sendMessage(player, "&eThis automated shipping payout has already been processed.");
                    }
                };
                if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                    Bukkit.getScheduler().runTask(MinionX.getInstance(), alreadyConfirmedTask);
                } else {
                    alreadyConfirmedTask.run();
                }
                return;
            }

            if (reservationResult == DatabaseStorage.PayoutReservationResult.FAILED_CONFIRMED_ROLLBACK) {
                // Reservation cleanly failed without modifying storage: restore live balance preserving revision
                Runnable restoreTask = () -> {
                    minion.restoreReservedCoins();
                    storage.releasePayoutLock(minionId);
                    if (player.isOnline()) {
                        ColorUtil.sendMessage(player, "&cFailed to secure payout ledger. Payout aborted.");
                    }
                };
                if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                    Bukkit.getScheduler().runTask(MinionX.getInstance(), restoreTask);
                } else {
                    restoreTask.run();
                }
                return;
            }

            // 4. Main-Thread: Invoke Vault API (Only reachable when reservationResult == RESERVED)
            Runnable vaultTask = () -> {
                com.minionx.hook.EconomyHook.PayoutResult result = com.minionx.hook.EconomyHook.hasEconomy()
                        ? com.minionx.hook.EconomyHook.depositWithResult(player, normalizedCoins)
                        : new com.minionx.hook.EconomyHook.PayoutResult(com.minionx.hook.EconomyHook.PayoutStatus.DEFINITIVE_FAILURE, "No economy provider");

                if (result.isSuccess()) {
                    minion.commitReservedCoins();
                    minion.ensureMinimumStateRevision(dbRev + 1);
                    storage.getPersistenceExecutor().submit(() -> {
                        boolean confirmed = false;
                        try {
                            confirmed = storage.confirmPayoutAtomic(opId, minionId);
                        } catch (Throwable t) {
                            confirmed = false;
                        }
                        boolean finalConfirmed = confirmed;
                        Runnable onConfirm = () -> {
                            if (finalConfirmed) {
                                storage.releasePayoutLock(minionId);
                                if (player.isOnline()) {
                                    ColorUtil.sendMessage(player, "&aCollected &6" + String.format("%,.1f", normalizedCoins) + " coins &afrom Automated Shipping!");
                                }
                            } else {
                                storage.quarantineMinion(minionId);
                                if (player.isOnline()) {
                                    ColorUtil.sendMessage(player, "&cPayment sent, but database confirmation could not be verified. Minion quarantined for safety.");
                                }
                            }
                        };
                        if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                            Bukkit.getScheduler().runTask(MinionX.getInstance(), onConfirm);
                        } else {
                            onConfirm.run();
                        }
                    });
                } else if (result.isDefinitiveFailure()) {
                    storage.getPersistenceExecutor().submit(() -> {
                        boolean rolledBack = false;
                        try {
                            rolledBack = storage.rollbackPayoutAtomic(opId, minionId, normalizedCoins);
                        } catch (Throwable t) {
                            rolledBack = false;
                        }
                        boolean finalRolledBack = rolledBack;
                        Runnable mainRestore = () -> {
                            if (finalRolledBack) {
                                minion.restoreReservedCoins();
                                minion.ensureMinimumStateRevision(dbRev + 2);
                                storage.releasePayoutLock(minionId);
                                if (player.isOnline()) {
                                    ColorUtil.sendMessage(player, "&cEconomy deposit failed (" + result.errorMessage() + "). Coins restored to minion.");
                                }
                            } else {
                                storage.quarantineMinion(minionId);
                                if (player.isOnline()) {
                                    ColorUtil.sendMessage(player, "&cEconomy deposit failed and database rollback could not be confirmed. Minion has been quarantined for administrator audit.");
                                }
                            }
                        };
                        if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                            Bukkit.getScheduler().runTask(MinionX.getInstance(), mainRestore);
                        } else {
                            mainRestore.run();
                        }
                    });
                } else {
                    // Ambiguous error or timeout: commit reserved coins (permanently deducted) and mark PAYOUT_AMBIGUOUS
                    minion.commitReservedCoins();
                    storage.quarantineMinion(minionId);
                    storage.getPersistenceExecutor().submit(() -> {
                        try {
                            storage.ambiguousPayoutAtomic(opId);
                        } catch (Throwable ignored) {}
                        Runnable onAmbiguous = () -> {
                            // Keep payout lock held; minion remains quarantined!
                            if (player.isOnline()) {
                                ColorUtil.sendMessage(player, "&cEconomy transaction was ambiguous. Payout locked and minion quarantined for administrator audit.");
                            }
                        };
                        if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                            Bukkit.getScheduler().runTask(MinionX.getInstance(), onAmbiguous);
                        } else {
                            onAmbiguous.run();
                        }
                    });
                }
            };

            if (MinionX.getInstance() != null && MinionX.getInstance().isEnabled()) {
                Bukkit.getScheduler().runTask(MinionX.getInstance(), vaultTask);
            } else {
                vaultTask.run();
            }
        });
    }

    public static boolean canHoldAll(org.bukkit.inventory.PlayerInventory inv, List<ItemStack> items) {
        if (items == null || items.isEmpty()) return true;
        ItemStack[] storage = inv.getStorageContents();
        ItemStack[] sim = new ItemStack[storage.length];
        for (int i = 0; i < storage.length; i++) {
            sim[i] = storage[i] != null ? storage[i].clone() : null;
        }

        for (ItemStack item : items) {
            if (item == null || item.getType() == Material.AIR) continue;
            ItemStack rem = item.clone();

            for (int i = 0; i < sim.length; i++) {
                if (sim[i] != null && sim[i].isSimilar(rem)) {
                    int space = sim[i].getMaxStackSize() - sim[i].getAmount();
                    if (space > 0) {
                        int toAdd = Math.min(space, rem.getAmount());
                        sim[i].setAmount(sim[i].getAmount() + toAdd);
                        rem.setAmount(rem.getAmount() - toAdd);
                        if (rem.getAmount() <= 0) break;
                    }
                }
            }

            if (rem.getAmount() > 0) {
                for (int i = 0; i < sim.length; i++) {
                    if (sim[i] == null || sim[i].getType() == Material.AIR) {
                        int toAdd = Math.min(rem.getMaxStackSize(), rem.getAmount());
                        ItemStack added = rem.clone();
                        added.setAmount(toAdd);
                        sim[i] = added;
                        rem.setAmount(rem.getAmount() - toAdd);
                        if (rem.getAmount() <= 0) break;
                    }
                }
            }

            if (rem.getAmount() > 0) {
                return false;
            }
        }
        return true;
    }

    private boolean hasStackableRoom(Player player, Minion minion) {
        for (ItemStack item : minion.getInventory()) {
            if (item != null && item.getType() != Material.AIR) {
                for (ItemStack pItem : player.getInventory().getStorageContents()) {
                    if (pItem != null && pItem.isSimilar(item) && pItem.getAmount() < pItem.getMaxStackSize()) {
                        return true;
                    }
                }
            }
        }
        for (ItemStack item : minion.getStorageContents()) {
            if (item != null && item.getType() != Material.AIR) {
                for (ItemStack pItem : player.getInventory().getStorageContents()) {
                    if (pItem != null && pItem.isSimilar(item) && pItem.getAmount() < pItem.getMaxStackSize()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void handleFuelSlot(Player player, Minion minion, InventoryClickEvent event) {
        ItemStack inHand = event.getCursor();
        if (inHand == null || inHand.getType() == Material.AIR) {
            inHand = player.getItemOnCursor();
        }
        CustomFuel fuel = FuelRegistry.fromItemStack(inHand);

        // A. Player has fuel item on cursor -> Deposit / Stack
        if (fuel != null) {
            int depositAmount = event.isRightClick() ? 1 : inHand.getAmount();
            handleFuelDeposit(player, minion, inHand, depositAmount);
            if (inHand.getAmount() <= 0) {
                player.setItemOnCursor(new ItemStack(Material.AIR));
            } else {
                player.setItemOnCursor(inHand);
            }
            return;
        }

        // B. Cursor is empty (AIR) -> Retrieve / Remove active fuel
        if (minion.isFuelActive()) {
            CustomFuel currentFuel = minion.getCustomFuel();
            if (currentFuel == null) {
                minion.setFuel((CustomFuel) null);
                MinionGUI.open(player, minion);
                return;
            }

            if (currentFuel.isPermanent()) {
                minion.setFuel((CustomFuel) null);
                giveOrDrop(player, MinionItemFactory.createFuelItem(currentFuel));
                ColorUtil.sendMessage(player, "&eRemoved " + currentFuel.getDisplayName() + " &efuel from minion.");
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);
                MinionGUI.open(player, minion);
                return;
            }

            // Temporary fuel removal
            boolean destroyOnRemoval = MinionX.getInstance().getConfig()
                    .getBoolean("settings.destroy-temporary-fuel-on-removal", true);

            if (destroyOnRemoval) {
                minion.setFuel((CustomFuel) null);
                String template = MinionX.getInstance().getMessage("fuel-burned-out", "&cThe active %fuel% burned out and was consumed!");
                ColorUtil.sendMessage(player, template.replace("%fuel%", currentFuel.getDisplayName()));
                player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 1.0f, 1.2f);
            } else {
                minion.setFuel((CustomFuel) null);
                giveOrDrop(player, MinionItemFactory.createFuelItem(currentFuel));
                ColorUtil.sendMessage(player, "&eRemoved " + currentFuel.getDisplayName() + " &efuel from minion.");
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);
            }

            MinionGUI.open(player, minion);
        }
    }

    private void handleFuelDeposit(Player player, Minion minion, ItemStack fuelItem, int amount) {
        CustomFuel fuel = FuelRegistry.fromItemStack(fuelItem);
        if (fuel == null || amount <= 0) return;

        if (fuel.isPermanent()) {
            if (minion.isFuelPermanent()) {
                String msg = MinionX.getInstance().getMessage("cannot-stack-permanent-fuel", "&cThis minion already has permanent fuel installed!");
                ColorUtil.sendMessage(player, msg);
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }

            handlePreviousFuelRemoval(player, minion);
            consumeItem(fuelItem, 1);
            minion.setFuel(fuel, 1);
            ColorUtil.sendMessage(player, "&aEquipped " + fuel.getDisplayName() + " &a(Permanent)! Speed boosted by +" + (int) (fuel.getSpeedBuff() * 100) + "%.");
            player.playSound(player.getLocation(), Sound.BLOCK_BREWING_STAND_BREW, 1.0f, 1.2f);
            MinionGUI.open(player, minion);
            return;
        }

        int actualDeposit = Math.min(amount, fuelItem.getAmount());
        if (actualDeposit <= 0) return;

        // If minion already has same active temporary fuel -> extend duration!
        if (minion.isFuelActive() && minion.getFuelId() != null && minion.getFuelId().equalsIgnoreCase(fuel.getId())) {
            minion.extendFuel(fuel, actualDeposit);
            consumeItem(fuelItem, actualDeposit);

            String template = MinionX.getInstance().getMessage("fuel-extended", "&aAdded &f%amount%x %fuel%&a! Fuel duration extended to &e%time%&a.");
            String msg = template.replace("%amount%", String.valueOf(actualDeposit))
                    .replace("%fuel%", fuel.getDisplayName())
                    .replace("%time%", minion.getFormattedFuelTimeRemaining());
            ColorUtil.sendMessage(player, msg);
            player.playSound(player.getLocation(), Sound.BLOCK_BREWING_STAND_BREW, 1.0f, 1.2f);
            MinionGUI.open(player, minion);
            return;
        }

        // Different fuel or empty slot -> install new fuel
        handlePreviousFuelRemoval(player, minion);
        consumeItem(fuelItem, actualDeposit);
        minion.setFuel(fuel, actualDeposit);

        String template = MinionX.getInstance().getMessage("fuel-extended", "&aEquipped &f%amount%x %fuel%&a! Total duration: &e%time%&a.");
        String msg = template.replace("%amount%", String.valueOf(actualDeposit))
                .replace("%fuel%", fuel.getDisplayName())
                .replace("%time%", minion.getFormattedFuelTimeRemaining());
        ColorUtil.sendMessage(player, msg);
        player.playSound(player.getLocation(), Sound.BLOCK_BREWING_STAND_BREW, 1.0f, 1.2f);
        MinionGUI.open(player, minion);
    }

    private void handlePreviousFuelRemoval(Player player, Minion minion) {
        if (!minion.isFuelActive()) return;
        CustomFuel oldFuel = minion.getCustomFuel();
        if (oldFuel == null) return;

        if (oldFuel.isPermanent()) {
            giveOrDrop(player, MinionItemFactory.createFuelItem(oldFuel));
            ColorUtil.sendMessage(player, "&eReturned previous " + oldFuel.getDisplayName() + " &eto your inventory.");
        } else {
            boolean destroyOnRemoval = MinionX.getInstance().getConfig()
                    .getBoolean("settings.destroy-temporary-fuel-on-removal", true);
            if (destroyOnRemoval) {
                String template = MinionX.getInstance().getMessage("fuel-burned-out", "&cThe previous %fuel% burned out and was consumed!");
                ColorUtil.sendMessage(player, template.replace("%fuel%", oldFuel.getDisplayName()));
                player.playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 1.2f);
            } else {
                giveOrDrop(player, MinionItemFactory.createFuelItem(oldFuel));
            }
        }
    }

    private void handleUpgradeShiftClick(Player player, Minion minion, ItemStack clicked, CustomUpgrade upgrade) {
        if (upgrade == null) return;

        if (upgrade.isAutoSeller()) {
            handleShippingShiftClick(player, minion, clicked, upgrade);
            return;
        }

        if (!isStackableUpgrade(upgrade) && hasSameUpgradeEquipped(minion, upgrade, -1)) {
            ColorUtil.sendMessage(player, "&cThis minion already has this unique upgrade equipped!");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        if (upgrade.getAreaExpansion() > 0 && minion.getLocation() != null) {
            int targetSlot = minion.getCustomUpgrade1() == null ? 1 : (minion.getCustomUpgrade2() == null ? 2 : 0);
            if (targetSlot > 0) {
                int otherExp = (targetSlot == 1 ? (minion.getCustomUpgrade2() != null ? minion.getCustomUpgrade2().getAreaExpansion() : 0)
                                                : (minion.getCustomUpgrade1() != null ? minion.getCustomUpgrade1().getAreaExpansion() : 0));
                int prospectiveRadius = Math.min(FeatureToggle.getMaxWorkingRadius(), 2 + otherExp + upgrade.getAreaExpansion());
                if (!ProtectionHookManager.canPlaceMinion(player, minion.getLocation(), prospectiveRadius)) {
                    int dim = prospectiveRadius * 2 + 1;
                    ColorUtil.sendMessage(player, "&cCannot equip expander! The expanded operational area (" + dim + "x" + dim + ") reaches into a protected region.");
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    return;
                }
            }
        }

        if (minion.getCustomUpgrade1() == null) {
            consumeItem(clicked, 1);
            minion.setUpgrade1(upgrade);
            ColorUtil.sendMessage(player, "&aEquipped " + upgrade.getDisplayName() + "!");
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.8f, 1.5f);
            MinionGUI.open(player, minion);
        } else if (minion.getCustomUpgrade2() == null) {
            consumeItem(clicked, 1);
            minion.setUpgrade2(upgrade);
            ColorUtil.sendMessage(player, "&aEquipped " + upgrade.getDisplayName() + "!");
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.8f, 1.5f);
            MinionGUI.open(player, minion);
        } else {
            ColorUtil.sendMessage(player, "&cUpgrade slots are full!");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
        }
    }

    private void handleShippingShiftClick(Player player, Minion minion, ItemStack clicked, CustomUpgrade upgrade) {
        if (minion.getShippingId() == null) {
            consumeItem(clicked, 1);
            minion.setShippingId(upgrade.getId());
            ColorUtil.sendMessage(player, "&aEquipped &f" + upgrade.getDisplayName() + " &ain Automated Shipping!");
            player.playSound(player.getLocation(), Sound.BLOCK_CHEST_LOCKED, 1.0f, 1.2f);
            MinionGUI.open(player, minion);
        } else {
            ColorUtil.sendMessage(player, "&cAutomated Shipping slot is already occupied!");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
        }
    }

    private void consumeItem(ItemStack item, int amount) {
        if (item.getAmount() <= amount) {
            item.setAmount(0);
        } else {
            item.setAmount(item.getAmount() - amount);
        }
    }

    private void handleUpgradeSlot(Player player, Minion minion, int slotNum, InventoryClickEvent event) {
        ItemStack inHand = event.getCursor();
        if (inHand == null || inHand.getType() == Material.AIR) {
            inHand = player.getItemOnCursor();
        }

        CustomUpgrade upgrade = UpgradeRegistry.fromItemStack(inHand);

        // A. Installing upgrade from cursor
        if (upgrade != null) {
            if (upgrade.isAutoSeller()) {
                ColorUtil.sendMessage(player, "&cAuto-Sellers (Hoppers) must be placed in the Automated Shipping slot (Slot 28)!");
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }

            if (!isStackableUpgrade(upgrade) && hasSameUpgradeEquipped(minion, upgrade, slotNum)) {
                ColorUtil.sendMessage(player, "&cThis minion already has this unique upgrade equipped!");
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                return;
            }

            if (upgrade.getAreaExpansion() > 0 && minion.getLocation() != null) {
                int otherExp = (slotNum == 1 ? (minion.getCustomUpgrade2() != null ? minion.getCustomUpgrade2().getAreaExpansion() : 0)
                                             : (minion.getCustomUpgrade1() != null ? minion.getCustomUpgrade1().getAreaExpansion() : 0));
                int prospectiveRadius = Math.min(FeatureToggle.getMaxWorkingRadius(), 2 + otherExp + upgrade.getAreaExpansion());
                if (!ProtectionHookManager.canPlaceMinion(player, minion.getLocation(), prospectiveRadius)) {
                    int dim = prospectiveRadius * 2 + 1;
                    ColorUtil.sendMessage(player, "&cCannot equip expander! The expanded operational area (" + dim + "x" + dim + ") reaches into a protected region.");
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                    return;
                }
            }

            CustomUpgrade previous = slotNum == 1 ? minion.getCustomUpgrade1() : minion.getCustomUpgrade2();
            if (previous != null) {
                giveOrDrop(player, MinionItemFactory.createUpgradeItem(previous));
                ColorUtil.sendMessage(player, "&eReturned previous " + previous.getDisplayName() + " &eto your inventory.");
            }

            if (slotNum == 1) minion.setUpgrade1(upgrade);
            else minion.setUpgrade2(upgrade);

            if (inHand.getAmount() > 1) {
                inHand.setAmount(inHand.getAmount() - 1);
                player.setItemOnCursor(inHand);
            } else {
                player.setItemOnCursor(new ItemStack(Material.AIR));
            }

            ColorUtil.sendMessage(player, "&aEquipped " + upgrade.getDisplayName() + "!");
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.8f, 1.5f);
            MinionGUI.open(player, minion);
            return;
        }

        // B. Cursor empty -> Removing existing upgrade
        CustomUpgrade current = slotNum == 1 ? minion.getCustomUpgrade1() : minion.getCustomUpgrade2();
        if (current != null) {
            if (slotNum == 1) minion.setUpgrade1((CustomUpgrade) null);
            else minion.setUpgrade2((CustomUpgrade) null);

            giveOrDrop(player, MinionItemFactory.createUpgradeItem(current));
            ColorUtil.sendMessage(player, "&eRemoved " + current.getDisplayName() + ".");
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);
            MinionGUI.open(player, minion);
        }
    }

    private void handleStorageSlotClick(Player player, Minion minion, int listIndex) {
        if (listIndex >= 0 && listIndex < minion.getInventory().size()) {
            ItemStack item = minion.getInventory().remove(listIndex);
            int amount = item.getAmount();
            Material itemType = item.getType();

            HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
            for (ItemStack left : leftover.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
            CollectionCommandHandler.executeCollectionCommands(player, minion, itemType, amount);
            com.minionx.hook.CollectionsHook.recordCollection(player, minion, itemType, amount);

            int xp = minion.claimStoredXp();
            if (xp > 0) {
                player.giveExp(xp);
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
            }

            grantSkillRewards(player, minion, amount);

            minion.wakeUp();
            if (minion.getState() == MinionState.FULL) {
                minion.setState(MinionState.IDLE);
                minion.setLastActionTime(System.currentTimeMillis());
            }
            MinionHologram.updateHologram(minion);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);
            MinionGUI.open(player, minion);
        }
    }

    private void grantSkillRewards(Player player, Minion minion, int amount) {
        String typeId = minion.getCustomDefinitionId() != null
                ? minion.getCustomDefinitionId()
                : (minion.getType() != null ? minion.getType().name().toLowerCase() : "cobblestone");
        String skill = MinionX.getInstance().getConfig().getString("skill-rewards.types." + typeId + ".skill");
        double xpPer = MinionX.getInstance().getConfig().getDouble("skill-rewards.types." + typeId + ".xp-per-item", 0.0);
        if (skill != null && xpPer > 0) {
            SkillHook.addSkillXp(player, skill, xpPer * amount);
        }
    }

    private boolean isStackableUpgrade(CustomUpgrade upgrade) {
        if (upgrade == null) return false;
        for (CustomUpgrade.UpgradeBehavior b : upgrade.getBehaviors()) {
            if (isExclusiveBehavior(b)) {
                return false;
            }
        }
        return true;
    }

    private boolean hasSameUpgradeEquipped(Minion minion, CustomUpgrade upgrade, int targetSlot) {
        if (minion == null || upgrade == null) return false;
        String id = upgrade.getId();
        if (targetSlot != 1) {
            CustomUpgrade u1 = minion.getCustomUpgrade1();
            if (u1 != null) {
                if (u1.getId().equalsIgnoreCase(id)) return true;
                for (CustomUpgrade.UpgradeBehavior b : upgrade.getBehaviors()) {
                    if (isExclusiveBehavior(b) && u1.hasBehavior(b)) {
                        return true;
                    }
                }
            }
        }
        if (targetSlot != 2) {
            CustomUpgrade u2 = minion.getCustomUpgrade2();
            if (u2 != null) {
                if (u2.getId().equalsIgnoreCase(id)) return true;
                for (CustomUpgrade.UpgradeBehavior b : upgrade.getBehaviors()) {
                    if (isExclusiveBehavior(b) && u2.hasBehavior(b)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isExclusiveBehavior(CustomUpgrade.UpgradeBehavior b) {
        return b == CustomUpgrade.UpgradeBehavior.AUTO_SMELTER
                || b == CustomUpgrade.UpgradeBehavior.COMPACTOR
                || b == CustomUpgrade.UpgradeBehavior.SUPER_COMPACTOR;
    }

    private void giveOrDrop(Player player, ItemStack item) {
        if (player == null || item == null || item.getType() == Material.AIR) return;
        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
        for (ItemStack left : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
    }
}
