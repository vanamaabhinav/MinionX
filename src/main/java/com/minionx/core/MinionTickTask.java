package com.minionx.core;

import com.minionx.quarantine.QuarantineManager;

import com.minionx.MinionX;
import com.minionx.api.*;
import com.minionx.hook.MythicMobsHook;

import com.minionx.visual.MinionAnimation;
import com.minionx.visual.MinionHologram;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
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
            case COMBAT -> tickCombatMinion(minion, def, dropItem);
            case FORAGING -> tickForagingMinion(minion, def);
            case FARMING -> tickFarmingMinion(minion, def, dropItem);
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
        if (type == null)
            return true;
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
        if (block == null)
            return false;
        int radius = Math.max(1, exclusionRadius);
        int bx = block.getX();
        int bz = block.getZ();

        if (saplings != null) {
            for (Block s : saplings) {
                if (s == null)
                    continue;
                if (s.getWorld() != null && !s.getWorld().equals(block.getWorld()))
                    continue;
                if (Math.abs(s.getX() - bx) <= radius && Math.abs(s.getZ() - bz) <= radius) {
                    return true;
                }
            }
        }

        if (logs != null) {
            for (Block l : logs) {
                if (l == null)
                    continue;
                if (l.getWorld() != null && !l.getWorld().equals(block.getWorld()))
                    continue;
                if (Math.abs(l.getX() - bx) <= radius && Math.abs(l.getZ() - bz) <= radius) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Maps the 6 registered Foraging species to Bukkit/Paper {@link TreeType}.
     * Excludes unsupported newer-version types (e.g. 1.21.2+ Pale Oak) and
     * unregistered wood species.
     */
    public static TreeType resolveVanillaTreeType(Material targetLog) {
        if (targetLog == null)
            return TreeType.TREE;
        return switch (targetLog) {
            case OAK_LOG, OAK_WOOD -> TreeType.TREE;
            case BIRCH_LOG, BIRCH_WOOD -> TreeType.BIRCH;
            case SPRUCE_LOG, SPRUCE_WOOD -> TreeType.REDWOOD;
            case DARK_OAK_LOG, DARK_OAK_WOOD -> TreeType.DARK_OAK;
            case ACACIA_LOG, ACACIA_WOOD -> TreeType.ACACIA;
            case JUNGLE_LOG, JUNGLE_WOOD -> TreeType.SMALL_JUNGLE;
            default -> null;
        };
    }

    /**
     * Per-species horizontal exclusion radius (trunk-to-trunk minimum distance =
     * exclusion + 1)
     * so wider 5x5-7x7 canopies (Spruce, Dark Oak, Jungle) do not crowd adjacent
     * planting spots.
     */
    public static int getTreeExclusionRadius(Material targetLog) {
        if (targetLog == null)
            return 1;
        return switch (targetLog) {
            case SPRUCE_LOG, SPRUCE_WOOD,
                    DARK_OAK_LOG, DARK_OAK_WOOD,
                    JUNGLE_LOG, JUNGLE_WOOD ->
                2;
            default -> 1;
        };
    }

    // =========================================================================
    // 2. FORAGING MINION (Spaced Grid -> Vanilla TreeType + Tracked Blocks -> Flat
    // 4 Logs)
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

        List<Block> saplingBlocks = new ArrayList<>();
        List<Block> logBlocks = new ArrayList<>();
        List<Block> plantableSpots = new ArrayList<>();

        for (Block block : cropSpots) {
            if (isUnsafeSpotForMinionWork(block, minion)) {
                continue;
            }
            Material mat = block.getType();
            Block ground = block.getRelative(BlockFace.DOWN); // Y - 1

            if (mat == saplingMat) {
                saplingBlocks.add(block);
            } else if (mat == targetLog || isMatchingSpeciesLog(mat, targetLog)) {
                logBlocks.add(block);
            } else if ((mat.isAir() || !mat.isSolid() || isNonPersistentLeaf(block, mat)) && isSoil(ground.getType())) {
                plantableSpots.add(block);
            }
        }

        // Filter plantable spots using per-species trunk spacing across the full soil
        // grid
        long now = clock.getAsLong();
        List<Block> nonAdjacentPlantable = new ArrayList<>();
        for (Block spot : plantableSpots) {
            if (!isWithinTreeSpacing(spot, saplingBlocks, logBlocks, exclusionRadius)
                    && !minion.isTreeSpotOnCooldown(spot.getLocation(), now)) {
                nonAdjacentPlantable.add(spot);
            }
        }

        // Setup / Fill-First -> Grow Saplings to Trees -> 2-Action Steady State (Plant <-> Chop)
        if (!nonAdjacentPlantable.isEmpty()) {
            executePlantSapling(minion, getRandomElement(nonAdjacentPlantable), saplingMat);
            return;
        }

        if (!saplingBlocks.isEmpty()
                && (logBlocks.isEmpty() || minion.getTotalHarvested() == 0 || saplingBlocks.size() > 1)) {
            List<Block> candidates = new ArrayList<>(saplingBlocks);
            java.util.Collections.shuffle(candidates);
            for (Block sapling : candidates) {
                if (minion.isTreeSpotOnCooldown(sapling.getLocation(), now)) {
                    continue;
                }
                if (growTree(minion, sapling, targetLog, leafMat)) {
                    return;
                }
            }
        }

        if (!logBlocks.isEmpty()) {
            executeChop(minion, getRandomElement(logBlocks), def, targetLog, leafMat);
            return;
        }

        setNoSpaceState(minion);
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
        Material origBaseMat = base.getType();
        TreeType vanillaType = resolveVanillaTreeType(logMat);

        List<Location> recordedBlocks = new ArrayList<>();
        boolean generated = false;

        if (vanillaType != null) {
            // Vanilla TreeFeature often rejects baseLoc when a sapling block is still present;
            // temporarily clear to AIR (like vanilla SaplingBlock.advanceTree) and restore if both attempts fail.
            if (origBaseMat != Material.AIR) {
                base.setType(Material.AIR, false);
            }
            generated = base.getWorld().generateTree(baseLoc, ThreadLocalRandom.current(), vanillaType, state -> {
                Block target = state.getBlock();
                boolean unsafe = isUnsafeSpotForMinionWork(target, minion);
                boolean persistentLeaf = target.getBlockData() instanceof Leaves leaves && leaves.isPersistent();
                if (!shouldAllowGeneratedTreeBlock(target, target.getType(), baseLoc, unsafe, persistentLeaf)) {
                    return false;
                }
                if (target.getY() >= baseLoc.getBlockY()) {
                    recordedBlocks.add(target.getLocation());
                }
                return true;
            });
        }

        // Species-pure compact tree fallback when vanilla generateTree cannot fit (e.g., 2x2 Dark Oak, tight canopy/walls/roofs)
        if (!generated) {
            recordedBlocks.clear();
            generated = growCompactSameSpeciesTree(minion, base, logMat, leafMat, recordedBlocks);
        }

        if (!generated || recordedBlocks.isEmpty()) {
            if (origBaseMat != Material.AIR && base.getType().isAir()) {
                base.setType(origBaseMat, false);
            }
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
     * Builds a compact tree strictly using {@code logMat} and {@code leafMat}
     * (never substituting another wood species such as Oak for Dark Oak), checking storage chest and
     * minion clearance while safely replacing non-unsafe foliage or saplings at the trunk.
     */
    public boolean growCompactSameSpeciesTree(Minion minion, Block base, Material logMat, Material leafMat,
            List<Location> recordedOut) {
        Block trunk1 = base;
        Block trunk2 = base.getRelative(0, 1, 0);
        Block trunk3 = base.getRelative(0, 2, 0);
        Block trunk4 = base.getRelative(0, 3, 0);

        if (isUnsafeSpotForMinionWork(trunk1, minion) || isUnsafeSpotForMinionWork(trunk2, minion)
                || isUnsafeSpotForMinionWork(trunk3, minion)) {
            return false;
        }
        if (!canCompactTreeReplace(trunk2, logMat) || !canCompactTreeReplace(trunk3, logMat)) {
            return false;
        }

        trunk1.setType(logMat);
        recordedOut.add(trunk1.getLocation());
        trunk2.setType(logMat);
        recordedOut.add(trunk2.getLocation());
        trunk3.setType(logMat);
        recordedOut.add(trunk3.getLocation());

        if (!isUnsafeSpotForMinionWork(trunk4, minion) && canCompactTreeReplace(trunk4, logMat)) {
            trunk4.setType(logMat);
            recordedOut.add(trunk4.getLocation());
        }

        Block topLeaf = trunk4.getRelative(0, 1, 0);
        if (!isUnsafeSpotForMinionWork(topLeaf, minion) && canCompactTreeReplace(topLeaf, leafMat)) {
            topLeaf.setType(leafMat);
            recordedOut.add(topLeaf.getLocation());
        }
        for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST }) {
            Block leaf = trunk4.getRelative(face);
            if (!isUnsafeSpotForMinionWork(leaf, minion) && canCompactTreeReplace(leaf, leafMat)) {
                leaf.setType(leafMat);
                recordedOut.add(leaf.getLocation());
            }
        }
        return true;
    }

    private boolean canCompactTreeReplace(Block b, Material allowedMat) {
        if (b == null) return false;
        Material m = b.getType();
        return m.isAir() || m == allowedMat || !m.isSolid() || isNonPersistentLeaf(b, m);
    }

    private static boolean isNonPersistentLeaf(Block block, Material mat) {
        if (mat == null || !mat.name().endsWith("_LEAVES")) return false;
        return !(block.getBlockData() instanceof Leaves leaves && leaves.isPersistent());
    }

    /**
     * Pure safety predicate check for vanilla {@code generateTree} placements.
     */
    public static boolean shouldAllowGeneratedTreeBlock(
            Block target,
            Material existingType,
            Location originBase,
            boolean isUnsafeSpot,
            boolean isPersistentLeaf) {
        if (target == null || existingType == null || originBase == null || isUnsafeSpot) {
            return false;
        }
        boolean isOriginCol = target.getX() == originBase.getBlockX() && target.getZ() == originBase.getBlockZ();
        if (target.getY() < originBase.getBlockY()) {
            // Only allow vanilla tree generator to turn soil directly under trunk root to
            // dirt
            return isOriginCol && target.getY() == originBase.getBlockY() - 1 && isSoilStatic(existingType);
        }
        if (target.getY() == originBase.getBlockY() && isOriginCol) {
            return true;
        }
        if (existingType.isAir()) {
            return true;
        }
        return !isPersistentLeaf && existingType.name().endsWith("_LEAVES");
    }

    public void executeChop(Minion minion, Block target, MinionDefinition def, Material targetLog, Material leafMat) {
        MinionAnimation.playForagingChopAnimation(minion, target);

        boolean emitParticles = com.minionx.util.FeatureToggle.isParticlesEnabled()
                && MinionAnimation.isAnyPlayerWithinRange(target.getLocation(), MinionAnimation.CULLING_RADIUS_SQUARED);

        List<Location> tracked = minion.consumeTrackedTreeAt(target.getLocation());
        if (tracked != null && !tracked.isEmpty()) {
            if (minionManager != null) {
                minionManager.unregisterTrackedTreeBlocksOwnedBy(minion.getMinionId(), tracked);
            }
            for (Location loc : tracked) {
                if (loc == null || loc.getWorld() == null)
                    continue;
                Block b = loc.getBlock();
                if (isUnsafeSpotForMinionWork(b, minion))
                    continue;
                Material bType = b.getType();
                if (bType == targetLog || isMatchingSpeciesLog(bType, targetLog)
                        || bType == leafMat || bType.name().endsWith("_LEAVES")) {
                    if (emitParticles && (bType == targetLog || isMatchingSpeciesLog(bType, targetLog))) {
                        ServerCompatibilityUtil.spawnBlockBreakParticles(b.getLocation().add(0.5, 0.5, 0.5),
                                b.getBlockData(), 8, 0.3, 0.3, 0.3);
                    }
                    b.setType(Material.AIR);
                }
            }
        } else {
            // Generous BFS fallback (cap 64 logs, horizontal radius + 4, species logs only,
            // never persistent leaves)
            List<Block> fallbackLogs = collectFallbackTreeBlocks(target, targetLog, minion.getLocation(),
                    minion.getWorkingRadius(), FORAGING_FALLBACK_MAX_LOGS);
            Set<Block> leavesToClear = new HashSet<>();
            for (Block log : fallbackLogs) {
                if (isUnsafeSpotForMinionWork(log, minion))
                    continue;
                for (int ox = -3; ox <= 3; ox++) {
                    for (int oz = -3; oz <= 3; oz++) {
                        for (int oy = -1; oy <= 3; oy++) {
                            Block nearby = log.getRelative(ox, oy, oz);
                            if (nearby.getType() == leafMat && !isUnsafeSpotForMinionWork(nearby, minion)) {
                                if (!(nearby.getBlockData() instanceof Leaves leaves) || !leaves.isPersistent()) {
                                    leavesToClear.add(nearby);
                                }
                            }
                        }
                    }
                }
            }
            for (Block log : fallbackLogs) {
                if (isUnsafeSpotForMinionWork(log, minion))
                    continue;
                if (emitParticles) {
                    ServerCompatibilityUtil.spawnBlockBreakParticles(log.getLocation().add(0.5, 0.5, 0.5),
                            log.getBlockData(), 8, 0.3, 0.3, 0.3);
                }
                log.setType(Material.AIR);
            }
            for (Block leaf : leavesToClear) {
                leaf.setType(Material.AIR);
            }
        }

        awardHarvest(minion, def, FORAGING_HARVEST_LOGS, def.getXpPerHarvest());
        finishCycleState(minion, false);
    }

    /**
     * Species-pure BFS fallback collecting connected trunk/branch logs of
     * {@code targetLog} up to {@code maxLogs}
     * within {@code workingRadius + 4} horizontal bounds of the minion.
     */
    public static List<Block> collectFallbackTreeBlocks(Block start, Material targetLog, Location minionLoc,
            int workingRadius, int maxLogs) {
        List<Block> result = new ArrayList<>();
        if (start == null || targetLog == null || minionLoc == null)
            return result;

        int minY = minionLoc.getBlockY();
        int bound = Math.max(4, workingRadius + 4);
        int cx = minionLoc.getBlockX();
        int cz = minionLoc.getBlockZ();

        Queue<Block> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        queue.add(start);
        visited.add(start.getX() + ":" + start.getY() + ":" + start.getZ());

        while (!queue.isEmpty() && result.size() < maxLogs) {
            Block curr = queue.poll();
            if (!isMatchingSpeciesLog(curr.getType(), targetLog))
                continue;
            result.add(curr);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0)
                            continue;
                        Block next = curr.getRelative(dx, dy, dz);
                        if (next.getY() < minY)
                            continue;
                        if (Math.abs(next.getX() - cx) > bound || Math.abs(next.getZ() - cz) > bound)
                            continue;
                        String key = next.getX() + ":" + next.getY() + ":" + next.getZ();
                        if (visited.add(key) && isMatchingSpeciesLog(next.getType(), targetLog)) {
                            queue.add(next);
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
    private void tickFarmingMinion(Minion minion, MinionDefinition def, ItemStack dropItem) {
        // Animal Husbandry Farming minions (Cow, Pig, Chicken, Sheep, Rabbit) spawn and
        // harvest mobs
        if (def.getTargetMob() != null && !def.getTargetMob().isEmpty()) {
            tickCombatMinion(minion, def, dropItem);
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
            boolean clearableSurface = mat.isAir() || isReplaceableGroundCover(mat);

            if (isNetherWart) {
                if (groundType != Material.SOUL_SAND)
                    continue;
            } else {
                if (groundType == Material.DIRT || groundType == Material.GRASS_BLOCK
                        || groundType == Material.COARSE_DIRT || groundType == Material.ROOTED_DIRT
                        || groundType == Material.PODZOL) {
                    if (clearableSurface) {
                        untilledDirt.add(cropBlock);
                    }
                    continue;
                }
                if (groundType != Material.FARMLAND) {
                    continue;
                }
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

        // Setup / Fill-First: till all dirt, plant all spots, and grow every planted crop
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

    private static boolean isReplaceableGroundCover(Material mat) {
        if (mat == null) return false;
        String name = mat.name();
        return mat == Material.SHORT_GRASS || mat == Material.TALL_GRASS || mat == Material.FERN
                || mat == Material.LARGE_FERN || mat == Material.DEAD_BUSH || mat == Material.SNOW
                || name.equals("GRASS");
    }

    private void tillAndPlantSoilCrop(Minion minion, Block target, Material cropMat) {
        Block ground = target.getRelative(BlockFace.DOWN);
        ground.setType(Material.FARMLAND);
        if (ground.getBlockData() instanceof org.bukkit.block.data.type.Farmland farmland) {
            farmland.setMoisture(7);
            ground.setBlockData(farmland);
        }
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
        target.setType(Material.AIR); // Clean break to AIR so next action replants cleanly (2-action Hypixel loop)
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

        List<Block> fruitBlocks = new ArrayList<>();
        List<Block> matureStems = new ArrayList<>();
        List<Block> growingStems = new ArrayList<>();
        List<Block> openFarmland = new ArrayList<>();
        List<Block> openFruitGrounds = new ArrayList<>();
        List<Block> untilledStemSoil = new ArrayList<>();

        for (Block b : cropSpots) {
            if (isUnsafeSpotForMinionWork(b, minion)) {
                continue;
            }
            Block ground = b.getRelative(BlockFace.DOWN);
            Material gMat = ground.getType();
            Material mat = b.getType();
            boolean clearableSurface = mat.isAir() || isReplaceableGroundCover(mat);

            if (mat == fruitMat) {
                fruitBlocks.add(b);
                continue;
            }

            if (gMat == Material.DIRT || gMat == Material.GRASS_BLOCK
                    || gMat == Material.COARSE_DIRT || gMat == Material.ROOTED_DIRT
                    || gMat == Material.PODZOL || gMat == Material.MOSS_BLOCK) {
                if (clearableSurface) {
                    untilledStemSoil.add(b);
                    // Vanilla stems grow Pumpkins/Melons onto Dirt/Grass directly as well as Farmland
                    openFruitGrounds.add(b);
                }
                continue;
            }
            if (gMat != Material.FARMLAND)
                continue;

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
                openFarmland.add(b);
                openFruitGrounds.add(b);
            }
        }

        // Fruits can spawn on Farmland or valid Soil orthogonally adjacent to a stem (mature or attached)
        List<Block> adjacentFruitSpots = new ArrayList<>();
        for (Block open : openFruitGrounds) {
            if (isOrthogonallyAdjacentToAny(open, matureStems)) {
                adjacentFruitSpots.add(open);
            }
        }

        int maxStems = Math.max(6, cropSpots.size() / 4); // Scales cleanly: 6 (5x5), 12 (7x7), 20 (9x9)
        int totalStems = matureStems.size() + growingStems.size();

        // Setup Step 1: Till and plant all stems up to maxStems first
        if (totalStems < maxStems && (!untilledStemSoil.isEmpty() || !openFarmland.isEmpty())) {
            Block target = !untilledStemSoil.isEmpty()
                    ? getRandomElement(untilledStemSoil)
                    : getRandomElement(openFarmland);
            Block ground = target.getRelative(BlockFace.DOWN);
            if (ground.getType() != Material.FARMLAND) {
                ground.setType(Material.FARMLAND);
                if (ground.getBlockData() instanceof org.bukkit.block.data.type.Farmland farmland) {
                    farmland.setMoisture(7);
                    ground.setBlockData(farmland);
                }
                MinionAnimation.playFarmingTillAnimation(minion, target);
            } else {
                MinionAnimation.playFarmingPlantAnimation(minion, target);
            }
            target.setType(stemMat);
            finishCycleState(minion, true);
            return;
        }

        // Setup Step 2: Mature all planted stems to max age (7) before producing or harvesting fruits
        if (!growingStems.isEmpty() && (minion.getTotalHarvested() == 0 || growingStems.size() > 1)) {
            matureCropFallback(minion, getRandomElement(growingStems));
            return;
        }

        // Setup Step 3: Ensure every mature stem produces an adjacent fruit before entering the steady harvest loop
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
        if (!setupFruitSpots.isEmpty() && minion.getTotalHarvested() == 0) {
            Block target = getRandomElement(setupFruitSpots);
            target.setType(fruitMat);
            MinionAnimation.playFarmingPlantAnimation(minion, target);
            finishCycleState(minion, true);
            return;
        }

        // Steady-State Loop: Harvest ripe fruit <-> Spawn new fruit beside mature stem
        if (!fruitBlocks.isEmpty() && (minion.wasLastActionPlace() || adjacentFruitSpots.isEmpty())) {
            Block target = getRandomElement(fruitBlocks);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            // Break fruit with physics=true so vanilla ATTACHED_*_STEM reverts cleanly to normal stem at age 7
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
        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        List<Block> harvestableTops = new ArrayList<>();
        List<Block> growableBases = new ArrayList<>();
        List<Block> plantableSpots = new ArrayList<>();

        for (Block b : cropSpots) {
            if (isUnsafeSpotForMinionWork(b, minion)) {
                continue;
            }
            Block ground = b.getRelative(BlockFace.DOWN);
            Material groundMat = ground.getType();
            boolean validSoil = (groundMat == Material.DIRT || groundMat == Material.GRASS_BLOCK
                    || groundMat == Material.SAND || groundMat == Material.RED_SAND)
                    && hasAdjacentWater(ground);

            if (!validSoil)
                continue;

            Material mat = b.getType();
            if (mat == Material.SUGAR_CANE) {
                Block top1 = b.getRelative(0, 1, 0);
                Block top2 = b.getRelative(0, 2, 0);

                if (top2.getType() == Material.SUGAR_CANE && !isUnsafeSpotForMinionWork(top2, minion)) {
                    harvestableTops.add(top2);
                } else if (top1.getType() == Material.SUGAR_CANE && !isUnsafeSpotForMinionWork(top1, minion)) {
                    harvestableTops.add(top1);
                } else if (top1.getType().isAir() && !isUnsafeSpotForMinionWork(top1, minion)) {
                    growableBases.add(b);
                }
            } else if (mat.isAir()) {
                plantableSpots.add(b);
            }
        }

        if (!plantableSpots.isEmpty()) {
            Block target = getRandomElement(plantableSpots);
            target.setType(Material.SUGAR_CANE);
            MinionAnimation.playFarmingPlantAnimation(minion, target);
            finishCycleState(minion, true);
            return;
        }

        if (!growableBases.isEmpty() && (minion.getTotalHarvested() == 0 || growableBases.size() > 1)) {
            Block base = getRandomElement(growableBases);
            Block top1 = base.getRelative(0, 1, 0);
            top1.setType(Material.SUGAR_CANE);
            MinionAnimation.playFarmingPlantAnimation(minion, top1);
            finishCycleState(minion, true);
            return;
        }

        if (!harvestableTops.isEmpty() && (minion.wasLastActionPlace() || growableBases.isEmpty())) {
            Block target = getRandomElement(harvestableTops);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            target.setType(Material.AIR);
            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
            finishCycleState(minion, false);
            return;
        }

        if (!growableBases.isEmpty()) {
            Block base = getRandomElement(growableBases);
            Block top1 = base.getRelative(0, 1, 0);
            top1.setType(Material.SUGAR_CANE);
            MinionAnimation.playFarmingPlantAnimation(minion, top1);
            finishCycleState(minion, true);
            return;
        }

        setNoSpaceState(minion);
    }

    private void tickCactusMinion(Minion minion, MinionDefinition def) {
        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        List<Block> harvestableTops = new ArrayList<>();
        List<Block> growableBases = new ArrayList<>();
        List<Block> plantableSpots = new ArrayList<>();

        for (Block b : cropSpots) {
            if (isUnsafeSpotForMinionWork(b, minion) || hasOrthogonalCactusObstruction(b, minion)) {
                continue;
            }
            Block ground = b.getRelative(BlockFace.DOWN);
            Material groundMat = ground.getType();
            if (groundMat != Material.SAND && groundMat != Material.RED_SAND)
                continue;

            if ((b.getX() + b.getZ()) % 2 != 0)
                continue;

            Material mat = b.getType();
            if (mat == Material.CACTUS) {
                Block top1 = b.getRelative(0, 1, 0);
                Block top2 = b.getRelative(0, 2, 0);

                if (top2.getType() == Material.CACTUS && !isUnsafeSpotForMinionWork(top2, minion)) {
                    harvestableTops.add(top2);
                } else if (top1.getType() == Material.CACTUS && !isUnsafeSpotForMinionWork(top1, minion)) {
                    harvestableTops.add(top1);
                } else if (top1.getType().isAir() && !isUnsafeSpotForMinionWork(top1, minion)
                        && !hasOrthogonalCactusObstruction(top1, minion)) {
                    growableBases.add(b);
                }
            } else if (mat.isAir()) {
                plantableSpots.add(b);
            }
        }

        if (!plantableSpots.isEmpty()) {
            Block target = getRandomElement(plantableSpots);
            target.setType(Material.CACTUS);
            MinionAnimation.playFarmingPlantAnimation(minion, target);
            finishCycleState(minion, true);
            return;
        }

        if (!growableBases.isEmpty() && (minion.getTotalHarvested() == 0 || growableBases.size() > 1)) {
            Block base = getRandomElement(growableBases);
            Block top1 = base.getRelative(0, 1, 0);
            top1.setType(Material.CACTUS);
            MinionAnimation.playFarmingPlantAnimation(minion, top1);
            finishCycleState(minion, true);
            return;
        }

        if (!harvestableTops.isEmpty() && (minion.wasLastActionPlace() || growableBases.isEmpty())) {
            Block target = getRandomElement(harvestableTops);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            target.setType(Material.AIR);
            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
            finishCycleState(minion, false);
            return;
        }

        if (!growableBases.isEmpty()) {
            Block base = getRandomElement(growableBases);
            Block top1 = base.getRelative(0, 1, 0);
            top1.setType(Material.CACTUS);
            MinionAnimation.playFarmingPlantAnimation(minion, top1);
            finishCycleState(minion, true);
            return;
        }

        setNoSpaceState(minion);
    }

    private boolean hasOrthogonalCactusObstruction(Block target, Minion minion) {
        for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST }) {
            Block neighbor = target.getRelative(face);
            if (!neighbor.getType().isAir() || isStorageBlock(neighbor, minion) || isMinionOccupiedBlock(neighbor)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether a block spot can host a mushroom: Podzol/Mycelium at any
     * light,
     * or Dirt/Grass/Coarse Dirt when the AIR block above soil has light level <= 5.
     */
    public static boolean isValidMushroomLightSpot(Block cropBlock, Material groundMat) {
        if (cropBlock == null || groundMat == null)
            return false;
        if (groundMat == Material.PODZOL || groundMat == Material.MYCELIUM) {
            return true;
        }
        if (groundMat == Material.DIRT || groundMat == Material.GRASS_BLOCK || groundMat == Material.COARSE_DIRT) {
            // Read light on the AIR block above the soil, NEVER on the solid soil block
            // itself
            return cropBlock.getLightLevel() <= 5;
        }
        return false;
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

        // Fill-First: fill every valid mushroom spot before starting Harvest <-> Replant
        if (!plantableSpots.isEmpty()) {
            Block target = getRandomElement(plantableSpots);
            Material toPlace = unified
                    ? (ThreadLocalRandom.current().nextBoolean() ? Material.RED_MUSHROOM : Material.BROWN_MUSHROOM)
                    : targetMat;
            target.setType(toPlace);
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
        target.setType(Material.AIR);

        List<ItemStack> overrideDrops = new ArrayList<>();
        overrideDrops.add(new ItemStack(harvestedType, 1));
        awardCustomDropList(minion, def, overrideDrops, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
        finishCycleState(minion, false);
    }

    private record CocoaFace(Block podBlock, BlockFace facingTowardLog) {
    }

    /**
     * Hypixel-style Cocoa Beans minion handler:
     * 1. Harvest mature pods (COCOA age 2 -> 3x COCOA_BEANS).
     * 2. Plant pods onto existing/player-placed JUNGLE_LOG faces FIRST.
     * 3. Place missing JUNGLE_LOG posts ONLY as fallback when no open faces exist.
     * 4. Mature a growing pod if all sides are planted and none mature yet.
     */
    private void tickCocoaMinion(Minion minion, MinionDefinition def) {
        List<Block> cropSpots = minion.getWorkingCropBlocks(); // at Y
        List<Block> existingLogs = new ArrayList<>();
        List<Block> maturePods = new ArrayList<>();
        List<Block> growingPods = new ArrayList<>();
        List<CocoaFace> openPodFaces = new ArrayList<>();
        List<Block> fallbackLogSpots = new ArrayList<>();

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
            // Fallback post spot candidate at Y (over solid soil/wood, safely away from
            // minion and storage chests)
            Block ground = baseSpot.getRelative(BlockFace.DOWN);
            if (!isUnsafeSpotForMinionWork(baseSpot, minion)
                    && !isUnsafeSpotForMinionWork(baseSpot.getRelative(BlockFace.UP), minion)
                    && baseSpot.getType().isAir()
                    && baseSpot.getRelative(BlockFace.UP).getType().isAir()
                    && (isSoil(ground.getType()) || ground.getType().isSolid())) {
                fallbackLogSpots.add(baseSpot);
            }
        }

        // Inspect all cardinal faces around discovered Jungle Logs (honoring
        // player-placed wood too)
        for (Block logBlock : existingLogs) {
            for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST,
                    BlockFace.WEST }) {
                Block side = logBlock.getRelative(face);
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

        // Priority 1: Plant pods onto existing/player-placed Jungle Log faces FIRST
        if (!openPodFaces.isEmpty()) {
            CocoaFace spot = getRandomElement(openPodFaces);
            spot.podBlock().setType(Material.COCOA, false);
            if (spot.podBlock().getBlockData() instanceof Cocoa cocoa) {
                cocoa.setFacing(spot.facingTowardLog());
                cocoa.setAge(0);
                spot.podBlock().setBlockData(cocoa, false);
            }
            MinionAnimation.playFarmingPlantAnimation(minion, spot.podBlock());
            finishCycleState(minion, true);
            return;
        }

        // Priority 2: Fallback - place missing Jungle Log pillar if no open pod faces exist
        List<Block> spacedFallback = new ArrayList<>();
        for (Block cand : fallbackLogSpots) {
            if (!isWithinTreeSpacing(cand, null, existingLogs, 1) && !hasAdjacentCactus(cand)) {
                spacedFallback.add(cand);
            }
        }
        if (existingLogs.size() < 2 && !spacedFallback.isEmpty() && minion.getTotalHarvested() == 0) {
            Block baseSpot = getRandomElement(spacedFallback);
            baseSpot.setType(Material.JUNGLE_LOG);
            Block upper = baseSpot.getRelative(BlockFace.UP);
            if (!isUnsafeSpotForMinionWork(upper, minion) && upper.getType().isAir()) {
                upper.setType(Material.JUNGLE_LOG);
            }
            MinionAnimation.playForagingChopAnimation(minion, baseSpot);
            finishCycleState(minion, true);
            return;
        }

        // Priority 3: Mature planted pods to max age before starting harvests during setup
        if (!growingPods.isEmpty() && (minion.getTotalHarvested() == 0 || growingPods.size() > 1)) {
            matureCropFallback(minion, getRandomElement(growingPods));
            return;
        }

        // Priority 4: Harvest mature Cocoa pod in 2-action steady state
        if (!maturePods.isEmpty()) {
            Block target = getRandomElement(maturePods);
            MinionAnimation.playFarmingHarvestAnimation(minion, target);
            target.setType(Material.AIR, true);
            awardHarvest(minion, def, 1, def.getXpPerHarvest() > 0 ? def.getXpPerHarvest() : 1);
            finishCycleState(minion, false);
            return;
        }

        if (!spacedFallback.isEmpty()) {
            Block baseSpot = getRandomElement(spacedFallback);
            baseSpot.setType(Material.JUNGLE_LOG);
            Block upper = baseSpot.getRelative(BlockFace.UP);
            if (!isUnsafeSpotForMinionWork(upper, minion) && upper.getType().isAir()) {
                upper.setType(Material.JUNGLE_LOG);
            }
            MinionAnimation.playForagingChopAnimation(minion, baseSpot);
            finishCycleState(minion, true);
            return;
        }

        // Priority 5: Mature remaining growing pod if none are mature yet
        if (!growingPods.isEmpty()) {
            matureCropFallback(minion, getRandomElement(growingPods));
            return;
        }

        setNoSpaceState(minion);
    }

    private boolean hasAdjacentCactus(Block target) {
        for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST }) {
            if (target.getRelative(face).getType() == Material.CACTUS) {
                return true;
            }
        }
        return false;
    }

    // =========================================================================
    // 4. COMBAT & HUSBANDRY MINION (Mobs spawn at Y elevation)
    // =========================================================================
    private void tickCombatMinion(Minion minion, MinionDefinition def, ItemStack dropItem) {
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
                minion.setLastActionWasPlace(true);
                minion.setLastActionTime(clock.getAsLong());
                minion.setState(MinionState.IDLE);
                MinionHologram.updateHologram(minion);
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

            minion.setLastActionWasPlace(false);
            minion.setLastActionTime(clock.getAsLong());
            minion.setState(MinionState.IDLE);
            MinionHologram.updateHologram(minion);
            return;
        }

        // 3. If all cap mobs exist, but ALL are outside the minion's 5x5 boundary: STOP
        // WORKING & SHOW STATUS
        if (aliveTrackedMobs.size() >= cap && inRangeMobs.isEmpty()) {
            minion.setState(MinionState.NO_MOBS_IN_RANGE);
            minion.setLastActionTime(clock.getAsLong());
            MinionHologram.updateHologram(minion);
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
        minion.setLastActionWasPlace(false);
        minion.setLastActionTime(clock.getAsLong());
        minion.setState(MinionState.IDLE);
        MinionHologram.updateHologram(minion);
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================
    private void awardHarvest(Minion minion, MinionDefinition def, int harvestCount, int xpPerCount) {
        awardCustomDropList(minion, def, def.rollDrops(harvestCount), harvestCount, xpPerCount);
    }

    private void awardCustomDropList(Minion minion, MinionDefinition def, List<ItemStack> rolled, int harvestCount,
            int xpPerCount) {
        boolean hasSmelter = minion.hasUpgrade(MinionUpgradeType.AUTO_SMELTER)
                || minion.hasUpgradeBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SMELTER);

        List<ItemStack> finalDrops = new ArrayList<>();
        for (ItemStack item : rolled) {
            ItemStack drop = item.clone();
            if (hasSmelter) {
                drop = CompressionManager.applyAutoSmelt(drop);
            }
            finalDrops.add(drop);
        }

        // Evaluate Spreading & Bonus Drops
        if (com.minionx.util.FeatureToggle.isUpgradesEnabled()) {
            CustomUpgrade u1 = minion.getCustomUpgrade1();
            if (u1 != null && u1.isSpreading()) {
                for (com.minionx.api.BonusDropEntry b : u1.getSpreadingItems()) {
                    if (Math.random() < b.getChance()) {
                        finalDrops.add(b.createItemStack());
                    }
                }
            }
            CustomUpgrade u2 = minion.getCustomUpgrade2();
            if (u2 != null && u2.isSpreading()) {
                for (com.minionx.api.BonusDropEntry b : u2.getSpreadingItems()) {
                    if (Math.random() < b.getChance()) {
                        finalDrops.add(b.createItemStack());
                    }
                }
            }
        }

        int totalXp = (xpPerCount > 0 ? xpPerCount : 1) * harvestCount;

        // Fire MinionHarvestEvent
        com.minionx.api.event.MinionHarvestEvent event = new com.minionx.api.event.MinionHarvestEvent(minion,
                finalDrops, totalXp);
        if (org.bukkit.Bukkit.getServer() != null) {
            org.bukkit.Bukkit.getPluginManager().callEvent(event);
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

    private void executePlace(Minion minion, Block target, Material placeMat) {
        target.setType(placeMat);
        MinionAnimation.playPlaceAnimation(minion, target);
        minion.setLastActionWasPlace(true);
        minion.setLastActionTime(clock.getAsLong());
        MinionHologram.updateHologram(minion);
    }

    private void executeMine(Minion minion, Block target, MinionDefinition def, int xp) {
        MinionAnimation.playMineAnimation(minion, target);
        target.setType(Material.AIR);

        awardHarvest(minion, def, 1, xp);

        minion.setLastActionWasPlace(false);
        minion.setLastActionTime(clock.getAsLong());
        MinionHologram.updateHologram(minion);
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
        minion.setLastActionWasPlace(wasPlace);
        minion.setLastActionTime(clock.getAsLong());
        minion.setState(MinionState.IDLE);
        if (org.bukkit.Bukkit.getServer() != null) {
            MinionHologram.updateHologram(minion);
        }
    }

    private boolean isSoil(Material mat) {
        return isSoilStatic(mat);
    }

    public static boolean isSoilStatic(Material mat) {
        return mat == Material.DIRT || mat == Material.GRASS_BLOCK || mat == Material.COARSE_DIRT
                || mat == Material.PODZOL
                || mat == Material.ROOTED_DIRT || mat == Material.MOSS_BLOCK;
    }

    private boolean isStemCrop(Material mat) {
        return mat == Material.PUMPKIN || mat == Material.MELON;
    }

    private boolean isMushroom(Material mat) {
        return mat == Material.RED_MUSHROOM || mat == Material.BROWN_MUSHROOM;
    }

    private boolean hasAdjacentWater(Block ground) {
        for (BlockFace face : new BlockFace[] { BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST }) {
            Material relative = ground.getRelative(face).getType();
            if (relative == Material.WATER)
                return true;
        }
        return false;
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
        ItemStack drop = def.getExactDropItem();
        boolean hasSmelter = minion.hasUpgrade(MinionUpgradeType.AUTO_SMELTER)
                || minion.hasUpgradeBehavior(CustomUpgrade.UpgradeBehavior.AUTO_SMELTER);
        if (hasSmelter) {
            return CompressionManager.applyAutoSmelt(drop);
        }
        return drop;
    }

    /**
     * Checks whether a block is any linked/registered storage container (including
     * custom storages.yml
     * container types and DoubleChest halves).
     */
    private boolean isStorageBlock(Block block, Minion minion) {
        if (block == null)
            return false;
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
        if (org.bukkit.Bukkit.getServer() != null) {
            if (block.getState() instanceof org.bukkit.block.TileState tile
                    && tile.getPersistentDataContainer().has(
                            com.minionx.listener.MinionStorageListener.STORAGE_BLOCK_KEY,
                            org.bukkit.persistence.PersistentDataType.BYTE)) {
                return true;
            }
            if (minionManager != null
                    && block.getState() instanceof org.bukkit.block.Chest chest
                    && chest.getInventory().getHolder() instanceof org.bukkit.block.DoubleChest doubleChest) {
                Location otherHalf = com.minionx.listener.MinionStorageListener.resolveOtherDoubleChestHalf(doubleChest,
                        block.getLocation());
                if (otherHalf != null && minionManager.isStorageBlock(otherHalf)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Checks whether a block overlaps a storage container OR occupies the Y + 1
     * clearance slot
     * directly above a non-Barrel storage chest.
     */
    private boolean isStorageClearanceBlocked(Block block, Minion minion) {
        if (block == null)
            return true;
        if (isStorageBlock(block, minion)) {
            return true;
        }
        Block below = block.getRelative(BlockFace.DOWN);
        Material belowType = below.getType();
        if (belowType == Material.CHEST || belowType == Material.TRAPPED_CHEST || belowType == Material.ENDER_CHEST) {
            return true;
        }
        return belowType != Material.BARREL && isStorageBlock(below, minion);
    }

    /**
     * Protects the 1x2 standing column of this minion and any neighboring minion.
     */
    private boolean isMinionOccupiedBlock(Block block) {
        if (block == null || minionManager == null)
            return false;
        return minionManager.getMinionAt(block.getLocation()) != null
                || minionManager.getMinionAt(block.getRelative(BlockFace.DOWN).getLocation()) != null;
    }

    private boolean isUnsafeSpotForMinionWork(Block block, Minion minion) {
        return isStorageClearanceBlocked(block, minion) || isMinionOccupiedBlock(block);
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
