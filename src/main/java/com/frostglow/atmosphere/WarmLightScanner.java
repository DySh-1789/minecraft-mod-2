package com.frostglow.atmosphere;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

import java.nio.FloatBuffer;
import java.util.IdentityHashMap;
import java.util.function.Predicate;

public final class WarmLightScanner {
    public static final int MAX_LIGHTS = 12;
    private static final int SCAN_INTERVAL_TICKS = 4;
    private static final int RADIUS_XZ = 14;
    private static final int RADIUS_Y = 6;
    private static final int MAX_STATE_CACHE_SIZE = 512;
    private static final Predicate<BlockState> LIGHT_EMITTER_PREDICATE = state -> state.getLightEmission() >= 7;

    private record CachedLight(boolean active, float r, float g, float b, float intensity, float radius, boolean isWarm) {
        static final CachedLight NONE = new CachedLight(false, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, false);
    }

    private final double[] worldX = new double[MAX_LIGHTS];
    private final double[] worldY = new double[MAX_LIGHTS];
    private final double[] worldZ = new double[MAX_LIGHTS];
    private final float[] radius = new float[MAX_LIGHTS];
    private final float[] red = new float[MAX_LIGHTS];
    private final float[] green = new float[MAX_LIGHTS];
    private final float[] blue = new float[MAX_LIGHTS];
    private final float[] intensity = new float[MAX_LIGHTS];
    private final double[] scoreDistSq = new double[MAX_LIGHTS];

    private final IdentityHashMap<BlockState, CachedLight> stateCache = new IdentityHashMap<>();
    private final float[] colorScratch = new float[4];

    private int lightCount;
    private int tickCounter;
    private float nearestWarmthProximity;

    public void tick(ClientLevel level, Vec3 cameraPos) {
        if (level == null || cameraPos == null) {
            clear();
            return;
        }
        if ((tickCounter++ % SCAN_INTERVAL_TICKS) != 0) {
            return;
        }

        lightCount = 0;
        nearestWarmthProximity = 0.0f;

        int cx = Mth.floor(cameraPos.x);
        int cy = Mth.floor(cameraPos.y);
        int cz = Mth.floor(cameraPos.z);

        int minX = cx - RADIUS_XZ;
        int maxX = cx + RADIUS_XZ;
        int minZ = cz - RADIUS_XZ;
        int maxZ = cz + RADIUS_XZ;
        int minY = Math.max(level.getMinBuildHeight(), cy - RADIUS_Y);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, cy + RADIUS_Y);
        if (minY > maxY) {
            return;
        }

        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;
        int minSec = level.getSectionIndex(minY);
        int maxSec = level.getSectionIndex(maxY);
        double maxHorizDistSq = (RADIUS_XZ + 1.0) * (RADIUS_XZ + 1.0);

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            int chunkMinX = chunkX << 4;
            int startX = Math.max(minX, chunkMinX);
            int endX = Math.min(maxX, chunkMinX + 15);

            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                int chunkMinZ = chunkZ << 4;
                int startZ = Math.max(minZ, chunkMinZ);
                int endZ = Math.min(maxZ, chunkMinZ + 15);

