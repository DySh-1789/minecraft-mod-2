package com.winterheart.world;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight spatial registry of lit Winter Hearths, Frost Chimes, and Warm Lanterns per dimension.
 * Avoids scanning large bounding boxes on random ticks or precipitation checks.
 */
public final class HearthTracker {
    public static final int HEARTH_WARMTH_RADIUS = 12;
    public static final int HEARTH_MELT_RADIUS = 6;
    public static final int CHIME_WARD_RADIUS = 10;
    public static final int LANTERN_MELT_RADIUS = 3;

    private static final Map<ResourceKey<Level>, Set<BlockPos>> LIT_HEARTHS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Set<BlockPos>> FROST_CHIMES = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Set<BlockPos>> WARM_LANTERNS = new ConcurrentHashMap<>();

    private HearthTracker() {
    }

    public static void clearAll() {
        LIT_HEARTHS.clear();
        FROST_CHIMES.clear();
        WARM_LANTERNS.clear();
    }

    public static void setLitHearth(Level level, BlockPos pos, boolean lit) {
        if (level == null || level.isClientSide()) return;
        Set<BlockPos> set = LIT_HEARTHS.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet());
        if (lit) {
            set.add(pos.immutable());
        } else {
            set.remove(pos);
        }
    }

    public static void setFrostChime(Level level, BlockPos pos, boolean present) {
        if (level == null || level.isClientSide()) return;
        Set<BlockPos> set = FROST_CHIMES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet());
        if (present) {
            set.add(pos.immutable());
        } else {
            set.remove(pos);
        }
    }

    public static void setWarmLantern(Level level, BlockPos pos, boolean present) {
        if (level == null || level.isClientSide()) return;
        Set<BlockPos> set = WARM_LANTERNS.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet());
        if (present) {
            set.add(pos.immutable());
        } else {
            set.remove(pos);
        }
    }

    public static boolean isNearLitHearth(Level level, BlockPos pos, int radius) {
        if (level == null) return false;
        return isNear(LIT_HEARTHS.get(level.dimension()), pos, radius);
    }

    public static boolean isNearLitHearth(LevelReader reader, BlockPos pos, int radius) {
        if (reader instanceof Level level) {
            return isNearLitHearth(level, pos, radius);
        }
        return false;
    }

    public static boolean isNearFrostChime(Level level, BlockPos pos, int radius) {
        if (level == null) return false;
        return isNear(FROST_CHIMES.get(level.dimension()), pos, radius);
    }

    public static boolean isProtectedFromSnowdrift(Level level, BlockPos pos) {
        if (level == null) return false;
        ResourceKey<Level> dim = level.dimension();
        return isNear(LIT_HEARTHS.get(dim), pos, HEARTH_MELT_RADIUS)
                || isNear(FROST_CHIMES.get(dim), pos, CHIME_WARD_RADIUS)
                || isNear(WARM_LANTERNS.get(dim), pos, LANTERN_MELT_RADIUS);
    }

    public static BlockPos findNearestRepellent(Level level, BlockPos origin, int radius) {
        if (level == null) return null;
        ResourceKey<Level> dim = level.dimension();
        BlockPos best = null;
        double bestDistSq = (double) radius * radius;
        for (Set<BlockPos> set : new Set[]{FROST_CHIMES.get(dim), LIT_HEARTHS.get(dim)}) {
            if (set == null) continue;
            for (BlockPos candidate : set) {
                double distSq = candidate.distSqr(origin);
                if (distSq <= bestDistSq) {
                    bestDistSq = distSq;
                    best = candidate;
                }
            }
        }
        return best;
    }

    private static boolean isNear(Set<BlockPos> positions, BlockPos pos, int radius) {
        if (positions == null || positions.isEmpty()) return false;
        double maxDistSq = (double) radius * radius;
        for (BlockPos candidate : positions) {
            if (candidate.distSqr(pos) <= maxDistSq) {
                return true;
            }
        }
        return false;
    }
}
