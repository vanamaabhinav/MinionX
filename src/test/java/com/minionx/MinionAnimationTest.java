package com.minionx;

import com.minionx.api.MinionState;
import com.minionx.api.MinionType;
import com.minionx.core.Minion;
import com.minionx.util.ServerCompatibilityUtil;
import com.minionx.visual.MinionAnimation;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MinionAnimationTest {

    @Test
    void testZeroDistanceYawReturnsNaNAndSkipsRotation() {
        float yaw = MinionAnimation.computeTargetYawOrNaN(0.0, 0.0);
        assertTrue(Float.isNaN(yaw), "Zero vector should yield NaN yaw");
        assertTrue(MinionAnimation.shouldSkipRotation(0.0f, yaw), "NaN target yaw must be skipped safely");
    }

    @Test
    void testWrappedYawDeltaHandlesCrossBoundary() {
        float deltaSmall = MinionAnimation.computeWrappedYawDelta(-179.9f, 179.9f);
        assertEquals(0.2f, deltaSmall, 0.01f);
        assertTrue(MinionAnimation.shouldSkipRotation(-179.9f, 179.9f), "0.2 deg wraparound delta should skip");

        float deltaLarge = MinionAnimation.computeWrappedYawDelta(-170.0f, 170.0f);
        assertEquals(20.0f, deltaLarge, 0.01f);
        assertFalse(MinionAnimation.shouldSkipRotation(-170.0f, 170.0f), "20 deg delta must rotate");
    }

    @Test
    void testAnimationSequenceAndSleepingGuardOnPoseReset() {
        assertTrue(MinionAnimation.shouldApplyReset(4L, 4L, true, false));
        assertFalse(MinionAnimation.shouldApplyReset(3L, 4L, true, false), "Stale swing sequence must not reset");
        assertFalse(MinionAnimation.shouldApplyReset(4L, 4L, false, false), "Invalid stand must not reset");
        assertFalse(MinionAnimation.shouldApplyReset(4L, 4L, true, true), "Sleeping/droop stand must keep droop pose");
    }

    @Test
    void testStatusPoseTrackingAndResetOnRespawn() {
        Minion minion = new Minion(UUID.randomUUID(), MinionType.COBBLESTONE, 1);
        minion.setLastVisualSleepingPose(true);
        minion.setLastRenderedYaw(45.0f);
        long beforeSeq = minion.getAnimationSequence();

        minion.resetVisualPoseTracking();
        assertNull(minion.getLastVisualSleepingPose());
        assertTrue(Float.isNaN(minion.getLastRenderedYaw()));
        assertTrue(minion.getAnimationSequence() > beforeSeq);

        assertTrue(MinionAnimation.isSleepingStatus(MinionState.FULL, false));
        assertTrue(MinionAnimation.isSleepingStatus(MinionState.NO_SPACE, false));
        assertTrue(MinionAnimation.isSleepingStatus(MinionState.IDLE, true));
        assertFalse(MinionAnimation.isSleepingStatus(MinionState.IDLE, false));
    }

    @Test
    void testEffectCooldownRateLimiting() {
        assertTrue(MinionAnimation.canPlayRateLimitedEffect(100L, Long.MIN_VALUE, MinionAnimation.EFFECT_COOLDOWN_TICKS));
        assertFalse(MinionAnimation.canPlayRateLimitedEffect(105L, 100L, MinionAnimation.EFFECT_COOLDOWN_TICKS));
        assertFalse(MinionAnimation.canPlayRateLimitedEffect(109L, 100L, MinionAnimation.EFFECT_COOLDOWN_TICKS));
        assertTrue(MinionAnimation.canPlayRateLimitedEffect(110L, 100L, MinionAnimation.EFFECT_COOLDOWN_TICKS));
        assertTrue(MinionAnimation.canPlayRateLimitedEffect(5L, 100L, MinionAnimation.EFFECT_COOLDOWN_TICKS));
    }

    @Test
    void testStartupCachedSoundsParticlesAndWorkHeadPitch() {
        ServerCompatibilityUtil.init();

        assertNotNull(ServerCompatibilityUtil.getBlockParticle());
        assertNotNull(ServerCompatibilityUtil.getHappyParticle());
        assertNotNull(ServerCompatibilityUtil.getSweepParticle());
        assertNotNull(ServerCompatibilityUtil.getPuffParticle());

        assertNotNull(ServerCompatibilityUtil.getStonePlaceSound());
        assertNotNull(ServerCompatibilityUtil.getStoneBreakSound());
        assertNotNull(ServerCompatibilityUtil.getWoodBreakSound());
        assertNotNull(ServerCompatibilityUtil.getGrassPlaceSound());
        assertNotNull(ServerCompatibilityUtil.getHoeTillSound());
        assertNotNull(ServerCompatibilityUtil.getCropBreakSound());
        assertNotNull(ServerCompatibilityUtil.getAttackSweepSound());

        assertDoesNotThrow(() -> ServerCompatibilityUtil.spawnCombatAttackParticles(null));
        assertDoesNotThrow(() -> ServerCompatibilityUtil.spawnPuffParticles(null, 6, 0.2, 0.2, 0.2, 0.02));
        assertDoesNotThrow(() -> ServerCompatibilityUtil.playCachedSound(null, ServerCompatibilityUtil.getWoodBreakSound(), 1.0f, 1.0f));

        assertEquals(MinionAnimation.WORK_DOWN_HEAD_POSE, MinionAnimation.resolveWorkHeadPose(65.0, 64.0));
        assertEquals(MinionAnimation.RESTING_HEAD_POSE, MinionAnimation.resolveWorkHeadPose(64.0, 66.0));
        assertFalse(MinionAnimation.isAnyPlayerWithinRange(null, MinionAnimation.CULLING_RADIUS_SQUARED));
        assertDoesNotThrow(() -> MinionAnimation.syncStatusPose(null));
    }
}
