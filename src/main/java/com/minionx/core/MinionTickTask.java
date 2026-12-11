package com.minionx.core;

import com.minionx.quarantine.QuarantineManager;

import com.minionx.MinionX;
import com.minionx.api.*;
import com.minionx.core.tick.MinionDropPipeline;
import com.minionx.core.tick.MinionWorkSafety;
import com.minionx.core.tick.TallCropSpec;
import com.minionx.hook.MythicMobsHook;

import com.minionx.visual.MinionAnimation;
import com.minionx.visual.MinionHologram;
import org.bukkit.Location;
import org.bukkit.Material;
import com.minionx.util.ServerCompatibilityUtil;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Cocoa;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Global repeating task executing the autonomous action cycle for all active
 * minions.
 * Supports MINER, COMBAT, FORAGING (trees and chopping), and FARMING (crops,
 * stems, canes, cacti, mushrooms).
 * Utilizes a bounded generational priority-queue scheduler with wall-clock
 * due-times and incremental compaction.
 */
public class MinionTickTask extends BukkitRunnable {

    public static final int MAX_ACTIONS_PER_TICK = 50;
    public static final long MAX_TICK_BUDGET_NANOS = 2_000_000L; // 2.0ms dispatch budget
    public static final long OVERLOAD_LAG_CLAMP_MILLIS = 3_000L; // 60 ticks latency shedding clamp
    public static final int MAX_QUEUE_POLLS_PER_TICK = 200;
    public static final int COMPACTION_INTERVAL_TICKS = 1_200;
    public static final int MAX_COMPACTION_ENTRIES_PER_TICK = 100;
    public static final long MAX_COMPACTION_BUDGET_NANOS = 1_000_000L; // 1.0ms

    public record ScheduledMinion(UUID minionId, long dueTimeMillis, long generation)
            implements Comparable<ScheduledMinion> {
        @Override
        public int compareTo(ScheduledMinion o) {
            int cmp = Long.compare(this.dueTimeMillis, o.dueTimeMillis);
            if (cmp != 0)
                return cmp;
            return this.minionId.compareTo(o.minionId);
        }
    }

    private final MinionManager minionManager;
    private final Supplier<FileConfiguration> configSupplier;
    private final LongSupplier clock;
    private final IntSupplier randomPercentSupplier;
    private final PriorityQueue<ScheduledMinion> actionQueue = new PriorityQueue<>();
    private final Set<UUID> queuedMinionIds = ConcurrentHashMap.newKeySet();
    private final SchedulerTelemetry telemetry = new SchedulerTelemetry();
    private long tickCounter = 0;

    public MinionTickTask(MinionManager minionManager) {
        this(
                minionManager,
                () -> MinionX.getInstance() != null ? MinionX.getInstance().getConfig() : null,
                System::currentTimeMillis,
                () -> ThreadLocalRandom.current().nextInt(100));
    }

    public MinionTickTask(
            MinionManager minionManager,
            Supplier<FileConfiguration> configSupplier,
            LongSupplier clock,
            IntSupplier randomPercentSupplier) {
        this.minionManager = minionManager;
        this.configSupplier = configSupplier != null
                ? configSupplier
                : () -> MinionX.getInstance() != null ? MinionX.getInstance().getConfig() : null;
        this.clock = clock != null ? clock : System::currentTimeMillis;
        this.randomPercentSupplier = randomPercentSupplier != null
                ? randomPercentSupplier
                : () -> ThreadLocalRandom.current().nextInt(100);
    }

    public SchedulerTelemetry getTelemetry() {
        return telemetry;
    }

    public PriorityQueue<ScheduledMinion> getActionQueue() {
        return actionQueue;
    }

    public int getQueueSize() {
        return actionQueue.size();
    }

    public long getTickCounter() {
        return tickCounter;
    }

    public void setTickCounter(long tickCounter) {
        this.tickCounter = tickCounter;
    }

    public void scheduleMinion(Minion minion) {
        if (minion == null)
            return;
        long delayMillis = (long) (minion.getEffectiveActionDelay() * 1000L);
        long dueTime = minion.getLastActionTime() + delayMillis;
        actionQueue.offer(new ScheduledMinion(minion.getMinionId(), dueTime, minion.getSchedulingGeneration()));
        queuedMinionIds.add(minion.getMinionId());
    }

    public void unscheduleMinion(UUID minionId) {
        if (minionId != null) {
            queuedMinionIds.remove(minionId);
        }
    }

    public void performCompaction() {
        int loaded = minionManager != null ? minionManager.getActiveLoadedMinions().size() : 0;
        if (actionQueue.size() <= loaded * 2) {
            return;
        }

        long compStart = System.nanoTime();
        int inspected = 0;
        Iterator<ScheduledMinion> it = actionQueue.iterator();
        while (it.hasNext() && inspected < MAX_COMPACTION_ENTRIES_PER_TICK) {
            if (inspected >= 20 && System.nanoTime() - compStart >= MAX_COMPACTION_BUDGET_NANOS) {
                break;
            }
            inspected++;
            ScheduledMinion sm = it.next();
            Minion m = minionManager != null ? minionManager.getMinionById(sm.minionId()) : null;
            if (m == null || m.getSchedulingGeneration() != sm.generation()
                    || (m.getState() == MinionState.FULL && m.isFullSleeping())) {
                it.remove();
            }
        }
    }

    @Override
    public void run() {
        tickCounter++;
        long startNanos = System.nanoTime();
        int actionsExecuted = 0;
        int shedActions = 0;
        int totalQueuePolls = 0;

        Collection<Minion> active = minionManager != null ? minionManager.getActiveLoadedMinions() : List.of();
        if (active.isEmpty() && minionManager != null && !minionManager.getAllMinions().isEmpty()) {
            // Fallback for test harness or environment before chunk events fire
            for (Minion minion : minionManager.getAllMinions()) {
                if (minion.getLocation() != null && minion.getLocation().getWorld() != null
                        && minion.getLocation().isChunkLoaded()) {
                    minionManager.markLoaded(minion);
                }
            }
            active = minionManager.getActiveLoadedMinions();
        }

        for (Minion minion : active) {
            if (!queuedMinionIds.contains(minion.getMinionId()) && !minion.isFullSleeping()) {
                scheduleMinion(minion);
            }
        }

        if (tickCounter % COMPACTION_INTERVAL_TICKS == 0) {
            performCompaction();
        }

        long now = clock.getAsLong();

        while (!actionQueue.isEmpty()) {
            // Budget guards checked before every poll
            if (actionsExecuted >= MAX_ACTIONS_PER_TICK) {
                shedActions++;
                break;
            }
            if (System.nanoTime() - startNanos >= MAX_TICK_BUDGET_NANOS) {
                shedActions++;
                break;
            }
            if (totalQueuePolls >= MAX_QUEUE_POLLS_PER_TICK) {
                shedActions++;
                break;
            }

            ScheduledMinion peeked = actionQueue.peek();
            if (peeked == null)
                break;

            if (peeked.dueTimeMillis() > now) {
                // Head is in the future; nothing else is due this tick
                break;
            }

            ScheduledMinion entry = actionQueue.poll();
            totalQueuePolls++;

            Minion minion = minionManager != null ? minionManager.getMinionById(entry.minionId()) : null;
            if (minion == null) {
                queuedMinionIds.remove(entry.minionId());
                continue;
            }

            // Generation token invalidation: chunk unloads, pickups, sleeping/FULL
            // transitions
            if (minion.getSchedulingGeneration() != entry.generation()) {
                queuedMinionIds.remove(minion.getMinionId());
                if (active.contains(minion) && !minion.isFullSleeping()) {
                    scheduleMinion(minion);
                }
                continue;
            }

            // If minion is full and sleeping, short-circuit and remove
            if (minion.getState() == MinionState.FULL && minion.isFullSleeping()) {
                queuedMinionIds.remove(minion.getMinionId());
                continue;
            }

            // If minion is transacting (e.g. pickup removal in progress), defer action
            if (minion.isTransacting()) {
                actionQueue.offer(
                        new ScheduledMinion(minion.getMinionId(), now + 1000L, minion.getSchedulingGeneration()));
                continue;
            }

            // Wall-Clock Durability: calculate runtime due time from persisted wall-clock
            // timestamp
            long delayMillis = (long) (minion.getEffectiveActionDelay() * 1000L);
            long actualDueTime = minion.getLastActionTime() + delayMillis;
            if (actualDueTime > now) {
                actionQueue.offer(
                        new ScheduledMinion(minion.getMinionId(), actualDueTime, minion.getSchedulingGeneration()));
                continue;
            }

            long aStart = System.nanoTime();
            boolean executed = tickMinion(minion);
            if (executed) {
                actionsExecuted++;
                long aDur = System.nanoTime() - aStart;
                telemetry.recordActionDuration(aDur);
            }

            // Re-schedule minion for next cycle if still active and not sleeping
            if (active.contains(minion) && !minion.isFullSleeping()) {
                long nextDueTime = minion.getLastActionTime() + (long) (minion.getEffectiveActionDelay() * 1000L);
                if (!executed && nextDueTime <= now) {
                    nextDueTime = resolveUnexecutedBackoffDueTime(now);
                }
                actionQueue.offer(
                        new ScheduledMinion(minion.getMinionId(), nextDueTime, minion.getSchedulingGeneration()));
            } else {
                queuedMinionIds.remove(minion.getMinionId());
            }
        }

        long tickDuration = System.nanoTime() - startNanos;
        telemetry.recordTick(tickDuration, actionsExecuted, shedActions);
    }

