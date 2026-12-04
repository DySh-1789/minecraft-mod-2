package com.winterheart.client.atmosphere;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Spawns slanted wind-driven snow particles outdoors around the player based on blizzard intensity.
 */
public final class BlizzardParticleEmitter {
    private static final BlockPos.MutableBlockPos CHECK_POS = new BlockPos.MutableBlockPos();
    private static int lastBiomeCheckX = Integer.MIN_VALUE;
    private static int lastBiomeCheckY = Integer.MIN_VALUE;
    private static int lastBiomeCheckZ = Integer.MIN_VALUE;
    private static boolean lastInSprings = false;

    private BlizzardParticleEmitter() {
    }

    public static void reset() {
        lastBiomeCheckX = Integer.MIN_VALUE;
        lastBiomeCheckY = Integer.MIN_VALUE;
        lastBiomeCheckZ = Integer.MIN_VALUE;
        lastInSprings = false;
    }

    public static void tick(Minecraft client) {
        Player player = client.player;
        ClientLevel level = client.level;
        if (player == null || level == null || client.isPaused()) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        if (!WinterheartConfig.get().eternalWinterEnabled) return;

        ParticleStatus particleStatus = client.options.particles().get();
        if (particleStatus == ParticleStatus.MINIMAL) return;

        float intensity = ClientWinterState.getBlizzardIntensity();
        if (intensity < 0.25f) return;

        // Avoid spawning blowing blizzard streaks inside sealed buildings
        if (ClientWinterState.getShelterFactor() > 0.78f) return;

        int bx = player.getBlockX();
        int by = player.getBlockY();
        int bz = player.getBlockZ();
        if (bx != lastBiomeCheckX || by != lastBiomeCheckY || bz != lastBiomeCheckZ) {
            CHECK_POS.set(bx, by, bz);
            lastInSprings = WinterheartBiomes.isGeothermalSprings(level.getBiome(CHECK_POS));
            lastBiomeCheckX = bx;
            lastBiomeCheckY = by;
            lastBiomeCheckZ = bz;
        }
        if (lastInSprings) return;

        RandomSource random = level.random;
        int count = Math.round((intensity - 0.15f) * 28.0f);
        if (particleStatus == ParticleStatus.DECREASED) {
            count = Math.max(1, count / 2);
        }
        float wx = ClientWinterState.getWindX();
        float wz = ClientWinterState.getWindZ();

        for (int i = 0; i < count; i++) {
            double px = player.getX() + (random.nextDouble() - 0.5) * 26.0 - wx * 4.0;
            double py = player.getY() + random.nextDouble() * 11.0;
            double pz = player.getZ() + (random.nextDouble() - 0.5) * 26.0 - wz * 4.0;

            CHECK_POS.set(Mth.floor(px), Mth.floor(py), Mth.floor(pz));
            if (!level.canSeeSky(CHECK_POS)) continue;

            double vx = wx * (0.14 + intensity * 0.28) + (random.nextDouble() - 0.5) * 0.04;
            double vy = -0.07 - intensity * 0.08;
            double vz = wz * (0.14 + intensity * 0.28) + (random.nextDouble() - 0.5) * 0.04;

            level.addParticle(WinterheartParticles.FROST_WIND_SNOW, px, py, pz, vx, vy, vz);
        }
    }
}