                for (int secIdx = minSec; secIdx <= maxSec; secIdx++) {
                    if (secIdx < 0 || secIdx >= sections.length) {
                        continue;
                    }
                    LevelChunkSection section = sections[secIdx];
                    if (section == null || section.hasOnlyAir() || !section.maybeHas(LIGHT_EMITTER_PREDICATE)) {
                        continue;
                    }

                    int secBaseY = level.getSectionYFromSectionIndex(secIdx) << 4;
                    int startY = Math.max(minY, secBaseY);
                    int endY = Math.min(maxY, secBaseY + 15);

                    for (int bx = startX; bx <= endX; bx++) {
                        int lx = bx & 15;
                        double dx = (bx + 0.5) - cameraPos.x;
                        double dxSq = dx * dx;

                        for (int bz = startZ; bz <= endZ; bz++) {
                            double dz = (bz + 0.5) - cameraPos.z;
                            double horizDistSq = dxSq + dz * dz;
                            if (horizDistSq > maxHorizDistSq) {
                                continue;
                            }
                            int lz = bz & 15;

                            for (int by = startY; by <= endY; by++) {
                                BlockState state = section.getBlockState(lx, by & 15, lz);
                                CachedLight cached = resolveCachedLight(state);
                                if (!cached.active()) {
                                    continue;
                                }

                                double dy = (by + 0.5) - cameraPos.y;
                                double distSq = horizDistSq + dy * dy;
                                double weightedKey = distSq / Math.max(0.25, cached.intensity());

                                insertLight(
                                        bx + 0.5, by + 0.5, bz + 0.5,
                                        cached.radius(),
                                        cached.r(), cached.g(), cached.b(), cached.intensity(),
                                        weightedKey
                                );

                                if (cached.isWarm()) {
                                    float dist = (float) Math.sqrt(distSq);
                                    float prox = AtmosphereMath.clamp01(1.0f - dist / (cached.radius() * 0.92f)) * cached.intensity();
                                    if (prox > nearestWarmthProximity) {
                                        nearestWarmthProximity = prox;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private CachedLight resolveCachedLight(BlockState state) {
        CachedLight cached = stateCache.get(state);
        if (cached != null) {
            return cached;
        }
        int emission = state.getLightEmission();
        CachedLight resolved = CachedLight.NONE;
        if (emission >= 7) {
            String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            if (AtmosphereMath.classifyWarmLight(path, emission, colorScratch)) {
                float lightRadius = 6.5f + emission * 0.55f;
                boolean warm = colorScratch[0] > colorScratch[2] + 0.15f;
                resolved = new CachedLight(
                        true,
                        colorScratch[0], colorScratch[1], colorScratch[2], colorScratch[3],
                        lightRadius, warm
                );
            }
        }
        if (stateCache.size() >= MAX_STATE_CACHE_SIZE) {
            stateCache.clear();
        }
        stateCache.put(state, resolved);
        return resolved;
    }

    private void insertLight(
            double x, double y, double z,
            float rad,
            float r, float g, float b, float inten,
            double key
    ) {
        int insertAt = lightCount;
        while (insertAt > 0 && scoreDistSq[insertAt - 1] > key) {
            insertAt--;
        }
        if (insertAt >= MAX_LIGHTS) {
            return;
        }
        int limit = Math.min(lightCount, MAX_LIGHTS - 1);
        for (int i = limit; i > insertAt; i--) {
            worldX[i] = worldX[i - 1];
            worldY[i] = worldY[i - 1];
            worldZ[i] = worldZ[i - 1];
            radius[i] = radius[i - 1];
            red[i] = red[i - 1];
            green[i] = green[i - 1];
            blue[i] = blue[i - 1];
            intensity[i] = intensity[i - 1];
            scoreDistSq[i] = scoreDistSq[i - 1];
        }
        worldX[insertAt] = x;
        worldY[insertAt] = y;
        worldZ[insertAt] = z;
        radius[insertAt] = rad;
        red[insertAt] = r;
        green[insertAt] = g;
        blue[insertAt] = b;
        intensity[insertAt] = inten;
        scoreDistSq[insertAt] = key;
        if (lightCount < MAX_LIGHTS) {
            lightCount++;
        }
    }

    public int packCameraRelative(Vec3 camPos, int maxCount, FloatBuffer posRadiusOut, FloatBuffer colorOut) {
        if (camPos == null || posRadiusOut == null || colorOut == null || maxCount <= 0) {
            return 0;
        }
        posRadiusOut.clear();
        colorOut.clear();
        int count = Math.min(lightCount, Math.min(MAX_LIGHTS, maxCount));
        for (int i = 0; i < count; i++) {
            posRadiusOut.put((float) (worldX[i] - camPos.x));
            posRadiusOut.put((float) (worldY[i] - camPos.y));
            posRadiusOut.put((float) (worldZ[i] - camPos.z));
            posRadiusOut.put(radius[i]);

            colorOut.put(red[i]);
            colorOut.put(green[i]);
            colorOut.put(blue[i]);
            colorOut.put(intensity[i]);
        }
        for (int i = count; i < MAX_LIGHTS; i++) {
            posRadiusOut.put(0.0f).put(0.0f).put(0.0f).put(1.0f);
            colorOut.put(0.0f).put(0.0f).put(0.0f).put(0.0f);
        }
        posRadiusOut.flip();
        colorOut.flip();
        return count;
    }

    public int getLightCount() {
        return lightCount;
    }

    public float getNearestWarmthProximity() {
        return nearestWarmthProximity;
    }

    public void clear() {
        lightCount = 0;
        tickCounter = 0;
        nearestWarmthProximity = 0.0f;
    }
}
