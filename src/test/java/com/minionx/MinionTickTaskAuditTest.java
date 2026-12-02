package com.minionx;

import com.minionx.api.MinionType;
import com.minionx.core.Minion;
import com.minionx.core.MinionTickTask;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MinionTickTaskAuditTest {

    @Test
    public void testB1TickMinionWithNullManagerAndUnloadedChunkDoesNotThrow() {
        MinionTickTask task = new MinionTickTask(null);
        Minion minion = new Minion(UUID.randomUUID(), UUID.randomUUID(), MinionType.COBBLESTONE, 1, null);
        minion.setLastActionTime(0L);

        assertFalse(assertDoesNotThrow(() -> task.tickMinion(minion)),
                "Unloaded/null location with null manager must return false without NPE");
    }
}
