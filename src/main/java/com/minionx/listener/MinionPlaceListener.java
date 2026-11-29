package com.minionx.listener;

import com.minionx.quarantine.QuarantineManager;
import org.bukkit.block.TileState;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import com.minionx.MinionX;
import com.minionx.api.MinionType;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.core.PlayerLimitManager;
import com.minionx.hook.ProtectionHookManager;
import com.minionx.item.MinionItemFactory;
import com.minionx.util.ColorUtil;
import com.minionx.visual.MinionHologram;
import com.minionx.visual.MinionVisual;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Handles placing a Minion item onto the ground in the world.
 * Enforces dynamic per-player placement limits, land claim security, and configurable messages.
 */
public class MinionPlaceListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        ItemStack item = event.getItem();
        if (item == null || item.getType() == Material.AIR) return;

        // Prevent placing minion skin heads into the world
        if (MinionItemFactory.getSkinId(item) != null) {
            event.setCancelled(true);
            Player player = event.getPlayer();
            player.sendMessage(ColorUtil.color("&cMinion skins cannot be placed as blocks! Apply skins inside the Minion GUI (Skin socket)."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        if (!MinionItemFactory.isMinionItem(item)) return;

        // Cancel vanilla block placement of player head
        event.setCancelled(true);

        Player player = event.getPlayer();

        // Check placement permissions
        if (!player.hasPermission("minionx.use") && !player.hasPermission("minionx.place")) {
            String noPermMsg = MinionX.getInstance().getMessage("no-permission", "&cYou do not have permission to place minions!");
            player.sendMessage(ColorUtil.color(noPermMsg));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        // Check Emergency Quarantine Mode
        if (QuarantineManager.isQuarantined() && !QuarantineManager.canBypass(player)) {
            player.sendMessage(ColorUtil.color("&c[Quarantine] Minion placement is disabled during emergency quarantine mode!"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }
        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null) return;

        FileConfiguration config = MinionX.getInstance().getConfig();

        // 1. Dynamic Per-Player Minion Limit Check
        PlayerLimitManager limitManager = MinionX.getInstance().getPlayerLimitManager();
        if (limitManager != null && !limitManager.canPlaceMore(player)) {
            int limit = limitManager.getEffectiveLimit(player);
            String limitMsg = MinionX.getInstance().getMessage("minion-limit-reached", "&cYou have reached your maximum minion limit of %limit%!")
                    .replace("%limit%", String.valueOf(limit));
            player.sendMessage(ColorUtil.color(limitMsg));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        // Placement target is the block directly above clicked block
        Block placeBlock = clickedBlock.getRelative(BlockFace.UP);
        if (!placeBlock.getType().isAir()) {
            String blockedMsg = MinionX.getInstance().getMessage("area-blocked", "&cCannot place minion here! The space above must be clear.");
            player.sendMessage(ColorUtil.color(blockedMsg));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        // Prevent placing multiple minions in the same block/slot
        Location targetLoc = placeBlock.getLocation();
        if (MinionX.getInstance().getMinionManager().getMinionAt(targetLoc) != null) {
            String occupiedMsg = MinionX.getInstance().getMessage("minion-already-exists", "&cThere is already a minion here! Only one minion may occupy a block.");
            player.sendMessage(ColorUtil.color(occupiedMsg));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        if (targetLoc.getWorld() != null) {
            for (org.bukkit.entity.Entity nearby : targetLoc.getWorld().getNearbyEntities(targetLoc.clone().add(0.5, 0.5, 0.5), 0.6, 0.6, 0.6)) {
                if (nearby instanceof org.bukkit.entity.ArmorStand as) {
                    if (as.getPersistentDataContainer().has(MinionVisual.MINION_ENTITY_KEY, org.bukkit.persistence.PersistentDataType.STRING)) {
                        String occupiedMsg = MinionX.getInstance().getMessage("minion-already-exists", "&cThere is already a minion here! Only one minion may occupy a block.");
                        player.sendMessage(ColorUtil.color(occupiedMsg));
                        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
                        return;
                    }
                }
            }
        }

        String customId = MinionItemFactory.getCustomMinionId(item);
        MinionType type = MinionItemFactory.getMinionType(item);
        int tier = MinionItemFactory.getMinionTier(item);
        int harvested = MinionItemFactory.getMinionHarvested(item);

        if (type == null && customId == null) {
            player.sendMessage(ColorUtil.color("&cInvalid minion item!"));
            return;
        }

        if (type == null) {
            type = MinionType.COBBLESTONE;
        }

        Location minionLoc = placeBlock.getLocation();
        minionLoc.setYaw(player.getLocation().getYaw() + 180f); // Face player

        Minion minion = new Minion(UUID.randomUUID(), player.getUniqueId(), type, tier, minionLoc);
        if (customId != null) {
            minion.setCustomDefinitionId(customId);
        }
        minion.setTotalHarvested(harvested);

        // 2. Check Land & Claim Permissions across minion working radius (WorldGuard, GriefPrevention, BentoBox, Towny, Lands, SuperiorSkyblock2)
        int radius = minion.getWorkingRadius();
        if (!ProtectionHookManager.canPlaceMinion(player, placeBlock.getLocation(), radius)) {
            String noPermMsg = config.getString("messages.no-island-place-permission", "&cYou do not have permission to place minions here!");
            player.sendMessage(ColorUtil.color(noPermMsg));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        // Fire MinionPlaceEvent
        com.minionx.api.event.MinionPlaceEvent placeEvent = new com.minionx.api.event.MinionPlaceEvent(player, minion, minionLoc, item);
        org.bukkit.Bukkit.getPluginManager().callEvent(placeEvent);
        if (placeEvent.isCancelled()) {
            return;
        }

        // Register minion
        MinionX.getInstance().getMinionManager().register(minion);

        // Auto-link adjacent unlinked minion storage chest before initial persistence snapshot
        for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST}) {
            Block adj = placeBlock.getRelative(face);
            if (adj.getState() instanceof TileState tile) {
                PersistentDataContainer pdc = tile.getPersistentDataContainer();
                if (pdc.has(MinionStorageListener.STORAGE_BLOCK_KEY, PersistentDataType.BYTE)) {
                    String linked = pdc.get(MinionStorageListener.LINKED_MINION_KEY, PersistentDataType.STRING);
                    if (linked == null || linked.isEmpty() || "unlinked".equalsIgnoreCase(linked)) {
                        String stId = pdc.get(MinionStorageListener.STORAGE_ID_KEY, PersistentDataType.STRING);
                        if (stId != null) {
                            minion.linkStorage(adj.getLocation(), stId);
                            pdc.set(MinionStorageListener.LINKED_MINION_KEY, PersistentDataType.STRING, minion.getMinionId().toString());
                            tile.update();
                            player.sendMessage(ColorUtil.color("&aAutomatically linked adjacent &eMinion Storage &ato this minion!"));
                            break;
                        }
                    }
                }
            }
        }

        // Persist newly placed minion (including any auto-linked storage) immediately
        if (MinionX.getInstance() != null && MinionX.getInstance().getStorage() != null) {
            com.minionx.storage.DatabaseStorage.MinionSnapshot snap = com.minionx.storage.DatabaseStorage.MinionSnapshot.fromMinion(minion);
            MinionX.getInstance().getStorage().submitMutation(snap, minion.getStateRevision());
            MinionX.getInstance().getStorage().flushPendingMutationsAsync();
        }

        // Spawn visual representations
        MinionVisual.spawnOrUpdate(minion);
        MinionHologram.updateHologram(minion);


        // Consume 1 item from hand
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        }

        String name = minion.getDisplayName();
        String placedMsg = MinionX.getInstance().getMessage("placed", "&aYou placed a %minion%!")
                .replace("%minion%", ColorUtil.formatMinionTitle(name));
        player.sendMessage(ColorUtil.getPrefix() + ColorUtil.color(placedMsg));
        player.playSound(minionLoc, Sound.BLOCK_ANVIL_USE, 0.7f, 1.2f);
        player.playSound(minionLoc, Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.8f);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockPlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        if (item == null || item.getType() == Material.AIR) return;

        if (MinionItemFactory.getSkinId(item) != null) {
            event.setCancelled(true);
            Player player = event.getPlayer();
            player.sendMessage(ColorUtil.color("&cMinion skins cannot be placed as blocks! Apply skins inside the Minion GUI (Skin socket)."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        if (MinionItemFactory.isMinionItem(item)) {
            // Minion items must only be deployed via right click interaction, not as a vanilla player head block
            event.setCancelled(true);
            return;
        }

        // Prevent placing blocks directly inside an active minion
        Block placedBlock = event.getBlockPlaced();
        if (placedBlock != null && MinionX.getInstance().getMinionManager() != null) {
            if (MinionX.getInstance().getMinionManager().getMinionAt(placedBlock.getLocation()) != null) {
                event.setCancelled(true);
                event.getPlayer().sendMessage(ColorUtil.color("&cYou cannot place blocks inside an active minion!"));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        MinionManager manager = MinionX.getInstance() != null ? MinionX.getInstance().getMinionManager() : null;
        if (isPistonBlockedByMinion(manager, event.getBlock(), event.getDirection(), event.getBlocks(), true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        MinionManager manager = MinionX.getInstance() != null ? MinionX.getInstance().getMinionManager() : null;
        if (isPistonBlockedByMinion(manager, event.getBlock(), event.getDirection(), event.getBlocks(), false)) {
            event.setCancelled(true);
        }
    }

    /**
     * Prevents pistons from pushing or pulling blocks/entities into a minion or displacing a minion ArmorStand.
     */
    public static boolean isPistonBlockedByMinion(MinionManager manager, Block piston, BlockFace direction,
                                                  List<Block> movedBlocks, boolean isExtend) {
        if (piston == null || direction == null) {
            return false;
        }
        List<Block> candidateBlocks = new ArrayList<>();
        if (isExtend) {
            candidateBlocks.add(piston.getRelative(direction));
        }
        if (movedBlocks != null) {
            for (Block b : movedBlocks) {
                candidateBlocks.add(b);
                candidateBlocks.add(b.getRelative(direction));
            }
        }

        List<Location> candidateLocs = new ArrayList<>(candidateBlocks.size());
        for (Block b : candidateBlocks) {
            if (MinionStorageListener.isAnyStorageBlock(b)) {
                return true;
            }
            candidateLocs.add(b.getLocation());
            if (b.getWorld() != null) {
                try {
                    BoundingBox box = BoundingBox.of(b).expand(0.1);
                    for (Entity e : b.getWorld().getNearbyEntities(box)) {
                        if (e instanceof ArmorStand && e.getPersistentDataContainer().has(MinionVisual.MINION_ENTITY_KEY, PersistentDataType.STRING)) {
                            return true;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return isPistonDisplacementConflict(manager, piston.getLocation(), direction, candidateLocs);
    }

    /**
     * Pure spatial check verifying whether piston displacement intersects any registered minion coordinate.
     */
    public static boolean isPistonDisplacementConflict(MinionManager manager, Location pistonLoc, BlockFace direction,
                                                       List<Location> candidateLocations) {
        if (manager == null) {
            return false;
        }
        if (pistonLoc != null && direction != null) {
            Location headLoc = pistonLoc.clone().add(direction.getModX(), direction.getModY(), direction.getModZ());
            if (manager.getMinionAt(headLoc) != null) {
                return true;
            }
        }
        if (candidateLocations != null) {
            for (Location loc : candidateLocations) {
                if (loc != null && manager.getMinionAt(loc) != null) {
                    return true;
                }
            }
        }
        return false;
    }
}