    private long resolveUnexecutedBackoffDueTime(long now) {
        if (QuarantineManager.isQuarantined()) {
            long expiry = QuarantineManager.getQuarantineExpiryMillis();
            if (expiry > now) {
                return expiry;
            }
        }
        return now + 1000L;
    }

    public boolean tickMinion(Minion minion) {
        if (minion == null || minion.isTransacting()) {
            return false;
        }

        // Expire finished dialogue promptly before sleep/cooldown short-circuits
        // (especially when nametags are DISABLED)
        if (minion.getLocation() != null && minion.getLocation().getWorld() != null
                && minion.getLocation().isChunkLoaded() && minion.checkAndClearExpiredDialogue()) {
            MinionHologram.updateHologram(minion);
        }

        // Fast path: if minion is full and sleeping, short-circuit immediately without
        // scanning blocks/entities
        if (minion.getState() == MinionState.FULL && minion.isFullSleeping()) {
            return false;
        }

        // Check action cooldown
        long now = clock.getAsLong();
        long delayMillis = (long) (minion.getEffectiveActionDelay() * 1000L);
        long elapsed = now - minion.getLastActionTime();
        if (elapsed < delayMillis) {
            return false;
        }

        // Overload latency shedding: clamp excessive overdue delay under lag spikes
        long maxAllowedOverdue = Math.max(delayMillis * 2L, OVERLOAD_LAG_CLAMP_MILLIS);
        if (elapsed > maxAllowedOverdue) {
            minion.setLastActionTime(now - delayMillis);
            telemetry.recordTick(0L, 0, 1);
        }

        // Location & chunk loaded check
        if (minion.getLocation() == null || minion.getLocation().getWorld() == null
                || !minion.getLocation().isChunkLoaded()) {
            if (minionManager != null) {
                minionManager.markUnloaded(minion);
            }
            return false;
        }

        // Prevent unregistered/removed world minions from spawning visuals or executing
        // work
        if (minionManager != null && minionManager.getMinionById(minion.getMinionId()) != minion) {
            return false;
        }

        // Emergency Quarantine Mode: freeze minion operations if
        // quarantine-freeze-ticks is enabled
        if (QuarantineManager.isQuarantined()) {
            MinionAnimation.syncStatusPose(minion);
            FileConfiguration qCfg = configSupplier.get();
            if (qCfg != null && qCfg.getBoolean("settings.quarantine-freeze-ticks", false)) {
                return false;
            }
        }

        // Periodic entity health & despawn check (every 10 ticks / 10s) using direct
        // world entity lookup
        if (tickCounter % 10 == 0) {
            java.util.UUID standId = minion.getArmorStandId();
            Entity stand = standId != null ? minion.getLocation().getWorld().getEntity(standId) : null;
            if (stand == null || !stand.isValid() || stand.isDead()) {
                com.minionx.visual.MinionVisual.spawnOrUpdate(minion);
                MinionHologram.updateHologram(minion);
            }
        }

        // Check fuel expiration
        if (minion.getFuelId() != null && !minion.isFuelActive()) {
            com.minionx.api.CustomFuel f = com.minionx.api.FuelRegistry.get(minion.getFuelId());
            boolean cancelled = false;
            if (org.bukkit.Bukkit.getServer() != null) {
                com.minionx.api.event.MinionFuelConsumeEvent fuelEvent = new com.minionx.api.event.MinionFuelConsumeEvent(
                        minion, f, true);
                org.bukkit.Bukkit.getPluginManager().callEvent(fuelEvent);
                cancelled = fuelEvent.isCancelled();
            }
            if (!cancelled) {
                minion.setFuel((com.minionx.api.CustomFuel) null);
                MinionHologram.updateHologram(minion);
            }
        }

        // Generation Token Invalidation: capture generation before action
        long schedulingGen = minion.getSchedulingGeneration();

        // Periodic minion speech when performing an action
        triggerOccasionalDialogue(minion);

        MinionDefinition def = minion.getCustomDefinitionId() != null
                ? MinionRegistry.get(minion.getCustomDefinitionId())
                : (minion.getType() != null ? MinionRegistry.get(minion.getType().name().toLowerCase()) : null);

        if (def == null) {
            def = MinionRegistry.get("cobblestone");
        }

        ItemStack dropItem = determineDropItem(minion, def);
        if (!minion.canAccept(dropItem)) {
            if (minion.getState() != MinionState.FULL) {
                minion.setState(MinionState.FULL);
                MinionHologram.updateHologram(minion);
                MinionAnimation.syncStatusPose(minion);
            }
            minion.sleepFull();
            return false;
        } else if (minion.getState() == MinionState.FULL) {
            minion.setState(MinionState.IDLE);
            minion.wakeUp();
            MinionHologram.updateHologram(minion);
            MinionAnimation.syncStatusPose(minion);
        } else {
            MinionAnimation.syncStatusPose(minion);
        }

        if (minion.getSchedulingGeneration() != schedulingGen) {
            return false;
        }

        switch (def.getArchetype()) {
            case COMBAT -> tickCombatMinion(minion, def);
            case FORAGING -> tickForagingMinion(minion, def);
            case FARMING -> tickFarmingMinion(minion, def);
            default -> tickMinerMinion(minion, def);
        }

        // Automatic Compactor / Super Compactor processing
        if (com.minionx.util.FeatureToggle.isUpgradesEnabled()) {
            CompressionManager.processCompaction(minion);
        }
        return true;
    }

    // =========================================================================
    // 1. MINER MINION
    // =========================================================================
    private void tickMinerMinion(Minion minion, MinionDefinition def) {
        List<Block> workingBlocks = minion.getWorkingGroundBlocks();
        List<Block> resourceBlocks = new ArrayList<>();
        List<Block> emptySpots = new ArrayList<>();
        int foreignObstructions = 0;

        Material targetBlock = def.getTargetBlock();

        for (Block block : workingBlocks) {
            if (isUnsafeSpotForMinionWork(block, minion)) {
                continue;
            }
            Material type = block.getType();
            if (isMatchingTargetBlock(type, targetBlock, minion)) {
                resourceBlocks.add(block);
            } else if (type.isAir() || (!isNeverOverwriteMinerBlock(type) && block.isReplaceable())) {
                emptySpots.add(block);
            } else {
                foreignObstructions++;
            }
        }

        boolean isPartiallyObstructed = foreignObstructions > 0 && (!emptySpots.isEmpty() || !resourceBlocks.isEmpty());

        // Fill all empty spots in the working ground first before mining!
        if (!emptySpots.isEmpty()) {
            if (minion.getState() == MinionState.NO_SPACE) {
                minion.setState(MinionState.IDLE);
                MinionHologram.updateHologram(minion);
            }
            updateObstructionState(minion, isPartiallyObstructed);
            Block target = getRandomElement(emptySpots);
            executePlace(minion, target, targetBlock);
            return;
        }

        // Once the entire area is filled with resource blocks, mine them
        if (!resourceBlocks.isEmpty()) {
            if (minion.getState() == MinionState.NO_SPACE) {
                minion.setState(MinionState.IDLE);
                MinionHologram.updateHologram(minion);
            }
            updateObstructionState(minion, isPartiallyObstructed);
            Block target = getRandomElement(resourceBlocks);
            executeMine(minion, target, def, def.getXpPerHarvest());
            return;
        }

        setNoSpaceState(minion);
    }

    public static boolean isNeverOverwriteMinerBlock(Material type) {
        return MinionWorkSafety.isNeverOverwriteMinerBlock(type);
    }

    public static boolean isAdjacentToTreeOrSapling(Block block, List<Block> saplings, List<Block> logs) {
        return MinionWorkSafety.isAdjacentToTreeOrSapling(block, saplings, logs);
    }

    public static boolean isWithinTreeSpacing(Block block, List<Block> saplings, List<Block> logs,
            int exclusionRadius) {
        return MinionWorkSafety.isWithinTreeSpacing(block, saplings, logs, exclusionRadius);
    }

    /**
     * Per-species horizontal exclusion radius (trunk-to-trunk minimum distance =
     * exclusion + 1). All 6 foraging species use 1x1 compact custom mini-trees
     * fitting 8 / 12 / 24 tree anchors at radii 2 / 3 / 4.
     */
    public static int getTreeExclusionRadius(Material targetLog) {
        return 1;
    }

    // =========================================================================
    // 2. FORAGING MINION (8/12/24 Anchor Grid -> Custom 1x1 Mini-Trees -> 4 Logs)
    // =========================================================================
    public static final int FORAGING_FALLBACK_MAX_LOGS = 64;
    public static final int FORAGING_HARVEST_LOGS = 4; // Verified for Oak/Birch/Dark Oak; Spruce/Acacia/Jungle assumed
                                                       // equal
    private static final long TREE_FAIL_COOLDOWN_MILLIS = 30_000L;

