package com.frostglow.atmosphere;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.nio.FloatBuffer;

public final class WarmLightScanner {
    public static final int MAX_LIGHTS = 12;
    private static final int SCAN_INTERVAL_TICKS = 4;
    private static final int RADIUS_XZ = 14;
    private static final int RADIUS_Y = 6;

    private final double[] worldX = new double[MAX_LIGHTS];
    private final double[] worldY = new double[MAX_LIGHTS];
    private final double[] worldZ = new double[MAX_LIGHTS];
    private final float[] radius = new float[MAX_LIGHTS];
    private final float[] red = new float[MAX_LIGHTS];
    private final float[] green = new float[MAX_LIGHTS];
    private final float[] blue = new float[MAX_LIGHTS];
    private final float[] intensity = new float[MAX_LIGHTS];
    private final double[] scoreDistSq = new double[MAX_LIGHTS];

    private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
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

        int minY = Math.max(level.getMinBuildHeight(), cy - RADIUS_Y);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, cy + RADIUS_Y);

        for (int bx = cx - RADIUS_XZ; bx <= cx + RADIUS_XZ; bx++) {
            int chunkX = bx >> 4;
            for (int bz = cz - RADIUS_XZ; bz <= cz + RADIUS_XZ; bz++) {
                if (!level.hasChunk(chunkX, bz >> 4)) {
                    continue;
                }
                double dx = (bx + 0.5) - cameraPos.x;
                double dz = (bz + 0.5) - cameraPos.z;
                double horizDistSq = dx * dx + dz * dz;
                if (horizDistSq > (RADIUS_XZ + 1.0) * (RADIUS_XZ + 1.0)) {
                    continue;
                }

                for (int by = minY; by <= maxY; by++) {
                    mutablePos.set(bx, by, bz);
                    BlockState state = level.getBlockState(mutablePos);
                    int emission = state.getLightEmission();
                    if (emission < 7) {
                        continue;
                    }

                    String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                    if (!AtmosphereMath.classifyWarmLight(path, emission, colorScratch)) {
                        continue;
                    }

                    double dy = (by + 0.5) - cameraPos.y;
                    double distSq = horizDistSq + dy * dy;
                    float lightRadius = 6.5f + emission * 0.55f;
                    double weightedKey = distSq / Math.max(0.25, colorScratch[3]);

                    insertLight(
                            bx + 0.5, by + 0.5, bz + 0.5,
                            lightRadius,
                            colorScratch[0], colorScratch[1], colorScratch[2], colorScratch[3],
                            weightedKey
                    );

                    // Only count truly warm (red-dominant) blocks toward cozy proximity
                    if (colorScratch[0] > colorScratch[2] + 0.15f) {
                        float dist = (float) Math.sqrt(distSq);
                        float prox = AtmosphereMath.clamp01(1.0f - dist / (lightRadius * 0.92f)) * colorScratch[3];
                        if (prox > nearestWarmthProximity) {
                            nearestWarmthProximity = prox;
                        }
                    }
                }
            }
        }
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
