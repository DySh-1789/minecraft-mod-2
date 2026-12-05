package com.frostglow.atmosphere;

import com.frostglow.compat.IrisCompat;
import com.frostglow.compat.WinterheartBridge;
import com.frostglow.config.FrostglowConfig;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

public final class AtmosphereStateCollector {
    private static final int SHELTER_SCAN_INTERVAL = 4;
    private static final int[][] SHELTER_OFFSETS = {
            {0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}
    };

    private final WarmLightScanner lightScanner = new WarmLightScanner();
    private final WinterheartBridge.Snapshot winterheartSnapshot = new WinterheartBridge.Snapshot();
    private final BlockPos.MutableBlockPos checkPos = new BlockPos.MutableBlockPos();

    private int tickCounter;
    private long lastNanoTime;
    private float timeSeconds;

    private float sunElevation;
    private float nightFactor;
    private float coldBiomeFactor;
    private float stormIntensity;
    private float windX = 0.72f;
    private float windZ = 0.69f;
    private float shelterFactor;
    private float chillFactor;
    private float cozyFactor;
    private float auroraFactor;
    private float mistBaseY = 66.0f;

    private boolean isOverworld;
    private boolean inFluid;
    private boolean inPowderSnow;
    private boolean suppressedByEffect;
    private boolean usingWinterheart;

    public void reset() {
        lightScanner.clear();
        winterheartSnapshot.reset();
        tickCounter = 0;
        lastNanoTime = 0L;
        sunElevation = 0.0f;
        nightFactor = 0.0f;
        coldBiomeFactor = 0.0f;
        stormIntensity = 0.0f;
        windX = 0.72f;
        windZ = 0.69f;
        shelterFactor = 0.0f;
        chillFactor = 0.0f;
        cozyFactor = 0.0f;
        auroraFactor = 0.0f;
        mistBaseY = 66.0f;
        isOverworld = false;
        inFluid = false;
        inPowderSnow = false;
        suppressedByEffect = false;
        usingWinterheart = false;
    }

    public void tick(Minecraft client) {
        if (client == null || client.level == null || client.player == null) {
            return;
        }
        FrostglowConfig config = FrostglowConfig.get();
        if (!config.isActive() || (config.yieldToIrisShaders && IrisCompat.isExternalShaderPackActive())) {
            if (lightScanner.getLightCount() > 0) {
                lightScanner.clear();
            }
            return;
        }

        ClientLevel level = client.level;
        Entity player = client.player;

        Vec3 camPos = client.gameRenderer.getMainCamera().isInitialized()
                ? client.gameRenderer.getMainCamera().getPosition()
                : player.getEyePosition();

        if (config.dynamicWarmLightsEnabled && config.preset.maxLights() > 0) {
            lightScanner.tick(level, camPos);
        } else if (lightScanner.getLightCount() > 0) {
            lightScanner.clear();
        }

        boolean sampleSlowChecks = (tickCounter++ % SHELTER_SCAN_INTERVAL) == 0;
        BlockPos playerBlock = player.blockPosition();
        boolean snowyBiome = false;
        if (sampleSlowChecks && level.hasChunk(playerBlock.getX() >> 4, playerBlock.getZ() >> 4)) {
            Biome biome = level.getBiome(playerBlock).value();
            snowyBiome = biome.coldEnoughToSnow(playerBlock);
            float coldTarget = snowyBiome ? 1.0f : AtmosphereMath.smoothstep(0.65f, 0.10f, biome.getBaseTemperature());
            coldBiomeFactor = AtmosphereMath.smoothApproach(coldBiomeFactor, coldTarget, 0.20f);
        } else {
            snowyBiome = coldBiomeFactor > 0.65f;
        }

        boolean overworldNow = level.dimension().equals(Level.OVERWORLD);
        float timeOfDay = level.getTimeOfDay(1.0f);
        float nightTarget = overworldNow ? AtmosphereMath.computeNightFactor(timeOfDay) : 0.0f;

        float targetShelter = shelterFactor;
        if (sampleSlowChecks) {
            targetShelter = computeAmortizedShelter(level, playerBlock);
        }

        boolean pulledWinterheart = false;
        if (overworldNow && config.winterheartIntegration && WinterheartBridge.sampleInto(winterheartSnapshot)) {
            pulledWinterheart = true;
            stormIntensity = AtmosphereMath.smoothApproach(stormIntensity, winterheartSnapshot.blizzardIntensity, 0.20f);
            windX = winterheartSnapshot.windX;
            windZ = winterheartSnapshot.windZ;
            shelterFactor = AtmosphereMath.smoothApproach(shelterFactor, winterheartSnapshot.shelterFactor, 0.25f);
            chillFactor = AtmosphereMath.smoothApproach(chillFactor, winterheartSnapshot.chill, 0.20f);
            float hearthCozy = winterheartSnapshot.nearHearth
                    ? Math.max(winterheartSnapshot.cozy, Math.max(0.45f, lightScanner.getNearestWarmthProximity()))
                    : Math.max(winterheartSnapshot.cozy, lightScanner.getNearestWarmthProximity() * 0.6f);
            cozyFactor = AtmosphereMath.smoothApproach(cozyFactor, AtmosphereMath.clamp01(hearthCozy), 0.20f);
        } else {
            float rainStrength = overworldNow ? level.getRainLevel(1.0f) : 0.0f;
            float thunderBonus = (overworldNow && level.isThundering()) ? 0.30f : 0.0f;
            float targetStorm = AtmosphereMath.clamp01(rainStrength * (snowyBiome ? 0.72f : 0.45f) + thunderBonus);
            stormIntensity = AtmosphereMath.smoothApproach(stormIntensity, targetStorm, 0.12f);

            double dayAngle = (level.getGameTime() * 0.0005) % (Math.PI * 2.0);
            windX = (float) Math.cos(dayAngle);
            windZ = (float) Math.sin(dayAngle);
            shelterFactor = AtmosphereMath.smoothApproach(shelterFactor, targetShelter, 0.22f);

            float powder = player.isInPowderSnow ? Math.max(0.40f, player.getPercentFrozen()) : player.getPercentFrozen();
            float warmthProx = lightScanner.getNearestWarmthProximity();
            float targetChill = overworldNow
                    ? AtmosphereMath.computeStandaloneChillTarget(powder, stormIntensity, snowyBiome, shelterFactor, nightTarget, warmthProx)
                    : powder;
            float targetCozy = AtmosphereMath.computeStandaloneCozyTarget(warmthProx, shelterFactor, nightTarget);

            chillFactor = AtmosphereMath.smoothApproach(chillFactor, targetChill, 0.14f);
            cozyFactor = AtmosphereMath.smoothApproach(cozyFactor, targetCozy, 0.18f);
        }
        usingWinterheart = pulledWinterheart;

        float baseYTarget = (float) Math.max(level.getSeaLevel() + 4.0, player.getY() + 6.0);
        mistBaseY = AtmosphereMath.smoothApproach(mistBaseY, baseYTarget, 0.08f);
    }

