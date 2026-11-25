package com.minionx.listener;

import com.minionx.MinionX;
import com.minionx.core.Minion;
import com.minionx.core.MinionManager;
import com.minionx.core.OfflineCoordinator;
import com.minionx.visual.MinionHologram;
import com.minionx.visual.MinionVisual;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldLoadEvent;

import java.util.List;

/**
 * Ensures clean visual entity restoration on chunk load, late world load, player join, and cleanup on chunk unload.
 */
public class ChunkLifecycleListener implements Listener {

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();

        // Process any pending storage purges for this newly loaded chunk
        MinionX.getInstance().getMinionManager().processPendingStoragePurges(chunk);

        // Mark minions in chunk as actively loaded for high-performance tick loop
        MinionX.getInstance().getMinionManager().markChunkLoaded(chunk);

        List<Minion> minions = MinionX.getInstance().getMinionManager().getMinionsInChunk(chunk);

        for (Minion minion : minions) {
            // Process offline accumulation
            OfflineCoordinator.catchUpIfNeeded(minion);

            // Re-spawn visual entities
            MinionVisual.spawnOrUpdate(minion);
            MinionHologram.updateHologram(minion);
        }
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();

        // Mark minions in chunk as unloaded
        MinionX.getInstance().getMinionManager().markChunkUnloaded(chunk);

        List<Minion> minions = MinionX.getInstance().getMinionManager().getMinionsInChunk(chunk);

        // Persist minions in unloading chunk to prevent data loss or duplicate exploits on ungraceful shutdown
        if (!minions.isEmpty() && MinionX.getInstance() != null && MinionX.getInstance().getMinionStorage() != null) {
            for (Minion minion : minions) {
                com.minionx.storage.DatabaseStorage.MinionSnapshot snap = com.minionx.storage.DatabaseStorage.MinionSnapshot.fromMinion(minion);
                MinionX.getInstance().getMinionStorage().submitMutation(snap, minion.getStateRevision());
            }
            MinionX.getInstance().getMinionStorage().flushPendingMutationsAsync();
        }

        for (Minion minion : minions) {
            MinionVisual.remove(minion);
            MinionHologram.remove(minion);
        }
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();
        if (world == null || MinionX.getInstance() == null) return;
        if (MinionX.getInstance().getMinionStorage() != null && MinionX.getInstance().getMinionManager() != null) {
            MinionX.getInstance().getMinionStorage().loadWorldMinions(world, MinionX.getInstance().getMinionManager());
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.getLocation() == null || player.getLocation().getWorld() == null) return;
        ensureVisualsNear(player.getLocation());
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        if (event.getTo() != null && event.getTo().getWorld() != null) {
            ensureVisualsNear(event.getTo());
        }
    }

    private void ensureVisualsNear(Location loc) {
        if (loc == null || loc.getWorld() == null || MinionX.getInstance() == null) return;
        World world = loc.getWorld();
        int centerX = loc.getBlockX() >> 4;
        int centerZ = loc.getBlockZ() >> 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int cx = centerX + dx;
                int cz = centerZ + dz;
                if (world.isChunkLoaded(cx, cz)) {
                    ensureVisualsInChunk(world.getChunkAt(cx, cz));
                }
            }
        }
    }

    private void ensureVisualsInChunk(Chunk chunk) {
        if (chunk == null || MinionX.getInstance() == null || MinionX.getInstance().getMinionManager() == null) return;
        MinionManager manager = MinionX.getInstance().getMinionManager();
        List<Minion> minions = manager.getMinionsInChunk(chunk);
        if (minions.isEmpty()) return;

        manager.markChunkLoaded(chunk);
        for (Minion minion : minions) {
            if (minion.getCachedArmorStand() == null || !minion.getCachedArmorStand().isValid()) {
                OfflineCoordinator.catchUpIfNeeded(minion);
                MinionVisual.spawnOrUpdate(minion);
                MinionHologram.updateHologram(minion);
            }
        }
    }
}
