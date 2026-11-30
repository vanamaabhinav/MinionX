package com.minionx.visual;

import com.minionx.MinionX;
import com.minionx.api.MinionState;
import com.minionx.core.Minion;
import com.minionx.quarantine.QuarantineManager;
import com.minionx.util.FeatureToggle;
import com.minionx.util.ServerCompatibilityUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.EulerAngle;

/**
 * Handles minion arm swinging, target-oriented rotation, state-change idle poses,
 * distance culling, and archetype-appropriate sound/particle effects.
 */
public class MinionAnimation {

    public static final EulerAngle RESTING_ARM_POSE = new EulerAngle(0.0, 0.0, 0.0);
    public static final EulerAngle SWING_ARM_POSE = new EulerAngle(Math.toRadians(-50), 0.0, Math.toRadians(15));
    public static final EulerAngle RESTING_HEAD_POSE = new EulerAngle(0.0, 0.0, 0.0);
    public static final EulerAngle WORK_DOWN_HEAD_POSE = new EulerAngle(Math.toRadians(20), 0.0, 0.0);
    public static final EulerAngle SLEEPING_HEAD_POSE = new EulerAngle(Math.toRadians(28), 0.0, 0.0);

    public static final double CULLING_RADIUS_SQUARED = 24.0 * 24.0;
    public static final long EFFECT_COOLDOWN_TICKS = 10L;

    public enum ParticleStyle {
        NONE,
        BLOCK_PLACE_SMALL,
        BLOCK_BREAK_LARGE,
        HAPPY_BURST,
        HAPPY_SPRINKLE,
        COMBAT_PUFF,
        COMBAT_SWEEP
    }