    public void tickForagingMinion(Minion minion, MinionDefinition def) {
        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        Material targetLog = def.getTargetBlock() != null ? def.getTargetBlock() : Material.OAK_LOG;
        Material saplingMat = def.getSaplingMaterial();
        Material leafMat = def.getLeafMaterial();
        int exclusionRadius = getTreeExclusionRadius(targetLog);
        int workingRadius = minion.getWorkingRadius();
        int centerX = minion.getLocation() != null ? minion.getLocation().getBlockX() : 0;
        int centerZ = minion.getLocation() != null ? minion.getLocation().getBlockZ() : 0;

        List<Block> saplingBlocks = new ArrayList<>();
        List<Block> logBlocks = new ArrayList<>();
        List<Block> plantableSpots = new ArrayList<>();

        for (Block block : cropSpots) {
            if (isUnsafeSpotForMinionWork(block, minion)) {
                continue;
            }
            Material mat = block.getType();
            Block ground = block.getRelative(BlockFace.DOWN); // Y - 1
            int dx = block.getX() - centerX;
            int dz = block.getZ() - centerZ;
            boolean isAnchor = com.minionx.gui.MinionLayoutGUI.isForagingTrunkAnchor(workingRadius, dx, dz);

            if (mat == saplingMat) {
                saplingBlocks.add(block);
            } else if (mat == targetLog || isMatchingSpeciesLog(mat, targetLog)) {
                logBlocks.add(block);
            } else if (isAnchor && (mat.isAir() || isNonPersistentLeaf(block, mat)) && isSoil(ground.getType())) {
                // Strictly place saplings on MinionLayoutGUI TRUNK_ANCHOR slots; preserve surface clutter
                plantableSpots.add(block);
            }
        }

        long now = clock.getAsLong();
        List<Block> nonAdjacentPlantable = new ArrayList<>();
        for (Block spot : plantableSpots) {
            if (!isWithinTreeSpacing(spot, saplingBlocks, logBlocks, exclusionRadius)
                    && !minion.isTreeSpotOnCooldown(spot.getLocation(), now)) {
                nonAdjacentPlantable.add(spot);
            }
        }

        // Setup Step 1: Plant saplings across all open TRUNK_ANCHOR spots
        if (!nonAdjacentPlantable.isEmpty()) {
            executePlantSapling(minion, getRandomElement(nonAdjacentPlantable), saplingMat);
            return;
        }

        // Setup Step 2 / Catch-up: Grow planted saplings into 4-log Hypixel custom mini-trees
        if (!saplingBlocks.isEmpty()
                && (minion.getTotalHarvested() == 0 || logBlocks.isEmpty() || saplingBlocks.size() > 1)) {
            if (tryGrowAnySapling(minion, saplingBlocks, targetLog, leafMat, now)) {
                return;
            }
        }

        // Steady-State Loop: Alternate Chop <-> Plant/Grow
        if (!logBlocks.isEmpty() && (minion.wasLastActionPlace() || saplingBlocks.isEmpty())) {
            executeChop(minion, getRandomElement(logBlocks), def, targetLog, leafMat);
            return;
        }

        if (!saplingBlocks.isEmpty() && tryGrowAnySapling(minion, saplingBlocks, targetLog, leafMat, now)) {
            return;
        }

        if (!logBlocks.isEmpty()) {
            executeChop(minion, getRandomElement(logBlocks), def, targetLog, leafMat);
            return;
        }

        setNoSpaceState(minion);
    }

    private boolean tryGrowAnySapling(Minion minion, List<Block> saplingBlocks, Material targetLog, Material leafMat,
            long now) {
        List<Block> candidates = new ArrayList<>(saplingBlocks);
        java.util.Collections.shuffle(candidates);
        for (Block sapling : candidates) {
            if (minion.isTreeSpotOnCooldown(sapling.getLocation(), now)) {
                continue;
            }
            if (growTree(minion, sapling, targetLog, leafMat)) {
                return true;
            }
        }
        return false;
    }

    private void executePlantSapling(Minion minion, Block target, Material saplingMat) {
        target.setType(saplingMat);
        MinionAnimation.playForagingPlantAnimation(minion, target);
        finishCycleState(minion, true);
    }

    public boolean growTree(Minion minion, Block base, Material logMat, Material leafMat) {
        if (base == null || base.getWorld() == null)
            return false;
        Location baseLoc = base.getLocation();

        List<Location> recordedBlocks = new ArrayList<>();
        boolean generated = growCompactSameSpeciesTree(minion, base, logMat, leafMat, recordedBlocks);

        if (!generated || recordedBlocks.isEmpty()) {
            minion.markTreeSpotCooldown(baseLoc, TREE_FAIL_COOLDOWN_MILLIS);
            return false;
        }

        minion.recordTrackedTree(baseLoc, recordedBlocks);
        if (minionManager != null) {
            minionManager.registerTrackedTreeBlocks(minion.getMinionId(), recordedBlocks);
        }
        MinionAnimation.playForagingGrowAnimation(minion, base);
        finishCycleState(minion, true);
        return true;
    }

    /**
     * Builds a deterministic 1x1 Hypixel-style compact mini-tree strictly using 4 logs of
     * {@code logMat} and a species-distinct canopy of {@code leafMat}, pre-validating chest,
     * minion, and neighbor-anchor safety before placing any blocks.
     */
    public boolean growCompactSameSpeciesTree(Minion minion, Block base, Material logMat, Material leafMat,
            List<Location> recordedOut) {
        if (base == null || logMat == null || leafMat == null) {
            return false;
        }
        Block trunk1 = base;
        Block trunk2 = base.getRelative(0, 1, 0);
        Block trunk3 = base.getRelative(0, 2, 0);
        Block trunk4 = resolveCustomFourthLogBlock(minion, base, trunk3, logMat);

        List<Block> trunkBlocks = List.of(trunk1, trunk2, trunk3, trunk4);
        for (Block tBlock : trunkBlocks) {
            if (isUnsafeSpotForMinionWork(tBlock, minion) || !canCompactTreeReplace(tBlock, logMat)) {
                return false;
            }
        }

        for (Block tBlock : trunkBlocks) {
            tBlock.setType(logMat, false);
            recordedOut.add(tBlock.getLocation());
        }

        List<Block> leafCandidates = collectSpeciesLeafCrownBlocks(trunk1, trunk4, logMat);
        for (Block leaf : leafCandidates) {
            if (isUnsafeSpotForMinionWork(leaf, minion)) {
                continue;
            }
            Material existing = leaf.getType();
            if (existing.isAir() || isNonPersistentLeaf(leaf, existing)) {
                leaf.setType(leafMat, false);
                if (leaf.getBlockData() instanceof Leaves leavesData && leavesData.isPersistent()) {
                    leavesData.setPersistent(false);
                    leaf.setBlockData(leavesData, false);
                }
                recordedOut.add(leaf.getLocation());
            }
        }
        return true;
    }