    private float computeAmortizedShelter(ClientLevel level, BlockPos center) {
        int coveredColumns = 0;
        int sampledColumns = 0;
        int skySum = 0;

        for (int[] off : SHELTER_OFFSETS) {
            int x = center.getX() + off[0];
            int z = center.getZ() + off[1];
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            sampledColumns++;
            int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (surfaceY > center.getY() + 1) {
                coveredColumns++;
            }
            checkPos.set(x, Mth.clamp(center.getY() + 1, level.getMinBuildHeight(), level.getMaxBuildHeight() - 1), z);
            skySum += level.getBrightness(LightLayer.SKY, checkPos);
        }

        if (sampledColumns == 0) {
            return 0.0f;
        }
        float roofRatio = coveredColumns / (float) sampledColumns;
        float avgSky = (skySum / (float) sampledColumns) / 15.0f;
        return AtmosphereMath.clamp01(roofRatio * 0.65f + (1.0f - avgSky) * 0.35f);
    }

    public void updateFrame(WorldRenderContext ctx, FrostglowConfig config) {
        long now = System.nanoTime();
        float frameDt = 0.0f;
        if (lastNanoTime == 0L) {
            lastNanoTime = now;
        } else {
            double dt = (now - lastNanoTime) * 1.0e-9;
            lastNanoTime = now;
            if (dt > 0.0 && dt < 0.25) {
                frameDt = (float) dt;
                timeSeconds = (timeSeconds + frameDt) % 10000.0f;
            }
        }

        ClientLevel level = ctx.world();
        Camera camera = ctx.camera();
        if (level == null || camera == null) {
            return;
        }

        isOverworld = level.dimension().equals(Level.OVERWORLD);
        float partialTick = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        float timeOfDay = level.getTimeOfDay(partialTick);
        sunElevation = AtmosphereMath.computeSunElevation(timeOfDay);
        nightFactor = isOverworld ? AtmosphereMath.computeNightFactor(timeOfDay) : 0.0f;

        FogType fogType = camera.getFluidInCamera();
        inFluid = fogType != FogType.NONE;
        inPowderSnow = fogType == FogType.POWDER_SNOW;

        Entity camEntity = camera.getEntity();
        suppressedByEffect = camEntity instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));

        float auroraTarget = (isOverworld && config.auroraEnabled && !suppressedByEffect)
                ? AtmosphereMath.computeAuroraFactor(nightFactor, stormIntensity, shelterFactor, coldBiomeFactor, config.auroraEverywhere)
                : 0.0f;
        auroraFactor = frameDt > 0.0f
                ? AtmosphereMath.smoothApproachDt(auroraFactor, auroraTarget, 3.2f, frameDt)
                : AtmosphereMath.smoothApproach(auroraFactor, auroraTarget, 0.15f);
    }

    public WarmLightScanner getLightScanner() {
        return lightScanner;
    }

    public float getTimeSeconds() {
        return timeSeconds;
    }

    public float getSunElevation() {
        return sunElevation;
    }

    public float getNightFactor() {
        return nightFactor;
    }

    public float getAuroraFactor() {
        return auroraFactor;
    }

    public float getStormIntensity() {
        return stormIntensity;
    }

    public float getWindX() {
        return windX;
    }

    public float getWindZ() {
        return windZ;
    }

    public float getShelterFactor() {
        return shelterFactor;
    }

    public float getChillFactor() {
        return chillFactor;
    }

    public float getCozyFactor() {
        return cozyFactor;
    }

    public float getMistBaseY() {
        return mistBaseY;
    }

    public boolean isOverworld() {
        return isOverworld;
    }

    public boolean isInFluid() {
        return inFluid;
    }

    public boolean isInPowderSnow() {
        return inPowderSnow;
    }

    public boolean isSuppressedByEffect() {
        return suppressedByEffect;
    }

    public boolean isUsingWinterheart() {
        return usingWinterheart;
    }
}
