package com.winterheart.weather;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.network.WinterheartNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Random;

public final class BlizzardManager {
    private static final Random RANDOM = new Random();
    private static int syncTicker = 0;

    private BlizzardManager() {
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

        // Keep Overworld vanilla precipitation/snow active when eternal winter is enabled
        if (cfg.eternalWinterEnabled && machine.getPhase() != BlizzardPhase.CALM_SNOW && !level.isRaining()) {
            level.setWeatherParameters(0, 6000, true, false);
        }

        if (before != machine.getPhase() || (++syncTicker % 40 == 0)) {
            data.setDirty();
            syncToAll(level, machine);
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        BlizzardStateMachine machine = getMachine(serverLevel);
        WinterheartNetworking.sendBlizzardSync(
                player,
                machine.getPhase().ordinal(),
                machine.getIntensity(),
                machine.getWindX(),
                machine.getWindZ()
        );
    }

    public static void syncToAll(ServerLevel level, BlizzardStateMachine machine) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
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
        data.setDirty();
        overworld.setWeatherParameters(durationTicks, 0, false, false);
        syncToAll(overworld, data.getMachine());
    }

    public static void forcePhase(ServerLevel level, BlizzardPhase phase) {
        ServerLevel overworld = level.getServer() != null ? level.getServer().getLevel(Level.OVERWORLD) : level;
        if (overworld == null) overworld = level;
        BlizzardSavedData data = BlizzardSavedData.get(overworld);
        data.getMachine().forcePhase(phase, 6000);
        data.setDirty();
        if (phase == BlizzardPhase.CALM_SNOW) {
            overworld.setWeatherParameters(6000, 0, false, false);
        } else {
            overworld.setWeatherParameters(0, 6000, true, false);
        }
        syncToAll(overworld, data.getMachine());
    }
}
