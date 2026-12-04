package com.winterheart;

import com.winterheart.world.HearthTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HearthTrackerTest {
    @BeforeEach
    void setUp() {
        HearthTracker.clearAll();
    }

    @AfterEach
    void tearDown() {
        HearthTracker.clearAll();
    }

    @Test
    void chunkBucketLookupWorksAcrossChunkBoundaries() {
        BlockPos hearth = new BlockPos(15, 64, 15); // chunk (0, 0)
        HearthTracker.setLitHearth(Level.OVERWORLD, hearth, true);

        // Crosses into chunk (1, 1) within radius 12
        assertTrue(HearthTracker.isNearLitHearth(Level.OVERWORLD, new BlockPos(20, 64, 18), HearthTracker.HEARTH_WARMTH_RADIUS));
        // Just outside radius 12
        assertFalse(HearthTracker.isNearLitHearth(Level.OVERWORLD, new BlockPos(30, 64, 15), HearthTracker.HEARTH_WARMTH_RADIUS));
        // Isolated by dimension
        assertFalse(HearthTracker.isNearLitHearth(Level.NETHER, hearth, HearthTracker.HEARTH_WARMTH_RADIUS));
    }

    @Test
    void chunkUnloadAndDimensionClearRemoveTrackedPositions() {
        BlockPos hearthA = new BlockPos(5, 70, 5);   // chunk (0, 0)
        BlockPos hearthB = new BlockPos(35, 70, 5);  // chunk (2, 0)
        HearthTracker.setLitHearth(Level.OVERWORLD, hearthA, true);
        HearthTracker.setLitHearth(Level.OVERWORLD, hearthB, true);
        HearthTracker.setLitHearth(Level.NETHER, hearthA, true);

        HearthTracker.onChunkUnload(Level.OVERWORLD, ChunkPos.asLong(0, 0));
        assertFalse(HearthTracker.isNearLitHearth(Level.OVERWORLD, hearthA, 4));
        assertTrue(HearthTracker.isNearLitHearth(Level.OVERWORLD, hearthB, 4));
        assertTrue(HearthTracker.isNearLitHearth(Level.NETHER, hearthA, 4));

        HearthTracker.clearDimension(Level.OVERWORLD);
        assertFalse(HearthTracker.isNearLitHearth(Level.OVERWORLD, hearthB, 4));
        assertTrue(HearthTracker.isNearLitHearth(Level.NETHER, hearthA, 4));

        HearthTracker.setLitHearth(Level.NETHER, hearthA, false);
        assertFalse(HearthTracker.isNearLitHearth(Level.NETHER, hearthA, 4));
    }

    @Test
    void warmLanternProtectionAndAtomicCleanupWorkCorrectly() {
        BlockPos lantern = new BlockPos(10, 65, 10);
        HearthTracker.setWarmLantern(Level.OVERWORLD, lantern, true);
        assertTrue(HearthTracker.isProtectedFromSnowdrift(Level.OVERWORLD, new BlockPos(12, 65, 10)));
        assertFalse(HearthTracker.isProtectedFromSnowdrift(Level.OVERWORLD, new BlockPos(20, 65, 10)));

        HearthTracker.onChunkUnload(Level.OVERWORLD, ChunkPos.asLong(0, 0));
        assertFalse(HearthTracker.isProtectedFromSnowdrift(Level.OVERWORLD, lantern));

        HearthTracker.setWarmLantern(Level.OVERWORLD, lantern, true);
        assertTrue(HearthTracker.isProtectedFromSnowdrift(Level.OVERWORLD, lantern));
        HearthTracker.setWarmLantern(Level.OVERWORLD, lantern, false);
        assertFalse(HearthTracker.isProtectedFromSnowdrift(Level.OVERWORLD, lantern));
    }
}
