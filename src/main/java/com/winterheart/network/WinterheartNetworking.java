package com.winterheart.network;

import com.winterheart.WinterheartMod;
import com.winterheart.config.WinterheartConfig;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class WinterheartNetworking {
    private WinterheartNetworking() {
    }

    public record ConfigSyncPayload(boolean eternalWinterEnabled, boolean blizzardsEnabled,
                                    boolean footprintsEnabled, boolean thermalComfortEnabled)
            implements CustomPacketPayload {
        public static final Type<ConfigSyncPayload> TYPE =
                new Type<>(WinterheartMod.id("config_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ConfigSyncPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.BOOL, ConfigSyncPayload::eternalWinterEnabled,
                        ByteBufCodecs.BOOL, ConfigSyncPayload::blizzardsEnabled,
                        ByteBufCodecs.BOOL, ConfigSyncPayload::footprintsEnabled,
                        ByteBufCodecs.BOOL, ConfigSyncPayload::thermalComfortEnabled,
                        ConfigSyncPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BlizzardSyncPayload(int phaseOrdinal, float intensity, float windX, float windZ)
            implements CustomPacketPayload {
        public static final Type<BlizzardSyncPayload> TYPE =
                new Type<>(WinterheartMod.id("blizzard_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BlizzardSyncPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, BlizzardSyncPayload::phaseOrdinal,
                        ByteBufCodecs.FLOAT, BlizzardSyncPayload::intensity,
                        ByteBufCodecs.FLOAT, BlizzardSyncPayload::windX,
                        ByteBufCodecs.FLOAT, BlizzardSyncPayload::windZ,
                        BlizzardSyncPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ThermalSyncPayload(float chill, float cozy, boolean sheltered, boolean nearHearth)
            implements CustomPacketPayload {
        public static final Type<ThermalSyncPayload> TYPE =
                new Type<>(WinterheartMod.id("thermal_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ThermalSyncPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.FLOAT, ThermalSyncPayload::chill,
                        ByteBufCodecs.FLOAT, ThermalSyncPayload::cozy,
                        ByteBufCodecs.BOOL, ThermalSyncPayload::sheltered,
                        ByteBufCodecs.BOOL, ThermalSyncPayload::nearHearth,
                        ThermalSyncPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FootprintSpawnPayload(double x, double y, double z, float yaw, boolean spiritGlow)
            implements CustomPacketPayload {
        public static final Type<FootprintSpawnPayload> TYPE =
                new Type<>(WinterheartMod.id("footprint_spawn"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FootprintSpawnPayload> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.DOUBLE, FootprintSpawnPayload::x,
                        ByteBufCodecs.DOUBLE, FootprintSpawnPayload::y,
                        ByteBufCodecs.DOUBLE, FootprintSpawnPayload::z,
                        ByteBufCodecs.FLOAT, FootprintSpawnPayload::yaw,
                        ByteBufCodecs.BOOL, FootprintSpawnPayload::spiritGlow,
                        FootprintSpawnPayload::new
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.playS2C().register(ConfigSyncPayload.TYPE, ConfigSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(BlizzardSyncPayload.TYPE, BlizzardSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(ThermalSyncPayload.TYPE, ThermalSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(FootprintSpawnPayload.TYPE, FootprintSpawnPayload.STREAM_CODEC);
    }

    public static void sendConfigSync(ServerPlayer player, WinterheartConfig cfg) {
        ServerPlayNetworking.send(player, new ConfigSyncPayload(
                cfg.eternalWinterEnabled,
                cfg.blizzardsEnabled,
                cfg.footprintsEnabled,
                cfg.thermalComfortEnabled
        ));
    }

    public static void sendConfigSyncToAll(MinecraftServer server, WinterheartConfig cfg) {
        ConfigSyncPayload payload = new ConfigSyncPayload(
                cfg.eternalWinterEnabled,
                cfg.blizzardsEnabled,
                cfg.footprintsEnabled,
                cfg.thermalComfortEnabled
        );
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void sendBlizzardSync(ServerPlayer player, int phaseOrdinal, float intensity, float windX, float windZ) {
        ServerPlayNetworking.send(player, new BlizzardSyncPayload(phaseOrdinal, intensity, windX, windZ));
    }

    public static void sendThermalSync(ServerPlayer player, float chill, float cozy, boolean sheltered, boolean nearHearth) {
        ServerPlayNetworking.send(player, new ThermalSyncPayload(chill, cozy, sheltered, nearHearth));
    }

    public static void sendFootprintSpawn(ServerPlayer player, double x, double y, double z, float yaw, boolean spiritGlow) {
        ServerPlayNetworking.send(player, new FootprintSpawnPayload(x, y, z, yaw, spiritGlow));
    }
}
