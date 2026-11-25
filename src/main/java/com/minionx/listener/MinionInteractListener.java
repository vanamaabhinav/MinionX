package com.minionx.listener;

import com.minionx.MinionX;
import com.minionx.core.Minion;
import com.minionx.core.OfflineCoordinator;
import com.minionx.gui.MinionGUI;
import com.minionx.hook.ProtectionHookManager;
import com.minionx.util.ColorUtil;
import com.minionx.visual.MinionHologram;
import com.minionx.visual.MinionVisual;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

/**
 * Handles interactions and damage prevention for minion ArmorStands.
 * Enforces island team and owner security checks.
 */
public class MinionInteractListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        Entity entity = event.getRightClicked();
        if (!(entity instanceof ArmorStand)) return;

        Minion minion = getMinionFromEntity(entity);
        if (minion == null) return;

        // Cancel vanilla armor stand equipment manipulation
        event.setCancelled(true);

        Player player = event.getPlayer();

        // Check minion usage permission
        if (!player.hasPermission("minionx.use")) {
            String noPermMsg = MinionX.getInstance().getMessage("no-permission", "&cYou do not have permission to use minions!");
            player.sendMessage(ColorUtil.color(noPermMsg));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        // Check protection/owner access permissions
        if (!ProtectionHookManager.canAccessMinion(player, minion)) {
            String noAccessMsg = MinionX.getInstance().getMessage(
                    "no-minion-access-permission", "&cYou do not have permission to access this minion!");
            player.sendMessage(ColorUtil.color(noAccessMsg));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
            return;
        }

        // Process any offline/unloaded accumulation catch-up
        OfflineCoordinator.catchUpIfNeeded(minion);

        // Open minion menu
        player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1.2f);
        MinionGUI.open(player, minion);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof ArmorStand && getMinionFromEntity(entity) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof ArmorStand && getMinionFromEntity(entity) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof ArmorStand as) {
            String minionIdStr = as.getPersistentDataContainer().get(MinionVisual.MINION_ENTITY_KEY, PersistentDataType.STRING);
            if (minionIdStr != null) {
                // Zero drops to eliminate any duplicate gear/skull exploits
                event.getDrops().clear();
                event.setDroppedExp(0);

                try {
                    UUID id = UUID.fromString(minionIdStr);
                    Minion m = MinionX.getInstance().getMinionManager().getMinionById(id);
                    if (m != null) {
                        // Re-spawn visual on next tick if minion is still active in the world
                        org.bukkit.Bukkit.getScheduler().runTask(MinionX.getInstance(), () -> {
                            if (MinionX.getInstance().getMinionManager().getMinionById(id) != null) {
                                MinionVisual.spawnOrUpdate(m);
                            }
                        });
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
            return;
        }

        // Untrack minion-spawned mob when killed by players or environment (drops & XP remain vanilla)
        if (com.minionx.hook.MythicMobsHook.isMinionSpawnedMob(entity)) {
            String ownerIdStr = entity.getPersistentDataContainer().get(com.minionx.hook.MythicMobsHook.MINION_OWNER_KEY, PersistentDataType.STRING);
            if (ownerIdStr != null) {
                try {
                    UUID ownerId = UUID.fromString(ownerIdStr);
                    Minion m = MinionX.getInstance() != null && MinionX.getInstance().getMinionManager() != null
                            ? MinionX.getInstance().getMinionManager().getMinionById(ownerId) : null;
                    if (m != null) {
                        m.untrackSpawnedMob(entity.getUniqueId());
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        }
    }

    /**
     * Prevents daylight / sunlight combustion on minion-spawned undead mobs without requiring helmets.
     * Sunlight ignition in Bukkit/Paper is dispatched as a pure EntityCombustEvent
     * (not EntityCombustByBlockEvent or EntityCombustByEntityEvent).
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityCombust(EntityCombustEvent event) {
        Entity entity = event.getEntity();
        if (!com.minionx.hook.MythicMobsHook.isMinionSpawnedMob(entity)) return;

        // Cancel sunlight combustion while preserving intentional fire/lava (Block) or fire-aspect/flame (Entity)
        if (!(event instanceof EntityCombustByBlockEvent) && !(event instanceof EntityCombustByEntityEvent)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockDispenseArmor(BlockDispenseArmorEvent event) {
        if (isMinionArmorStand(event.getTargetEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmorStandManipulate(PlayerArmorStandManipulateEvent event) {
        if (isMinionArmorStand(event.getRightClicked())) {
            event.setCancelled(true);
        }
    }

    public static boolean isMinionArmorStand(Entity entity) {
        if (!(entity instanceof ArmorStand as)) return false;
        try {
            PersistentDataContainer pdc = as.getPersistentDataContainer();
            if (pdc.get(MinionVisual.MINION_ENTITY_KEY, PersistentDataType.STRING) != null
                    || pdc.get(MinionHologram.HOLOGRAM_KEY, PersistentDataType.STRING) != null) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return MinionX.getInstance() != null
                && MinionX.getInstance().getMinionManager() != null
                && MinionX.getInstance().getMinionManager().getMinionByEntityId(entity.getUniqueId()) != null;
    }

    private Minion getMinionFromEntity(Entity entity) {
        if (!(entity instanceof ArmorStand as)) return null;
        if (MinionX.getInstance() == null || MinionX.getInstance().getMinionManager() == null) return null;

        PersistentDataContainer pdc = as.getPersistentDataContainer();
        String minionIdStr = pdc.get(MinionVisual.MINION_ENTITY_KEY, PersistentDataType.STRING);
        if (minionIdStr == null) {
            minionIdStr = pdc.get(MinionHologram.HOLOGRAM_KEY, PersistentDataType.STRING);
        }

        if (minionIdStr != null) {
            try {
                UUID id = UUID.fromString(minionIdStr);
                return MinionX.getInstance().getMinionManager().getMinionById(id);
            } catch (IllegalArgumentException ignored) {
            }
        }

        return MinionX.getInstance().getMinionManager().getMinionByEntityId(entity.getUniqueId());
    }
}