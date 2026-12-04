package com.winterheart.world;

import com.winterheart.item.relic.RimeCompassItem;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bounded regional LRU cache + player search throttle for expensive synchronous worldgen lookups
 * (shrines and geothermal springs), preventing main-thread TPS/watchdog stalls on multiplayer servers.
 */
public final class WinterSearchCache {
    private static final int MAX_ENTRIES = 256;
    private static final long CACHE_TTL_TICKS = 6000L; // 5 minutes

    private record CacheKey(ResourceKey<Level> dimension, String kind, int regionX, int regionZ, int param) {
    }

    private record CacheEntry(@Nullable BlockPos pos, long expiresAtTick) {
    }

    private static final Map<CacheKey, CacheEntry> CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CacheKey, CacheEntry> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    private static final Map<UUID, Long> LAST_ENTITY_SEARCH_TICK = new ConcurrentHashMap<>();

    private WinterSearchCache() {
    }

    public static void clearAll() {
        synchronized (CACHE) {
            CACHE.clear();
        }
        LAST_ENTITY_SEARCH_TICK.clear();
    }

    public static void clearDimension(ResourceKey<Level> dimension) {
        if (dimension == null) return;
        synchronized (CACHE) {
            Iterator<Map.Entry<CacheKey, CacheEntry>> it = CACHE.entrySet().iterator();
            while (it.hasNext()) {
                if (it.next().getKey().dimension().equals(dimension)) {
                    it.remove();
                }
            }
        }
    }

    public static boolean tryConsumePlayerSearchBudget(UUID playerId, long gameTime, long cooldownTicks) {
        if (playerId == null) return true;
        Long prev = LAST_ENTITY_SEARCH_TICK.get(playerId);
        if (prev != null && gameTime - prev < cooldownTicks) {
            return false;
        }
        LAST_ENTITY_SEARCH_TICK.put(playerId, gameTime);
        return true;
    }

    @Nullable
    public static BlockPos findNearestShrine(ServerLevel level, BlockPos origin, int cellRadius) {
        if (level == null || origin == null || !level.dimension().equals(Level.OVERWORLD)) return null;
        long now = level.getGameTime();
        CacheKey key = new CacheKey(level.dimension(), "shrine", origin.getX() >> 8, origin.getZ() >> 8, cellRadius);

        synchronized (CACHE) {
            CacheEntry cached = CACHE.get(key);
            if (cached != null && now < cached.expiresAtTick()) {
                return cached.pos();
            }
        }

        BlockPos found = level.findNearestMapStructure(RimeCompassItem.SHRINE_TAG, origin, cellRadius, false);
        BlockPos immutable = found != null ? found.immutable() : null;
        synchronized (CACHE) {
            CACHE.put(key, new CacheEntry(immutable, now + CACHE_TTL_TICKS));
        }
        return immutable;
    }

    @Nullable
    public static BlockPos findNearestGeothermalSprings(ServerLevel level, BlockPos origin, int blockRadius) {
        if (level == null || origin == null || !level.dimension().equals(Level.OVERWORLD)) return null;
        long now = level.getGameTime();
        CacheKey key = new CacheKey(level.dimension(), "springs", origin.getX() >> 8, origin.getZ() >> 8, blockRadius);

        synchronized (CACHE) {
            CacheEntry cached = CACHE.get(key);
            if (cached != null && now < cached.expiresAtTick()) {
                return cached.pos();
            }
        }

        var found = level.findClosestBiome3d(WinterheartBiomes::isGeothermalSprings, origin, blockRadius, 64, 64);
        BlockPos immutable = found != null ? found.getFirst().immutable() : null;
        synchronized (CACHE) {
            CACHE.put(key, new CacheEntry(immutable, now + CACHE_TTL_TICKS));
        }
        return immutable;
    }
}
