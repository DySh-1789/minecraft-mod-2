package com.winterheart.world;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chunk-bucketed spatial registry of lit Winter Hearths, Frost Chimes, and Warm Lanterns per dimension.
 * Prevents O(N) global scans and cleans up cleanly on chunk/world unload to avoid memory leaks.
 */
public final class HearthTracker {
    public static final int HEARTH_WARMTH_RADIUS = 12;
    public static final int HEARTH_MELT_RADIUS = 6;
    public static final int CHIME_WARD_RADIUS = 10;
    public static final int LANTERN_MELT_RADIUS = 3;

    private static final Map<ResourceKey<Level>, ConcurrentHashMap<Long, Set<BlockPos>>> LIT_HEARTHS = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, ConcurrentHashMap<Long, Set<BlockPos>>> FROST_CHIMES = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, ConcurrentHashMap<Long, Set<BlockPos>>> WARM_LANTERNS = new ConcurrentHashMap<>();

    private HearthTracker() {
    }

    public static void clearAll() {
        LIT_HEARTHS.clear();
        FROST_CHIMES.clear();
        WARM_LANTERNS.clear();
    }

    public static void clearDimension(ResourceKey<Level> dimension) {
        if (dimension == null) return;
        LIT_HEARTHS.remove(dimension);
        FROST_CHIMES.remove(dimension);
        WARM_LANTERNS.remove(dimension);
    }

    public static void onChunkUnload(Level level, ChunkPos chunkPos) {
        if (level == null || level.isClientSide() || chunkPos == null) return;
        onChunkUnload(level.dimension(), chunkPos.toLong());
    }

    public static void onChunkUnload(ResourceKey<Level> dimension, long chunkKey) {
        if (dimension == null) return;
        removeChunkFromMap(LIT_HEARTHS.get(dimension), chunkKey);
        removeChunkFromMap(FROST_CHIMES.get(dimension), chunkKey);
        removeChunkFromMap(WARM_LANTERNS.get(dimension), chunkKey);
    }

    private static void removeChunkFromMap(ConcurrentHashMap<Long, Set<BlockPos>> map, long chunkKey) {
        if (map != null) {
            map.remove(chunkKey);
        }
    }

    public static void setLitHearth(Level level, BlockPos pos, boolean lit) {
        if (level == null || level.isClientSide()) return;
        updateBucket(LIT_HEARTHS, level.dimension(), pos, lit);
    }

    public static void setFrostChime(Level level, BlockPos pos, boolean present) {
        if (level == null || level.isClientSide()) return;
        updateBucket(FROST_CHIMES, level.dimension(), pos, present);
    }

    public static void setWarmLantern(Level level, BlockPos pos, boolean present) {
        if (level == null || level.isClientSide()) return;
        updateBucket(WARM_LANTERNS, level.dimension(), pos, present);
    }

    // Package-accessible overload for pure unit testing without Level construction
    public static void setLitHearth(ResourceKey<Level> dimension, BlockPos pos, boolean lit) {
        updateBucket(LIT_HEARTHS, dimension, pos, lit);
    }

    public static void setFrostChime(ResourceKey<Level> dimension, BlockPos pos, boolean present) {
        updateBucket(FROST_CHIMES, dimension, pos, present);
    }

    public static void setWarmLantern(ResourceKey<Level> dimension, BlockPos pos, boolean present) {
        updateBucket(WARM_LANTERNS, dimension, pos, present);
    }

    private static void updateBucket(Map<ResourceKey<Level>, ConcurrentHashMap<Long, Set<BlockPos>>> root,
                                     ResourceKey<Level> dimension, BlockPos pos, boolean add) {
        if (dimension == null || pos == null) return;
        long chunkKey = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        if (add) {
            ConcurrentHashMap<Long, Set<BlockPos>> dimMap = root.computeIfAbsent(dimension, k -> new ConcurrentHashMap<>());
            dimMap.computeIfAbsent(chunkKey, k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
        } else {
            ConcurrentHashMap<Long, Set<BlockPos>> dimMap = root.get(dimension);
            if (dimMap == null) return;
            Set<BlockPos> bucket = dimMap.get(chunkKey);
            if (bucket != null) {
                bucket.remove(pos);
                if (bucket.isEmpty()) {
                    dimMap.remove(chunkKey, bucket);
                }
            }
        }
    }

    public static boolean isNearLitHearth(Level level, BlockPos pos, int radius) {
        return level != null && isNear(LIT_HEARTHS.get(level.dimension()), pos, radius);
    }

    public static boolean isNearLitHearth(LevelReader reader, BlockPos pos, int radius) {
        if (reader instanceof Level level) {
            return isNearLitHearth(level, pos, radius);
        }
        return false;
    }

    public static boolean isNearLitHearth(ResourceKey<Level> dimension, BlockPos pos, int radius) {
        return dimension != null && isNear(LIT_HEARTHS.get(dimension), pos, radius);
    }

    public static boolean isNearFrostChime(Level level, BlockPos pos, int radius) {
        return level != null && isNear(FROST_CHIMES.get(level.dimension()), pos, radius);
    }

    public static boolean isProtectedFromSnowdrift(LevelReader reader, BlockPos pos) {
        if (reader instanceof Level level) {
            return isProtectedFromSnowdrift(level, pos);
        }
        return false;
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

        int minCx = (origin.getX() - radius) >> 4;
        int maxCx = (origin.getX() + radius) >> 4;
        int minCz = (origin.getZ() - radius) >> 4;
        int maxCz = (origin.getZ() + radius) >> 4;

        ConcurrentHashMap<Long, Set<BlockPos>> chimes = FROST_CHIMES.get(dim);
        ConcurrentHashMap<Long, Set<BlockPos>> hearths = LIT_HEARTHS.get(dim);

        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                long key = ChunkPos.asLong(cx, cz);
                if (chimes != null) {
                    Set<BlockPos> set = chimes.get(key);
                    if (set != null) {
                        for (BlockPos candidate : set) {
                            double d = candidate.distSqr(origin);
                            if (d <= bestDistSq) {
                                bestDistSq = d;
                                best = candidate;
                            }
                        }
                    }
                }
                if (hearths != null) {
                    Set<BlockPos> set = hearths.get(key);
                    if (set != null) {
                        for (BlockPos candidate : set) {
                            double d = candidate.distSqr(origin);
                            if (d <= bestDistSq) {
                                bestDistSq = d;
                                best = candidate;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    private static boolean isNear(ConcurrentHashMap<Long, Set<BlockPos>> dimMap, BlockPos pos, int radius) {
        if (dimMap == null || dimMap.isEmpty()) return false;
        double maxDistSq = (double) radius * radius;
        int minCx = (pos.getX() - radius) >> 4;
        int maxCx = (pos.getX() + radius) >> 4;
        int minCz = (pos.getZ() - radius) >> 4;
        int maxCz = (pos.getZ() + radius) >> 4;

        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                Set<BlockPos> bucket = dimMap.get(ChunkPos.asLong(cx, cz));
                if (bucket == null || bucket.isEmpty()) continue;
                for (BlockPos candidate : bucket) {
                    if (candidate.distSqr(pos) <= maxDistSq) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
