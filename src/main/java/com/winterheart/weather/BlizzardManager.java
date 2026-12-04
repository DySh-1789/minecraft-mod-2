package com.winterheart.weather;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.entity.BlizzardLanternerEntity;
import com.winterheart.network.WinterheartNetworking;
import com.winterheart.registry.WinterheartEntities;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.Random;

public final class BlizzardManager {
    private static final Random RANDOM = new Random();
    private static int syncTicker = 0;
    private static volatile BlizzardPhase cachedOverworldPhase = BlizzardPhase.CALM_SNOW;

    private BlizzardManager() {
    }

    public static void resetRuntimeState() {
        syncTicker = 0;
        cachedOverworldPhase = BlizzardPhase.CALM_SNOW;
    }

    public static BlizzardPhase getCachedOverworldPhase() {
        return cachedOverworldPhase;
    }

    public static BlizzardStateMachine getMachine(ServerLevel level) {
        if (level.getServer() == null) return new BlizzardStateMachine();
        ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) overworld = level;
        return BlizzardSavedData.get(overworld).getMachine();
    }

    public static void tickOverworld(ServerLevel level) {
        if (!level.dimension().equals(Level.OVERWORLD)) return;

        BlizzardSavedData data = BlizzardSavedData.get(level);
        BlizzardStateMachine machine = data.getMachine();
        BlizzardPhase before = machine.getPhase();

        WinterheartConfig cfg = WinterheartConfig.get();
        machine.tick(
                cfg.blizzardsEnabled,
                cfg.minCalmTicks,
                cfg.maxCalmTicks,
                cfg.minBlizzardTicks,
                cfg.maxBlizzardTicks,
                RANDOM
        );

        BlizzardPhase after = machine.getPhase();
        cachedOverworldPhase = after;
        if (cfg.eternalWinterEnabled) {
            if (after != BlizzardPhase.CALM_SNOW && (!level.isRaining() || level.isThundering())) {
                level.setWeatherParameters(0, 6000, true, false);
            } else if (after == BlizzardPhase.CALM_SNOW && (before != BlizzardPhase.CALM_SNOW || level.isRaining() || level.isThundering())) {
                level.setWeatherParameters(Math.max(200, cfg.minCalmTicks), 0, false, false);
            }
        }

        // Persist countdown/intensity/wind cleanly without extra disk I/O until chunk save
        data.setDirty();

        if (before != after || (++syncTicker % 40 == 0)) {
            syncToAll(level, machine);
        }

        // Rare atmospheric Blizzard Lanterner spawn during active blizzards (independent of chunk count)
        if (cfg.blizzardsEnabled && after == BlizzardPhase.BLIZZARD && level.getGameTime() % 200 == 0) {
            trySpawnLanterner(level);
        }
    }

    private static void trySpawnLanterner(ServerLevel level) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;

        int maxLanterners = Math.min(8, Math.max(2, players.size()));
        if (level.getEntities(WinterheartEntities.BLIZZARD_LANTERNER, e -> true).size() >= maxLanterners) {
            return;
        }

        RandomSource random = level.random;
        if (random.nextFloat() > 0.22f) return;

        ServerPlayer target = players.get(random.nextInt(players.size()));
        if (target.isSpectator()) return;
        if (!level.canSeeSky(target.blockPosition().above())) return;
        if (WinterheartBiomes.isExempt(level.getBiome(target.blockPosition()).value())) return;
        if (!level.getEntitiesOfClass(BlizzardLanternerEntity.class, target.getBoundingBox().inflate(52.0)).isEmpty()) return;

        int ox = target.getBlockX() + random.nextInt(25) - 12;
        int oz = target.getBlockZ() + random.nextInt(25) - 12;
        if (Math.abs(ox - target.getBlockX()) <= 6 && Math.abs(oz - target.getBlockZ()) <= 6) return;

        // Guard BEFORE heightmap lookup so edge spawns never trigger synchronous chunk loading
        if (!level.hasChunk(ox >> 4, oz >> 4)) return;

        BlockPos spawnPos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(ox, 0, oz));
        if (!level.isLoaded(spawnPos)) return;
        if (WinterheartBiomes.isExempt(level.getBiome(spawnPos).value())) return;
        if (!level.getFluidState(spawnPos).isEmpty()) return;
        if (!level.getBlockState(spawnPos.below()).isSolid()) return;

        BlizzardLanternerEntity lanterner = WinterheartEntities.BLIZZARD_LANTERNER.create(level);
        if (lanterner != null) {
            lanterner.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(lanterner)) return;
            level.addFreshEntity(lanterner);
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        if (!serverLevel.dimension().equals(Level.OVERWORLD)) return;
        BlizzardStateMachine machine = getMachine(serverLevel);
        cachedOverworldPhase = machine.getPhase();
        WinterheartNetworking.sendBlizzardSync(
                player,
                machine.getPhase().ordinal(),
                machine.getIntensity(),
                machine.getWindX(),
                machine.getWindZ()
        );
    }

    public static void syncToAll(ServerLevel level, BlizzardStateMachine machine) {
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        for (ServerPlayer player : level.players()) {
            WinterheartNetworking.sendBlizzardSync(
                    player,
                    machine.getPhase().ordinal(),
                    machine.getIntensity(),
                    machine.getWindX(),
                    machine.getWindZ()
            );
        }
    }

    public static void calmByHorn(ServerLevel level, int durationTicks) {
        ServerLevel overworld = level.getServer() != null ? level.getServer().getLevel(Level.OVERWORLD) : level;
        if (overworld == null) overworld = level;
        BlizzardSavedData data = BlizzardSavedData.get(overworld);
        data.getMachine().calmByHorn(durationTicks);
        cachedOverworldPhase = data.getMachine().getPhase();
        data.setDirty();
        overworld.setWeatherParameters(durationTicks, 0, false, false);
        syncToAll(overworld, data.getMachine());
    }

    public static void forcePhase(ServerLevel level, BlizzardPhase phase) {
        ServerLevel overworld = level.getServer() != null ? level.getServer().getLevel(Level.OVERWORLD) : level;
        if (overworld == null) overworld = level;
        BlizzardSavedData data = BlizzardSavedData.get(overworld);
        data.getMachine().forcePhase(phase, 6000);
        cachedOverworldPhase = data.getMachine().getPhase();
        data.setDirty();
        if (phase == BlizzardPhase.CALM_SNOW) {
            overworld.setWeatherParameters(6000, 0, false, false);
        } else {
            overworld.setWeatherParameters(0, 6000, true, false);
        }
        syncToAll(overworld, data.getMachine());
    }
}