    public static void playPlaceAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.5, 0.5), targetBlock,
                ServerCompatibilityUtil.getStonePlaceSound(), 0.8f, 1.0f, ParticleStyle.BLOCK_PLACE_SMALL, false);
    }

    public static void playMineAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.5, 0.5), targetBlock,
                ServerCompatibilityUtil.getStoneBreakSound(), 1.0f, 1.0f, ParticleStyle.BLOCK_BREAK_LARGE, false);
    }

    public static void playForagingPlantAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.5, 0.5), targetBlock,
                ServerCompatibilityUtil.getGrassPlaceSound(), 0.8f, 1.1f, ParticleStyle.BLOCK_PLACE_SMALL, false);
    }

    public static void playForagingGrowAnimation(Minion minion, Block baseBlock) {
        if (minion == null || baseBlock == null) return;
        playAction(minion, baseBlock.getLocation().add(0.5, 1.5, 0.5), baseBlock,
                ServerCompatibilityUtil.getGrassPlaceSound(), 1.0f, 1.2f, ParticleStyle.HAPPY_BURST, false);
    }

    public static void playForagingChopAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.5, 0.5), targetBlock,
                ServerCompatibilityUtil.getWoodBreakSound(), 1.0f, 1.0f, ParticleStyle.BLOCK_BREAK_LARGE, false);
    }

    public static void playFarmingTillAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.3, 0.5), targetBlock,
                ServerCompatibilityUtil.getHoeTillSound(), 1.0f, 1.0f, ParticleStyle.BLOCK_PLACE_SMALL, false);
    }

    public static void playFarmingPlantAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.3, 0.5), targetBlock,
                ServerCompatibilityUtil.getGrassPlaceSound(), 0.7f, 1.15f, ParticleStyle.BLOCK_PLACE_SMALL, false);
    }

    public static void playFarmingSprinkleAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.3, 0.5), targetBlock,
                null, 0.0f, 1.0f, ParticleStyle.HAPPY_SPRINKLE, true);
    }

    public static void playFarmingHarvestAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.4, 0.5), targetBlock,
                ServerCompatibilityUtil.getCropBreakSound(), 0.9f, 1.05f, ParticleStyle.BLOCK_BREAK_LARGE, false);
    }

    public static void playCombatSpawnAnimation(Minion minion, Block spawnBlock) {
        if (minion == null || spawnBlock == null) return;
        playAction(minion, spawnBlock.getLocation().add(0.5, 0.8, 0.5), spawnBlock,
                null, 0.0f, 1.0f, ParticleStyle.COMBAT_PUFF, false);
    }

    public static void playCombatAttackAnimation(Minion minion, Block targetBlock) {
        if (minion == null || targetBlock == null) return;
        playAction(minion, targetBlock.getLocation().add(0.5, 0.9, 0.5), targetBlock,
                ServerCompatibilityUtil.getAttackSweepSound(), 0.85f, 1.05f, ParticleStyle.COMBAT_SWEEP, true);
    }

    /**
     * Synchronizes a minion armor stand's drooping head pose strictly on transitions into or out of
     * FULL, NO_SPACE, or global QUARANTINED states so sleeping minions emit zero per-tick packets.
     */
    public static void syncStatusPose(Minion minion) {
        if (minion == null) return;

        boolean animationsEnabled = FeatureToggle.isAnimationsEnabled();
        if (!animationsEnabled) {
            if (Boolean.TRUE.equals(minion.getLastVisualSleepingPose())) {
                ArmorStand stand = getStand(minion);
                if (stand != null) {
                    stand.setHeadPose(RESTING_HEAD_POSE);
                    minion.setLastVisualSleepingPose(false);
                }
            }
            return;
        }

        boolean shouldDroop = isSleepingStatus(minion.getState(), QuarantineManager.isQuarantined());
        if (Boolean.valueOf(shouldDroop).equals(minion.getLastVisualSleepingPose())) {
            return;
        }

        ArmorStand stand = getStand(minion);
        if (stand == null) return;

        stand.setHeadPose(shouldDroop ? SLEEPING_HEAD_POSE : RESTING_HEAD_POSE);
        minion.setLastVisualSleepingPose(shouldDroop);
    }

    public static boolean isSleepingStatus(MinionState state, boolean globalQuarantined) {
        return globalQuarantined || state == MinionState.FULL || state == MinionState.NO_SPACE;
    }

    private static void playAction(
            Minion minion,
            Location effectLoc,
            Block targetBlock,
            Sound sound,
            float volume,
            float pitch,
            ParticleStyle particleStyle,
            boolean rateLimitedEffect) {
        if (minion == null || effectLoc == null || effectLoc.getWorld() == null) {
            return;
        }
        // Upfront distance culling: skip rotation math, pose updates, scheduler tasks, and effects when unobserved
        if (!isAnyPlayerWithinRange(effectLoc, CULLING_RADIUS_SQUARED)) {
            return;
        }

        ArmorStand stand = getStand(minion);
        if (stand != null && FeatureToggle.isAnimationsEnabled()) {
            minion.setLastVisualSleepingPose(false);
            rotateTowards(minion, stand, effectLoc);
            EulerAngle workHeadPose = resolveWorkHeadPose(stand.getLocation().getY(), effectLoc.getY());
            animateSwing(minion, stand, workHeadPose);
        }

        boolean allowEffect = true;
        if (rateLimitedEffect) {
            long nowTick = resolveCurrentTick();
            if (particleStyle == ParticleStyle.COMBAT_SWEEP) {
                allowEffect = canPlayRateLimitedEffect(nowTick, minion.getLastCombatEffectTick(), EFFECT_COOLDOWN_TICKS);
                if (allowEffect) {
                    minion.setLastCombatEffectTick(nowTick);
                }
            } else if (particleStyle == ParticleStyle.HAPPY_SPRINKLE) {
                allowEffect = canPlayRateLimitedEffect(nowTick, minion.getLastSprinkleEffectTick(), EFFECT_COOLDOWN_TICKS);
                if (allowEffect) {
                    minion.setLastSprinkleEffectTick(nowTick);
                }
            }
        }

        if (!allowEffect) {
            return;
        }

        if (sound != null && FeatureToggle.isSoundsEnabled()) {
            ServerCompatibilityUtil.playCachedSound(effectLoc, sound, volume, pitch);
        }
        if (FeatureToggle.isParticlesEnabled()) {
            dispatchParticles(effectLoc, targetBlock, particleStyle);
        }
    }

    private static void dispatchParticles(Location effectLoc, Block targetBlock, ParticleStyle style) {
        switch (style) {
            case BLOCK_PLACE_SMALL -> {
                if (targetBlock != null) {
                    ServerCompatibilityUtil.spawnBlockBreakParticles(effectLoc, targetBlock.getBlockData(), 8, 0.2, 0.2, 0.2);
                }
            }
            case BLOCK_BREAK_LARGE -> {
                if (targetBlock != null) {
                    ServerCompatibilityUtil.spawnBlockBreakParticles(effectLoc, targetBlock.getBlockData(), 15, 0.3, 0.3, 0.3);
                }
            }
            case HAPPY_BURST -> ServerCompatibilityUtil.spawnHappyParticles(effectLoc, 10, 0.4, 0.6, 0.4, 0.1);
            case HAPPY_SPRINKLE -> ServerCompatibilityUtil.spawnHappyParticles(effectLoc, 5, 0.2, 0.2, 0.2, 0.05);
            case COMBAT_PUFF -> ServerCompatibilityUtil.spawnPuffParticles(effectLoc, 6, 0.2, 0.25, 0.2, 0.02);
            case COMBAT_SWEEP -> ServerCompatibilityUtil.spawnCombatAttackParticles(effectLoc);
            case NONE -> {}
        }
    }

    private static void animateSwing(Minion minion, ArmorStand stand, EulerAngle workHeadPose) {
        stand.setRightArmPose(SWING_ARM_POSE);
        stand.setHeadPose(workHeadPose);

        final long seq = minion.nextAnimationSequence();
        MinionX plugin = MinionX.getInstance();
        if (Bukkit.getServer() == null || plugin == null || !plugin.isEnabled()) {
            return;
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            boolean sleeping = Boolean.TRUE.equals(minion.getLastVisualSleepingPose());
            if (shouldApplyReset(seq, minion.getAnimationSequence(), stand.isValid(), sleeping)) {
                stand.setRightArmPose(RESTING_ARM_POSE);
                stand.setHeadPose(RESTING_HEAD_POSE);
            }
        }, 7L);
    }

    private static void rotateTowards(Minion minion, ArmorStand stand, Location target) {
        Location standLoc = stand.getLocation();
        float yaw = computeTargetYawOrNaN(target.getX() - standLoc.getX(), target.getZ() - standLoc.getZ());
        if (shouldSkipRotation(minion.getLastRenderedYaw(), yaw)) {
            return;
        }
        minion.setLastRenderedYaw(yaw);
        ServerCompatibilityUtil.setEntityRotation(stand, yaw, 0f, standLoc);
    }

    public static float computeTargetYawOrNaN(double dx, double dz) {
        if ((dx * dx + dz * dz) < 1.0e-6) {
            return Float.NaN;
        }
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static float computeWrappedYawDelta(float lastYaw, float newYaw) {
        if (Float.isNaN(lastYaw)) {
            return 180.0f;
        }
        float diff = ((newYaw - lastYaw) % 360.0f + 540.0f) % 360.0f - 180.0f;
        return Math.abs(diff);
    }

    public static boolean shouldSkipRotation(float lastYaw, float newYaw) {
        return Float.isNaN(newYaw) || computeWrappedYawDelta(lastYaw, newYaw) < 0.5f;
    }

    public static EulerAngle resolveWorkHeadPose(double standY, double targetY) {
        return targetY <= standY ? WORK_DOWN_HEAD_POSE : RESTING_HEAD_POSE;
    }

    public static boolean shouldApplyReset(long expectedSeq, long currentSeq, boolean standValid, boolean sleeping) {
        return standValid && !sleeping && expectedSeq == currentSeq;
    }

    public static boolean canPlayRateLimitedEffect(long currentTick, long lastTick, long cooldownTicks) {
        return lastTick == Long.MIN_VALUE || currentTick < lastTick || (currentTick - lastTick) >= cooldownTicks;
    }

    private static long resolveCurrentTick() {
        MinionX plugin = MinionX.getInstance();
        if (plugin != null && plugin.getMinionTickTask() != null) {
            return plugin.getMinionTickTask().getTickCounter();
        }
        return System.currentTimeMillis() / 50L;
    }

    /**
     * Isolated world-player proximity check (single swap point for future multi-threaded region schedulers).
     */
    public static boolean isAnyPlayerWithinRange(Location loc, double radiusSquared) {
        if (loc == null || loc.getWorld() == null) return false;
        for (Player p : loc.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(loc) <= radiusSquared) {
                return true;
            }
        }
        return false;
    }

    private static ArmorStand getStand(Minion minion) {
        if (minion == null) return null;
        Entity cached = minion.getCachedArmorStand();
        if (cached instanceof ArmorStand as && as.isValid()) {
            return as;
        }
        if (minion.getArmorStandId() == null) {
            minion.setCachedArmorStand(null);
            return null;
        }
        Entity entity = Bukkit.getEntity(minion.getArmorStandId());
        if (entity instanceof ArmorStand as && as.isValid()) {
            minion.setCachedArmorStand(as);
            return as;
        }
        minion.setCachedArmorStand(null);
        return null;
    }
}