    private Block resolveCustomFourthLogBlock(Minion minion, Block base, Block trunk3, Material logMat) {
        if (isMatchingSpeciesLog(logMat, Material.ACACIA_LOG)) {
            int centerX = minion != null && minion.getLocation() != null ? minion.getLocation().getBlockX() : 0;
            int centerZ = minion != null && minion.getLocation() != null ? minion.getLocation().getBlockZ() : 0;
            int workingRadius = minion != null ? minion.getWorkingRadius() : 2;
            for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST }) {
                Block bent = trunk3.getRelative(face.getModX(), 1, face.getModZ());
                int dx = bent.getX() - centerX;
                int dz = bent.getZ() - centerZ;
                if (com.minionx.gui.MinionLayoutGUI.isForagingTrunkAnchor(workingRadius, dx, dz)) {
                    continue;
                }
                if (!isUnsafeSpotForMinionWork(bent, minion) && canCompactTreeReplace(bent, logMat)) {
                    return bent;
                }
            }
        }
        return base.getRelative(0, 3, 0);
    }

    private static List<Block> collectSpeciesLeafCrownBlocks(Block base, Block topLog, Material logMat) {
        List<Block> leaves = new ArrayList<>();
        if (isMatchingSpeciesLog(logMat, Material.SPRUCE_LOG)) {
            // Tiered conical pine silhouette: cross at Y+1, 3x3 ring at Y+2, cross at Y+3, spire at Y+4
            addCardinalRing(leaves, base.getRelative(0, 1, 0));
            addFullRing(leaves, base.getRelative(0, 2, 0), false);
            addCardinalRing(leaves, topLog);
            leaves.add(topLog.getRelative(0, 1, 0));
            return leaves;
        }
        if (isMatchingSpeciesLog(logMat, Material.ACACIA_LOG)) {
            // Flat umbrella canopy around bent topLog + top cross at +1 above topLog
            addFullRing(leaves, topLog, false);
            Block cap = topLog.getRelative(0, 1, 0);
            leaves.add(cap);
            addCardinalRing(leaves, cap);
            return leaves;
        }
        if (isMatchingSpeciesLog(logMat, Material.DARK_OAK_LOG)) {
            // Dense 3x3 crown at Y+2 and Y+3 + top cross at Y+4
            addFullRing(leaves, base.getRelative(0, 2, 0), false);
            addFullRing(leaves, topLog, false);
            Block cap = topLog.getRelative(0, 1, 0);
            leaves.add(cap);
            addCardinalRing(leaves, cap);
            return leaves;
        }
        if (isMatchingSpeciesLog(logMat, Material.JUNGLE_LOG) || isMatchingSpeciesLog(logMat, Material.BIRCH_LOG)) {
            addFullRing(leaves, base.getRelative(0, 2, 0), false);
            addFullRing(leaves, topLog, false);
            leaves.add(topLog.getRelative(0, 1, 0));
            return leaves;
        }
        // Oak default: full 3x3 at Y+2, cross + 2 opposite corners at Y+3, top cross at Y+4
        addFullRing(leaves, base.getRelative(0, 2, 0), false);
        addCardinalRing(leaves, topLog);
        leaves.add(topLog.getRelative(1, 0, 1));
        leaves.add(topLog.getRelative(-1, 0, -1));
        Block cap = topLog.getRelative(0, 1, 0);
        leaves.add(cap);
        addCardinalRing(leaves, cap);
        return leaves;
    }

    private static void addCardinalRing(List<Block> out, Block center) {
        for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST }) {
            out.add(center.getRelative(face));
        }
    }

    private static void addFullRing(List<Block> out, Block center, boolean includeCenter) {
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                if (!includeCenter && ox == 0 && oz == 0) {
                    continue;
                }
                out.add(center.getRelative(ox, 0, oz));
            }
        }
    }

    private boolean canCompactTreeReplace(Block b, Material allowedMat) {
        if (b == null)
            return false;
        Material m = b.getType();
        return m.isAir() || m == allowedMat || m.name().endsWith("_SAPLING") || isNonPersistentLeaf(b, m);
    }

    private static boolean isNonPersistentLeaf(Block block, Material mat) {
        if (mat == null || !mat.name().endsWith("_LEAVES"))
            return false;
        return !(block.getBlockData() instanceof Leaves leaves && leaves.isPersistent());
    }

    public void executeChop(Minion minion, Block target, MinionDefinition def, Material targetLog, Material leafMat) {
        MinionAnimation.playForagingChopAnimation(minion, target);

        boolean emitParticles = com.minionx.util.FeatureToggle.isParticlesEnabled()
                && MinionAnimation.isAnyPlayerWithinRange(target.getLocation(), MinionAnimation.CULLING_RADIUS_SQUARED);

        List<Location> tracked = minion.consumeTrackedTreeAt(target.getLocation());
        if (tracked != null && !tracked.isEmpty() && minionManager != null) {
            minionManager.unregisterTrackedTreeBlocksOwnedBy(minion.getMinionId(), tracked);
        }

        Map<String, Block> logsToRemove = new java.util.LinkedHashMap<>();
        Map<String, Block> candidateLeaves = new java.util.LinkedHashMap<>();
        if (tracked != null && !tracked.isEmpty()) {
            for (Location loc : tracked) {
                if (loc == null || loc.getWorld() == null)
                    continue;
                Block b = loc.getBlock();
                if (isUnsafeSpotForMinionWork(b, minion))
                    continue;
                Material bType = b.getType();
                if (bType == targetLog || isMatchingSpeciesLog(bType, targetLog)) {
                    logsToRemove.putIfAbsent(blockKey(b), b);
                } else if (isNonPersistentLeaf(b, bType)) {
                    candidateLeaves.putIfAbsent(blockKey(b), b);
                }
            }
        }
        // Fallback BFS for untracked/post-restart trees (never cross-cascades through neighbor canopies)
        if (logsToRemove.isEmpty()) {
            List<Block> fallbackLogs = collectFallbackTreeBlocks(target, targetLog, minion.getLocation(),
                    minion.getWorkingRadius(), FORAGING_FALLBACK_MAX_LOGS);
            for (Block log : fallbackLogs) {
                if (!isUnsafeSpotForMinionWork(log, minion)) {
                    logsToRemove.putIfAbsent(blockKey(log), log);
                }
            }
        }

        for (Block log : logsToRemove.values()) {
            for (int ox = -2; ox <= 2; ox++) {
                for (int oz = -2; oz <= 2; oz++) {
                    for (int oy = -1; oy <= 3; oy++) {
                        Block nearby = log.getRelative(ox, oy, oz);
                        Material nearbyType = nearby.getType();
                        if ((nearbyType == leafMat || nearbyType.name().endsWith("_LEAVES"))
                                && !isUnsafeSpotForMinionWork(nearby, minion)
                                && isNonPersistentLeaf(nearby, nearbyType)) {
                            candidateLeaves.putIfAbsent(blockKey(nearby), nearby);
                        }
                    }
                }
            }
        }

        // Break all tree logs first so adjacent-log support checks see only surviving neighboring trees
        for (Block log : logsToRemove.values()) {
            if (emitParticles) {
                ServerCompatibilityUtil.spawnBlockBreakParticles(log.getLocation().add(0.5, 0.5, 0.5),
                        log.getBlockData(), 8, 0.3, 0.3, 0.3);
            }
            log.setType(Material.AIR, false);
        }

        // Remove all leaves belonging to this tree, preserving only leaves still attached to a living neighbor trunk
        for (Block leaf : candidateLeaves.values()) {
            if (!hasNearbyLivingTreeLog(leaf, targetLog)) {
                leaf.setType(Material.AIR, false);
            }
        }

        awardHarvest(minion, def, FORAGING_HARVEST_LOGS, def.getXpPerHarvest());
        finishCycleState(minion, false);
    }

    private static String blockKey(Block b) {
        return b.getX() + ":" + b.getY() + ":" + b.getZ();
    }

    private static boolean hasNearbyLivingTreeLog(Block leaf, Material targetLog) {
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                for (int oy = -2; oy <= 1; oy++) {
                    if (ox == 0 && oy == 0 && oz == 0)
                        continue;
                    if (isMatchingSpeciesLog(leaf.getRelative(ox, oy, oz).getType(), targetLog)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Species-pure BFS collecting connected trunk/branch logs of {@code targetLog}
     * (including upper canopy branch logs bridged across non-persistent leaves)
     * up to {@code maxLogs} within {@code workingRadius + 4} horizontal bounds of the minion.
     */
    public static List<Block> collectFallbackTreeBlocks(Block start, Material targetLog, Location minionLoc,
            int workingRadius, int maxLogs) {
        List<Block> result = new ArrayList<>();
        if (start == null || targetLog == null || minionLoc == null)
            return result;

        int baseY = start.getY();
        int minY = Math.min(minionLoc.getBlockY(), baseY);
        int bound = Math.max(4, workingRadius + 4);
        int cx = minionLoc.getBlockX();
        int cz = minionLoc.getBlockZ();

        record SearchNode(Block block, int leafHops) {
        }

        Queue<SearchNode> queue = new ArrayDeque<>();
        Set<String> visitedLogs = new HashSet<>();
        Set<String> visitedLeaves = new HashSet<>();
        queue.add(new SearchNode(start, 0));
        visitedLogs.add(blockKey(start));

        while (!queue.isEmpty() && result.size() < maxLogs) {
            SearchNode curr = queue.poll();
            Block block = curr.block();
            if (curr.leafHops() == 0) {
                if (!isMatchingSpeciesLog(block.getType(), targetLog))
                    continue;
                result.add(block);
            }

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0)
                            continue;
                        Block next = block.getRelative(dx, dy, dz);
                        if (next.getY() < minY)
                            continue;
                        if (Math.abs(next.getX() - cx) > bound || Math.abs(next.getZ() - cz) > bound)
                            continue;
                        String key = blockKey(next);
                        Material nextType = next.getType();
                        if (isMatchingSpeciesLog(nextType, targetLog)) {
                            // Never cross via leaf bridges into another tree trunk column anchored at baseY
                            if (curr.leafHops() > 0 && (next.getX() != start.getX() || next.getZ() != start.getZ())) {
                                Material columnBase = next.getWorld()
                                        .getBlockAt(next.getX(), baseY, next.getZ()).getType();
                                if (isMatchingSpeciesLog(columnBase, targetLog)) {
                                    continue;
                                }
                            }
                            if (visitedLogs.add(key)) {
                                queue.add(new SearchNode(next, 0));
                            }
                        } else if (next.getY() >= baseY + 2 && curr.leafHops() < 2
                                && isNonPersistentLeaf(next, nextType)) {
                            if (visitedLeaves.add(key)) {
                                queue.add(new SearchNode(next, curr.leafHops() + 1));
                            }
                        }
                    }
                }
            }
        }
        return result;
    }

    private static boolean isMatchingSpeciesLog(Material mat, Material targetLog) {
        if (mat == null || targetLog == null)
            return false;
        if (mat == targetLog)
            return true;
        // Pair *_LOG with *_WOOD for the same wood species cleanly
        String matBase = mat.name().replace("_LOG", "").replace("_WOOD", "");
        String targetBase = targetLog.name().replace("_LOG", "").replace("_WOOD", "");
        return matBase.equals(targetBase) && (mat.name().endsWith("_LOG") || mat.name().endsWith("_WOOD"));
    }

    // =========================================================================
    // 3. FARMING MINION (Crops, Stems, Sugar Cane, Cactus, Mushrooms, Cocoa Beans)
    // =========================================================================
    private void tickFarmingMinion(Minion minion, MinionDefinition def) {
        // Animal Husbandry Farming minions (Cow, Pig, Chicken, Sheep, Rabbit) spawn and
        // harvest mobs
        if (def.getTargetMob() != null && !def.getTargetMob().isEmpty()) {
            tickCombatMinion(minion, def);
            return;
        }

        Material targetMat = def.getTargetBlock();
        if (targetMat == null)
            targetMat = Material.WHEAT;

        if (isStemCrop(targetMat)) {
            tickStemCropMinion(minion, def, targetMat);
        } else if (targetMat == Material.SUGAR_CANE) {
            tickSugarCaneMinion(minion, def);
        } else if (targetMat == Material.CACTUS) {
            tickCactusMinion(minion, def);
        } else if (targetMat == Material.COCOA || "cocoa_beans".equalsIgnoreCase(def.getId())) {
            tickCocoaMinion(minion, def);
        } else if (isMushroom(targetMat) || "mushroom".equalsIgnoreCase(def.getId())) {
            tickMushroomMinion(minion, def, targetMat);
        } else {
            tickSoilCropMinion(minion, def, targetMat);
        }
    }

    private void tickSoilCropMinion(Minion minion, MinionDefinition def, Material cropMat) {
        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        List<Block> matureCrops = new ArrayList<>();
        List<Block> growingCrops = new ArrayList<>();
        List<Block> plantableSpots = new ArrayList<>();
        List<Block> untilledDirt = new ArrayList<>();

        boolean isNetherWart = cropMat == Material.NETHER_WART;

        for (Block cropBlock : cropSpots) {
            if (isUnsafeSpotForMinionWork(cropBlock, minion)) {
                continue;
            }
            Block ground = cropBlock.getRelative(BlockFace.DOWN); // Y - 1
            Material groundType = ground.getType();
            Material mat = cropBlock.getType();
            boolean clearableSurface = mat.isAir();

            if (isNetherWart) {
                if (groundType != Material.SOUL_SAND)
                    continue;
            } else {
                if (MinionWorkSafety.isTillable(groundType)) {
                    if (clearableSurface) {
                        untilledDirt.add(cropBlock);
                    }
                    continue;
                }
                if (groundType != Material.FARMLAND) {
                    continue;
                }
                ensureFarmlandMoisture(ground);
            }

            if (mat == cropMat) {
                if (cropBlock.getBlockData() instanceof Ageable ageable) {
                    if (ageable.getAge() >= ageable.getMaximumAge()) {
                        matureCrops.add(cropBlock);
                    } else {
                        growingCrops.add(cropBlock);
                    }
                } else {
                    matureCrops.add(cropBlock);
                }
            } else if (clearableSurface) {
                plantableSpots.add(cropBlock);
            }
        }

        // Setup / Fill-First: till all dirt, plant all spots, and grow every planted
        // crop
        // to max age before starting the 2-action Harvest <-> Replant steady state
        if (!untilledDirt.isEmpty()) {
            tillAndPlantSoilCrop(minion, getRandomElement(untilledDirt), cropMat);
            return;
        }

        if (!plantableSpots.isEmpty()) {
            plantSoilCrop(minion, getRandomElement(plantableSpots), cropMat);
            return;
        }

        if (!growingCrops.isEmpty() && (minion.getTotalHarvested() == 0 || growingCrops.size() > 1)) {
            matureCropFallback(minion, getRandomElement(growingCrops));
            return;
        }

        if (!matureCrops.isEmpty()) {
            harvestSoilCrop(minion, getRandomElement(matureCrops), def);
            return;
        }

        // Fallback if only 1 growing crop exists and none are mature yet
        if (!growingCrops.isEmpty()) {
            matureCropFallback(minion, getRandomElement(growingCrops));
            return;
        }

        setNoSpaceState(minion);
    }

    private static void ensureFarmlandMoisture(Block ground) {
        if (ground.getBlockData() instanceof org.bukkit.block.data.type.Farmland farmland
                && farmland.getMoisture() < farmland.getMaximumMoisture()) {
            farmland.setMoisture(farmland.getMaximumMoisture());
            ground.setBlockData(farmland, false);
        }
    }

    private void tillAndPlantSoilCrop(Minion minion, Block target, Material cropMat) {
        Block ground = target.getRelative(BlockFace.DOWN);
        ground.setType(Material.FARMLAND);
        ensureFarmlandMoisture(ground);
        target.setType(cropMat);
        MinionAnimation.playFarmingTillAnimation(minion, target);
        finishCycleState(minion, true);
    }

    private void plantSoilCrop(Minion minion, Block target, Material cropMat) {
        target.setType(cropMat);
        MinionAnimation.playFarmingPlantAnimation(minion, target);
        finishCycleState(minion, true);
    }

    private void matureCropFallback(Minion minion, Block target) {
        if (target.getBlockData() instanceof Ageable ageable) {
            ageable.setAge(ageable.getMaximumAge());
            target.setBlockData(ageable);
            MinionAnimation.playFarmingSprinkleAnimation(minion, target);
        }
        finishCycleState(minion, true);
    }

    private void harvestSoilCrop(Minion minion, Block target, MinionDefinition def) {
        MinionAnimation.playFarmingHarvestAnimation(minion, target);
        target.setType(Material.AIR, false); // Clean break to AIR so next action replants cleanly (2-action Hypixel loop)
        awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
        finishCycleState(minion, false);
    }

    public static Material getAttachedStemMaterial(Material fruitMat) {
        return fruitMat == Material.PUMPKIN ? Material.ATTACHED_PUMPKIN_STEM : Material.ATTACHED_MELON_STEM;
    }

    /**
     * Pure stem-block classifier preventing blind {@code Ageable} casts on
     * {@code ATTACHED_*_STEM}.
     */
    public static boolean isMatureOrAttachedStem(Material mat, org.bukkit.block.data.BlockData blockData,
            Material stemMat, Material attachedStemMat) {
        if (mat == attachedStemMat) {
            return true;
        }
        if (mat == stemMat && blockData instanceof Ageable ageable) {
            return ageable.getAge() >= 7;
        }
        return false;
    }

    public void tickStemCropMinion(Minion minion, MinionDefinition def, Material fruitMat) {
        if (minion.getLocation() != null && minion.getLocation().getWorld() != null) {
            Block center = minion.getLocation().getBlock();
            if (center.getType() == fruitMat || center.getType() == Material.PUMPKIN
                    || center.getType() == Material.MELON || center.getType() == Material.CARVED_PUMPKIN) {
                center.setType(Material.AIR);
            }
            Block centerAbove = center.getRelative(BlockFace.UP);
            if (centerAbove.getType() == fruitMat || centerAbove.getType() == Material.PUMPKIN
                    || centerAbove.getType() == Material.MELON || centerAbove.getType() == Material.CARVED_PUMPKIN) {
                centerAbove.setType(Material.AIR);
            }
        }

        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        Material stemMat = fruitMat == Material.PUMPKIN ? Material.PUMPKIN_STEM : Material.MELON_STEM;
        Material attachedStemMat = getAttachedStemMaterial(fruitMat);
        int centerX = minion.getLocation() != null ? minion.getLocation().getBlockX() : 0;
        int centerZ = minion.getLocation() != null ? minion.getLocation().getBlockZ() : 0;

        List<Block> fruitBlocks = new ArrayList<>();
        List<Block> matureStems = new ArrayList<>();
        List<Block> growingStems = new ArrayList<>();
        List<Block> openStemFarmland = new ArrayList<>();
        List<Block> openFruitGrounds = new ArrayList<>();
        List<Block> untilledStemSoil = new ArrayList<>();

        for (Block b : cropSpots) {
            if (isUnsafeSpotForMinionWork(b, minion)) {
                continue;
            }
            Block ground = b.getRelative(BlockFace.DOWN);
            Material gMat = ground.getType();
            Material mat = b.getType();
            boolean clearableSurface = mat.isAir();
            boolean isStemSlot = Math.abs((b.getX() - centerX) + (b.getZ() - centerZ)) % 2 == 0;

            if (mat == fruitMat) {
                fruitBlocks.add(b);
                continue;
            }

            if (MinionWorkSafety.isValidFruitGround(gMat)) {
                if (clearableSurface) {
                    if (isStemSlot) {
                        untilledStemSoil.add(b);
                    } else {
                        // Vanilla stems grow Pumpkins/Melons onto Dirt/Grass fruit pads cleanly
                        openFruitGrounds.add(b);
                    }
                }
                continue;
            }
            if (gMat != Material.FARMLAND)
                continue;

            ensureFarmlandMoisture(ground);

            if (mat == attachedStemMat) {
                // Attached stems implement Directional, NOT Ageable — always treat as mature!
                matureStems.add(b);
            } else if (mat == stemMat) {
                if (isMatureOrAttachedStem(mat, b.getBlockData(), stemMat, attachedStemMat)) {
                    matureStems.add(b);
                } else {
                    growingStems.add(b);
                }
            } else if (clearableSurface) {
                if (isStemSlot) {
                    openStemFarmland.add(b);
                } else {
                    openFruitGrounds.add(b);
                }
            }
        }

        // Fruits spawn strictly on checkerboard FRUIT_SLOT pads orthogonally adjacent to mature stems
        List<Block> adjacentFruitSpots = new ArrayList<>();
        for (Block open : openFruitGrounds) {
            if (isOrthogonallyAdjacentToAny(open, matureStems)) {
                adjacentFruitSpots.add(open);
            }
        }

        // Setup Step 1: Till and plant every checkerboard STEM_SLOT first (prefer pre-tilled farmland)
        if (!openStemFarmland.isEmpty() || !untilledStemSoil.isEmpty()) {
            Block target = !openStemFarmland.isEmpty()
                    ? getRandomElement(openStemFarmland)
                    : getRandomElement(untilledStemSoil);
            Block ground = target.getRelative(BlockFace.DOWN);
            if (ground.getType() != Material.FARMLAND) {
                ground.setType(Material.FARMLAND);
                ensureFarmlandMoisture(ground);
                MinionAnimation.playFarmingTillAnimation(minion, target);
            } else {
                MinionAnimation.playFarmingPlantAnimation(minion, target);
            }
            target.setType(stemMat);
            finishCycleState(minion, true);
            return;
        }

        // Setup Step 2: Mature all planted stems to max age (7) before producing or
        // harvesting fruits
        if (!growingStems.isEmpty() && (minion.getTotalHarvested() == 0 || growingStems.size() > 1)) {
            matureCropFallback(minion, getRandomElement(growingStems));
            return;
        }

        // Setup Step 3: Fill open FRUIT_SLOT pads during initial setup before starting the harvest loop
        List<Block> stemsNeedingFruit = new ArrayList<>();
        for (Block stem : matureStems) {
            if (!isOrthogonallyAdjacentToAny(stem, fruitBlocks)) {
                stemsNeedingFruit.add(stem);
            }
        }
        List<Block> setupFruitSpots = new ArrayList<>();
        for (Block open : openFruitGrounds) {
            if (isOrthogonallyAdjacentToAny(open, stemsNeedingFruit)) {
                setupFruitSpots.add(open);
            }
        }
        if (minion.getTotalHarvested() == 0 && (!setupFruitSpots.isEmpty() || !adjacentFruitSpots.isEmpty())) {
            Block target = getRandomElement(!setupFruitSpots.isEmpty() ? setupFruitSpots : adjacentFruitSpots);
            target.setType(fruitMat);
            MinionAnimation.playFarmingPlantAnimation(minion, target);
            finishCycleState(minion, true);
            return;
        }

        // Steady-State Loop: Harvest ripe fruit <-> Spawn new fruit beside mature stem
        if (!fruitBlocks.isEmpty() && (minion.wasLastActionPlace() || adjacentFruitSpots.isEmpty())) {
            Block target = getRandomElement(fruitBlocks);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            // Break fruit with physics=true so vanilla ATTACHED_*_STEM reverts cleanly to
            // normal stem at age 7
            target.setType(Material.AIR, true);
            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
            finishCycleState(minion, false);
            return;
        }

        if (!setupFruitSpots.isEmpty() || !adjacentFruitSpots.isEmpty()) {
            Block target = getRandomElement(!setupFruitSpots.isEmpty() ? setupFruitSpots : adjacentFruitSpots);
            target.setType(fruitMat);
            MinionAnimation.playFarmingPlantAnimation(minion, target);
            finishCycleState(minion, true);
            return;
        }

        if (!growingStems.isEmpty()) {
            matureCropFallback(minion, getRandomElement(growingStems));
            return;
        }

        if (!fruitBlocks.isEmpty()) {
            Block target = getRandomElement(fruitBlocks);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            target.setType(Material.AIR, true);
            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
            finishCycleState(minion, false);
            return;
        }

        setNoSpaceState(minion);
    }

    private static boolean isOrthogonallyAdjacentToAny(Block target, List<Block> anchors) {
        if (target == null || anchors == null || anchors.isEmpty())
            return false;
        int tx = target.getX();
        int ty = target.getY();
        int tz = target.getZ();
        for (Block anchor : anchors) {
            if (anchor == null || anchor.getY() != ty)
                continue;
            if (anchor.getWorld() != null && !anchor.getWorld().equals(target.getWorld()))
                continue;
            int manhattan = Math.abs(anchor.getX() - tx) + Math.abs(anchor.getZ() - tz);
            if (manhattan == 1) {
                return true;
            }
        }
        return false;
    }

    private void tickSugarCaneMinion(Minion minion, MinionDefinition def) {
        tickTallCropMinion(minion, def, TallCropSpec.sugarCane());
    }

    private void tickCactusMinion(Minion minion, MinionDefinition def) {
        tickTallCropMinion(minion, def, TallCropSpec.cactus(minionManager));
    }

    private void tickTallCropMinion(Minion minion, MinionDefinition def, TallCropSpec spec) {
        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        List<Block> harvestableTops = new ArrayList<>();
        List<Block> growableSegments = new ArrayList<>();
        List<Block> plantableSpots = new ArrayList<>();

        Material cropMat = spec.cropMaterial();

        for (Block b : cropSpots) {
            if (isUnsafeSpotForMinionWork(b, minion) || !spec.spotPredicate().test(b, minion)) {
                continue;
            }
            Block ground = b.getRelative(BlockFace.DOWN);
            if (!spec.groundPredicate().test(ground)) {
                continue;
            }

            Material mat = b.getType();
            if (mat == cropMat) {
                int topExistingDy = 0;
                for (int dy = 1; dy < spec.maxHeight(); dy++) {
                    Block segment = b.getRelative(0, dy, 0);
                    if (segment.getType() == cropMat) {
                        topExistingDy = dy;
                    } else {
                        break;
                    }
                }
                if (topExistingDy >= 1) {
                    Block topSegment = b.getRelative(0, topExistingDy, 0);
                    if (!isUnsafeSpotForMinionWork(topSegment, minion)) {
                        harvestableTops.add(topSegment);
                    }
                }
                if (topExistingDy + 1 < spec.maxHeight()) {
                    Block nextSegment = b.getRelative(0, topExistingDy + 1, 0);
                    if (nextSegment.getType().isAir() && !isUnsafeSpotForMinionWork(nextSegment, minion)
                            && spec.growthSegmentPredicate().test(nextSegment, minion)) {
                        growableSegments.add(nextSegment);
                    }
                }
            } else if (mat.isAir()) {
                plantableSpots.add(b);
            }
        }

        // Setup Step 1: Plant all base columns at Y
        if (!plantableSpots.isEmpty()) {
            placeTallCropSegment(minion, getRandomElement(plantableSpots), cropMat);
            return;
        }

        // Setup Step 2 / Catch-up: Grow all columns up to maxHeight (3) before harvesting
        if (!growableSegments.isEmpty() && (minion.getTotalHarvested() == 0 || growableSegments.size() > 1)) {
            placeTallCropSegment(minion, getRandomElement(growableSegments), cropMat);
            return;
        }

        // Steady-State: Alternate Harvest upper stalk <-> Regrow upper stalk (base Y stays planted)
        if (!harvestableTops.isEmpty() && (minion.wasLastActionPlace() || growableSegments.isEmpty())) {
            Block target = getRandomElement(harvestableTops);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            target.setType(Material.AIR);
            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
            finishCycleState(minion, false);
            return;
        }

        if (!growableSegments.isEmpty()) {
            placeTallCropSegment(minion, getRandomElement(growableSegments), cropMat);
            return;
        }

        setNoSpaceState(minion);
    }

    private void placeTallCropSegment(Minion minion, Block target, Material cropMat) {
        target.setType(cropMat);
        MinionAnimation.playFarmingPlantAnimation(minion, target);
        finishCycleState(minion, true);
    }

    /**
     * Checks whether a block spot can host a mushroom (Podzol, Mycelium, Dirt,
     * Grass Block, or Coarse Dirt) at any light level.
     */
    public static boolean isValidMushroomLightSpot(Block cropBlock, Material groundMat) {
        if (cropBlock == null || groundMat == null)
            return false;
        return groundMat == Material.PODZOL || groundMat == Material.MYCELIUM
                || groundMat == Material.DIRT || groundMat == Material.GRASS_BLOCK || groundMat == Material.COARSE_DIRT;
    }

    private void tickMushroomMinion(Minion minion, MinionDefinition def, Material targetMat) {
        boolean unified = "mushroom".equalsIgnoreCase(def.getId());
        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        List<Block> harvestableMushrooms = new ArrayList<>();
        List<Block> plantableSpots = new ArrayList<>();

        for (Block b : cropSpots) {
            if (isUnsafeSpotForMinionWork(b, minion)) {
                continue;
            }
            Block ground = b.getRelative(BlockFace.DOWN);
            if (!isValidMushroomLightSpot(b, ground.getType())) {
                continue;
            }

            Material mat = b.getType();
            if (unified ? isMushroom(mat) : mat == targetMat) {
                harvestableMushrooms.add(b);
            } else if (mat.isAir()) {
                plantableSpots.add(b);
            }
        }

        // Fill-First: fill every valid mushroom spot before starting Harvest <->
        // Replant
        if (!plantableSpots.isEmpty()) {
            Block target = getRandomElement(plantableSpots);
            Material toPlace = unified
                    ? (ThreadLocalRandom.current().nextBoolean() ? Material.RED_MUSHROOM : Material.BROWN_MUSHROOM)
                    : targetMat;
            target.setType(toPlace, false);
            MinionAnimation.playFarmingPlantAnimation(minion, target);
            finishCycleState(minion, true);
        } else if (!harvestableMushrooms.isEmpty()) {
            harvestSingleMushroom(minion, def, getRandomElement(harvestableMushrooms));
        } else {
            setNoSpaceState(minion);
        }
    }

    private void harvestSingleMushroom(Minion minion, MinionDefinition def, Block target) {
        Material harvestedType = target.getType();
        if (!isMushroom(harvestedType)) {
            harvestedType = Material.RED_MUSHROOM;
        }
        MinionAnimation.playFarmingHarvestAnimation(minion, target);
        target.setType(Material.AIR, false);

        List<ItemStack> overrideDrops = new ArrayList<>();
        overrideDrops.add(new ItemStack(harvestedType, 1));
        MinionDropPipeline.awardCustomDropList(minion, def, overrideDrops, 1,
                def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
        finishCycleState(minion, false);
    }

    private record CocoaFace(Block podBlock, BlockFace facingTowardLog) {
    }

    /**
     * Hypixel-style Cocoa Beans minion handler:
     * 1. Place missing 3-block-high JUNGLE_LOG pillars (Y..Y+2) at layout TRUNK_ANCHOR spots.
     * 2. Plant Cocoa pods onto all open cardinal faces of Jungle Logs (including player-placed logs).
     * 3. During setup (totalHarvested == 0), mature all planted pods to max age (2) before harvesting.
     * 4. Steady-State: alternate harvesting mature pods (3x COCOA_BEANS) <-> replanting / maturing pods.
     */
    private void tickCocoaMinion(Minion minion, MinionDefinition def) {
        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        int centerX = minion.getLocation() != null ? minion.getLocation().getBlockX() : 0;
        int centerZ = minion.getLocation() != null ? minion.getLocation().getBlockZ() : 0;
        int workingRadius = minion.getWorkingRadius();

        List<Block> existingLogs = new ArrayList<>();
        List<Block> maturePods = new ArrayList<>();
        List<Block> growingPods = new ArrayList<>();
        List<CocoaFace> openPodFaces = new ArrayList<>();
        List<List<Block>> openAnchorPillars = new ArrayList<>();

        Set<String> seenLogs = new HashSet<>();
        Set<String> seenFaces = new HashSet<>();

        for (Block baseSpot : cropSpots) {
            for (int dy = 0; dy <= 2; dy++) {
                Block colBlock = baseSpot.getRelative(0, dy, 0);
                if (colBlock.getType() == Material.JUNGLE_LOG) {
                    String logKey = colBlock.getX() + ":" + colBlock.getY() + ":" + colBlock.getZ();
                    if (seenLogs.add(logKey)) {
                        existingLogs.add(colBlock);
                    }
                }
            }
            // TRUNK_ANCHOR spots match MinionLayoutGUI (|dx| % 2 == 1 && |dz| % 2 == 1 -> (±1, ±1) in 5x5)
            int dx = Math.abs(baseSpot.getX() - centerX);
            int dz = Math.abs(baseSpot.getZ() - centerZ);
            if (dx % 2 == 1 && dz % 2 == 1) {
                Block ground = baseSpot.getRelative(BlockFace.DOWN);
                if (isSoil(ground.getType()) || ground.getType().isSolid()) {
                    List<Block> missingForPillar = new ArrayList<>();
                    for (int dy = 0; dy <= 2; dy++) {
                        Block col = baseSpot.getRelative(0, dy, 0);
                        if (isUnsafeSpotForMinionWork(col, minion)) {
                            break;
                        }
                        if (col.getType() == Material.JUNGLE_LOG) {
                            continue;
                        }
                        if (col.getType().isAir()) {
                            missingForPillar.add(col);
                        } else {
                            // Never overwrite existing player blocks / clutter
                            break;
                        }
                    }
                    if (!missingForPillar.isEmpty()) {
                        openAnchorPillars.add(missingForPillar);
                    }
                }
            }
        }

        // Inspect all cardinal faces around discovered Jungle Logs strictly inside workingRadius
        for (Block logBlock : existingLogs) {
            for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST,
                    BlockFace.WEST }) {
                Block side = logBlock.getRelative(face);
                if (Math.abs(side.getX() - centerX) > workingRadius
                        || Math.abs(side.getZ() - centerZ) > workingRadius) {
                    continue;
                }
                if (isUnsafeSpotForMinionWork(side, minion)) {
                    continue;
                }
                String sideKey = side.getX() + ":" + side.getY() + ":" + side.getZ();
                if (side.getType() == Material.COCOA && side.getBlockData() instanceof Cocoa cocoa) {
                    if (cocoa.getAge() >= cocoa.getMaximumAge()) {
                        if (seenFaces.add("M:" + sideKey))
                            maturePods.add(side);
                    } else {
                        if (seenFaces.add("G:" + sideKey))
                            growingPods.add(side);
                    }
                } else if (side.getType().isAir() && seenFaces.add("O:" + sideKey)) {
                    openPodFaces.add(new CocoaFace(side, face.getOppositeFace()));
                }
            }
        }

        // Setup Step 1: Build missing 3-high JUNGLE_LOG pillars at TRUNK_ANCHOR spots
        if (!openAnchorPillars.isEmpty()) {
            List<Block> pillar = getRandomElement(openAnchorPillars);
            for (Block logBlock : pillar) {
                logBlock.setType(Material.JUNGLE_LOG);
            }
            MinionAnimation.playForagingChopAnimation(minion, pillar.get(0));
            finishCycleState(minion, true);
            return;
        }

        // Setup Step 2: Fill all open pod faces before starting harvest loop during initial setup
        if (minion.getTotalHarvested() == 0 && !openPodFaces.isEmpty()) {
            plantCocoaPod(minion, getRandomElement(openPodFaces));
            return;
        }

        // Setup Step 3 / Catch-up: Mature all growing pods to max age before starting harvests
        if (!growingPods.isEmpty() && (minion.getTotalHarvested() == 0 || growingPods.size() > 1)) {
            matureCropFallback(minion, getRandomElement(growingPods));
            return;
        }

        // Steady-State Loop: Alternate Harvest mature pod <-> Replant/Mature pod
        if (!maturePods.isEmpty() && (minion.wasLastActionPlace() || openPodFaces.isEmpty())) {
            Block target = getRandomElement(maturePods);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            target.setType(Material.AIR, true);
            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
            finishCycleState(minion, false);
            return;
        }

        if (!openPodFaces.isEmpty()) {
            plantCocoaPod(minion, getRandomElement(openPodFaces));
            return;
        }

        if (!growingPods.isEmpty()) {
            matureCropFallback(minion, getRandomElement(growingPods));
            return;
        }

        if (!maturePods.isEmpty()) {
            Block target = getRandomElement(maturePods);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            target.setType(Material.AIR, true);
            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
            finishCycleState(minion, false);
            return;
        }

        setNoSpaceState(minion);
    }

    private void plantCocoaPod(Minion minion, CocoaFace spot) {
        spot.podBlock().setType(Material.COCOA, false);
        if (spot.podBlock().getBlockData() instanceof Cocoa cocoa) {
            cocoa.setFacing(spot.facingTowardLog());
            cocoa.setAge(0);
            spot.podBlock().setBlockData(cocoa, false);
        }
        MinionAnimation.playFarmingPlantAnimation(minion, spot.podBlock());
        finishCycleState(minion, true);
    }

    // =========================================================================
    // 4. COMBAT & HUSBANDRY MINION (Mobs spawn at Y elevation)
    // =========================================================================
    private void tickCombatMinion(Minion minion, MinionDefinition def) {
        Location loc = minion.getLocation();
        if (loc.getWorld() == null)
            return;

        FileConfiguration combatCfg = configSupplier.get();
        int cap = combatCfg != null ? combatCfg.getInt("settings.combat.max-mobs-per-minion", 5) : 5;
        boolean disableAi = combatCfg != null
                && combatCfg.getBoolean("settings.combat.disable-mob-wandering", false);

        List<Entity> aliveTrackedMobs = new ArrayList<>();
        List<Entity> inRangeMobs = new ArrayList<>();
        int workingRadius = minion.getWorkingRadius();
        double centerX = loc.getBlockX() + 0.5;
        double centerZ = loc.getBlockZ() + 0.5;
        double centerY = loc.getY();

        if (!minion.getTrackedSpawnedMobs().isEmpty()) {
            Iterator<UUID> it = minion.getTrackedSpawnedMobs().iterator();
            while (it.hasNext()) {
                UUID mobId = it.next();
                Entity e = org.bukkit.Bukkit.getServer() != null ? org.bukkit.Bukkit.getEntity(mobId) : null;
                if (e == null && loc.getWorld() != null) {
                    try {
                        e = loc.getWorld().getEntity(mobId);
                    } catch (Throwable ignored) {
                    }
                }
                if (e != null && e.isValid() && !e.isDead() && MythicMobsHook.isMinionSpawnedMob(e)) {
                    aliveTrackedMobs.add(e);
                    // Check if mob is inside the minion's working boundary (e.g. 5x5 platform area)
                    if (e.getWorld().equals(loc.getWorld())
                            && Math.abs(e.getLocation().getX() - centerX) <= workingRadius + 0.8
                            && Math.abs(e.getLocation().getZ() - centerZ) <= workingRadius + 0.8
                            && Math.abs(e.getLocation().getY() - centerY) <= 2.5) {
                        inRangeMobs.add(e);
                    }
                } else {
                    it.remove();
                }
            }
        } else {
            // Cold start or server restart fallback: populate tracked mobs strictly
            // belonging to this minion
            double searchRadius = workingRadius + 6.0;
            for (Entity e : loc.getWorld().getNearbyEntities(loc, searchRadius, 4.0, searchRadius)) {
                if (MythicMobsHook.isMinionSpawnedMob(e) && e.isValid() && !e.isDead()) {
                    String owner = e.getPersistentDataContainer().get(MythicMobsHook.MINION_OWNER_KEY,
                            org.bukkit.persistence.PersistentDataType.STRING);
                    boolean isOwnerMatch = owner != null && owner.equals(minion.getId().toString());
                    boolean isLegacyUnassigned = owner == null
                            && Math.abs(e.getLocation().getX() - centerX) <= workingRadius + 0.8
                            && Math.abs(e.getLocation().getZ() - centerZ) <= workingRadius + 0.8;
                    if (isOwnerMatch || isLegacyUnassigned) {
                        aliveTrackedMobs.add(e);
                        if (e.getWorld().equals(loc.getWorld())
                                && Math.abs(e.getLocation().getX() - centerX) <= workingRadius + 0.8
                                && Math.abs(e.getLocation().getZ() - centerZ) <= workingRadius + 0.8
                                && Math.abs(e.getLocation().getY() - centerY) <= 2.5) {
                            inRangeMobs.add(e);
                        }
                        minion.trackSpawnedMob(e.getUniqueId());
                    }
                }
            }
        }

        List<Block> working = minion.getWorkingCropBlocks(); // at Y
        List<Location> validLocs = new ArrayList<>();
        int foreignObstructions = 0;

        for (Block b : working) {
            if (isUnsafeSpotForMinionWork(b, minion)) {
                continue;
            }
            if (b.getType().isAir() || !b.getType().isSolid()) {
                validLocs.add(b.getLocation().add(0.5, 0.0, 0.5));
            } else {
                foreignObstructions++;
            }
        }

        boolean isPartiallyObstructed = foreignObstructions > 0 && !validLocs.isEmpty();

        // 1. If we have fewer than cap mobs spawned total: SPAWN A MOB (fill up the
        // arena first, just like Miner places blocks)
        if (aliveTrackedMobs.size() < cap && !validLocs.isEmpty()) {
            updateObstructionState(minion, isPartiallyObstructed);
            Location spawnLoc = getRandomElement(validLocs);
            Entity spawned = MythicMobsHook.spawnMob(def.getTargetMob(), spawnLoc, disableAi, minion.getId());

            if (spawned != null && spawned.isValid()) {
                minion.trackSpawnedMob(spawned.getUniqueId());
                MinionAnimation.playCombatSpawnAnimation(minion, spawnLoc.getBlock());
                finishCycleState(minion, true);
                return;
            }
            // If physical spawn returned null (e.g. peaceful mode or region deny), fall
            // through to harvest directly
        }

        // 2. Once pen reaches cap (or if no spawn space), SLAUGHTER A MOB IN RANGE
        if (!inRangeMobs.isEmpty()) {
            updateObstructionState(minion, isPartiallyObstructed);
            Entity target = inRangeMobs.get(0);
            minion.untrackSpawnedMob(target.getUniqueId());
            MinionAnimation.playCombatAttackAnimation(minion, target.getLocation().getBlock());
            target.remove();

            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 3);
            finishCycleState(minion, false);
            return;
        }

        // 3. If all cap mobs exist, but ALL are outside the minion's 5x5 boundary: STOP
        // WORKING & SHOW STATUS
        if (aliveTrackedMobs.size() >= cap && inRangeMobs.isEmpty()) {
            finishCycleState(minion, minion.wasLastActionPlace(), MinionState.NO_MOBS_IN_RANGE);
            return;
        }

        // 4. If the entire 5x5 area is blocked with solid blocks and no mobs exist: NO
        // SPACE
        if (validLocs.isEmpty()) {
            setNoSpaceState(minion);
            return;
        }

        // 4. Fallback: If physical entity spawning was blocked (peaceful difficulty or
        // region deny) but space exists:
        // Perform virtual harvest action so the minion never freezes for players
        MinionAnimation.playCombatAttackAnimation(minion, loc.getBlock());
        awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 3);
        finishCycleState(minion, false);
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================
    private void awardHarvest(Minion minion, MinionDefinition def, int harvestCount, int xpPerCount) {
        MinionDropPipeline.awardHarvest(minion, def, harvestCount, xpPerCount);
    }

    private void executePlace(Minion minion, Block target, Material placeMat) {
        target.setType(placeMat);
        MinionAnimation.playPlaceAnimation(minion, target);
        finishCycleState(minion, true, minion.getState());
    }

    private void executeMine(Minion minion, Block target, MinionDefinition def, int xp) {
        MinionAnimation.playMineAnimation(minion, target);
        target.setType(Material.AIR);

        awardHarvest(minion, def, 1, xp);
        finishCycleState(minion, false, minion.getState());
    }

    private boolean isMatchingTargetBlock(Material type, Material targetBlock, Minion minion) {
        if (type == targetBlock)
            return true;
        if (minion.getType() != null) {
            if (type == minion.getType().getTargetMaterial() || type == minion.getType().getPlacedMaterial())
                return true;
            if (minion.getType() == MinionType.COBBLESTONE && (type == Material.COBBLESTONE || type == Material.STONE))
                return true;
            if (targetBlock == Material.DIAMOND_ORE && type == Material.DEEPSLATE_DIAMOND_ORE)
                return true;
            if (targetBlock == Material.IRON_ORE && type == Material.DEEPSLATE_IRON_ORE)
                return true;
        }
        return false;
    }

    private void finishCycleState(Minion minion, boolean wasPlace) {
        finishCycleState(minion, wasPlace, MinionState.IDLE);
    }

    private void finishCycleState(Minion minion, boolean wasPlace, MinionState nextState) {
        minion.setLastActionWasPlace(wasPlace);
        minion.setLastActionTime(clock.getAsLong());
        minion.setState(nextState);
        if (org.bukkit.Bukkit.getServer() != null) {
            MinionHologram.updateHologram(minion);
        }
    }

    private boolean isSoil(Material mat) {
        return isSoilStatic(mat);
    }

    public static boolean isSoilStatic(Material mat) {
        return MinionWorkSafety.isSoilStatic(mat);
    }

    private boolean isStemCrop(Material mat) {
        return mat == Material.PUMPKIN || mat == Material.MELON;
    }

    private boolean isMushroom(Material mat) {
        return mat == Material.RED_MUSHROOM || mat == Material.BROWN_MUSHROOM;
    }

    private void updateObstructionState(Minion minion, boolean partiallyObstructed) {
        if (partiallyObstructed) {
            minion.setState(MinionState.PARTIALLY_OBSTRUCTED);
        } else {
            minion.setState(MinionState.IDLE);
        }
    }

    private void setNoSpaceState(Minion minion) {
        minion.setLastActionTime(clock.getAsLong());
        if (minion.getState() != MinionState.NO_SPACE) {
            minion.setState(MinionState.NO_SPACE);
            if (org.bukkit.Bukkit.getServer() != null) {
                MinionHologram.updateHologram(minion);
                MinionAnimation.syncStatusPose(minion);
            }
        }
    }

    private ItemStack determineDropItem(Minion minion, MinionDefinition def) {
        return MinionDropPipeline.determineDropItem(minion, def);
    }

    private boolean isUnsafeSpotForMinionWork(Block block, Minion minion) {
        return MinionWorkSafety.isUnsafeSpotForMinionWork(block, minion, minionManager);
    }

    private void triggerOccasionalDialogue(Minion minion) {
        if (minion == null)
            return;
        if (!com.minionx.util.FeatureToggle.isDialoguesEnabled()) {
            return;
        }

        // If minion is currently speaking, do not interrupt
        if (minion.hasActiveDialogue()) {
            return;
        }

        // 5% chance per tick to speak
        if (randomPercentSupplier.getAsInt() >= 5) {
            return;
        }

        List<String> pool = null;
        String arch = minion.getDefinition() != null ? minion.getDefinition().getArchetype().name().toLowerCase()
                : "general";
        if (MinionX.getInstance() != null) {
            pool = MinionX.getInstance().getDialogues(arch);
            if (pool == null || pool.isEmpty()) {
                pool = MinionX.getInstance().getDialogues("general");
            }
        }

        if (pool == null || pool.isEmpty()) {
            pool = List.of(
                    "Hard at work!",
                    "Look at all these resources!",
                    "Can't stop, won't stop!",
                    "Efficiency at its finest!",
                    "Another one for the collection!");
        }

        String msg = pool.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(pool.size()));
        long durationSec = MinionX.getInstance() != null ? MinionX.getInstance().getDialogueLong("duration-seconds", 5L)
                : 5L;
        minion.speak(msg, durationSec * 1000L);
        MinionHologram.updateHologram(minion);
    }

    private static <T> T getRandomElement(List<T> list) {
        if (list == null || list.isEmpty())
            return null;
        if (list.size() == 1)
            return list.get(0);
        return list.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(list.size()));
    }

}
