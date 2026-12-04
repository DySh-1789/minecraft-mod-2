package com.winterheart.client;

import com.winterheart.client.atmosphere.BlizzardParticleEmitter;
import com.winterheart.client.atmosphere.ClientWinterState;
import com.winterheart.client.atmosphere.ShelterDetector;
import com.winterheart.client.atmosphere.SnowFootprintTracker;
import com.winterheart.client.atmosphere.ThermalHudOverlay;
import com.winterheart.client.atmosphere.WinterSoundController;
import com.winterheart.client.mixin.ItemPropertiesAccessor;
import com.winterheart.client.particle.FootprintParticle;
import com.winterheart.client.particle.FrostWindSnowParticle;
import com.winterheart.client.particle.GeothermalSteamParticle;
import com.winterheart.client.particle.HearthEmberParticle;
import com.winterheart.client.render.entity.BlizzardLanternerModel;
import com.winterheart.client.render.entity.BlizzardLanternerRenderer;
import com.winterheart.client.render.entity.FrostStagModel;
import com.winterheart.client.render.entity.FrostStagRenderer;
import com.winterheart.client.render.entity.GlacierWardenModel;
import com.winterheart.client.render.entity.GlacierWardenRenderer;
import com.winterheart.client.render.entity.RimeShardRenderer;
import com.winterheart.client.render.entity.RimeSpriteModel;
import com.winterheart.client.render.entity.RimeSpriteRenderer;
import com.winterheart.config.WinterheartConfig;
import com.winterheart.network.WinterheartNetworking;
import com.winterheart.registry.WinterheartBlocks;
import com.winterheart.registry.WinterheartEntities;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.LodestoneTracker;

public class WinterheartClient implements ClientModInitializer {
    private static ClientLevel lastClientLevel = null;

    private static void handleLevelTransition(Minecraft client) {
        if (client.level != lastClientLevel) {
            lastClientLevel = client.level;
            ClientWinterState.reset();
            ShelterDetector.reset();
            BlizzardParticleEmitter.reset();
            SnowFootprintTracker.clear();
            WinterSoundController.stopLoops();
        }
    }

    @Override
    public void onInitializeClient() {
        registerBlockRenderLayers();
        registerEntitiesAndModels();
        registerParticles();
        registerNetworking();
        registerCompassProperty();

        ClientTickEvents.START_CLIENT_TICK.register(WinterheartClient::handleLevelTransition);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleLevelTransition(client);
            ShelterDetector.tick(client);
            WinterSoundController.tick(client);
            BlizzardParticleEmitter.tick(client);
            SnowFootprintTracker.tick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            lastClientLevel = null;
            WinterheartConfig.clearServerSync();
            ClientWinterState.reset();
            ShelterDetector.reset();
            BlizzardParticleEmitter.reset();
            SnowFootprintTracker.clear();
            WinterSoundController.stopLoops();
        });

        HudRenderCallback.EVENT.register(ThermalHudOverlay::render);
    }

    private void registerBlockRenderLayers() {
        BlockRenderLayerMap.INSTANCE.putBlock(WinterheartBlocks.FROSTWOOD_LEAVES, RenderType.cutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(),
                WinterheartBlocks.FROSTWOOD_SAPLING,
                WinterheartBlocks.LANTERN_BERRY_BUSH,
                WinterheartBlocks.FROST_CHIME,
                WinterheartBlocks.CARVED_WINTER_LANTERN,
                WinterheartBlocks.HEARTH_LANTERN,
                WinterheartBlocks.HEARTH_KETTLE,
                WinterheartBlocks.WINTER_HEARTH,
                WinterheartBlocks.OFFERING_TABLE
        );
    }

    private void registerEntitiesAndModels() {
        EntityModelLayerRegistry.registerModelLayer(FrostStagModel.LAYER_LOCATION, FrostStagModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(BlizzardLanternerModel.LAYER_LOCATION, BlizzardLanternerModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(RimeSpriteModel.LAYER_LOCATION, RimeSpriteModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(GlacierWardenModel.LAYER_LOCATION, GlacierWardenModel::createBodyLayer);

        EntityRendererRegistry.register(WinterheartEntities.FROST_STAG, FrostStagRenderer::new);
        EntityRendererRegistry.register(WinterheartEntities.BLIZZARD_LANTERNER, BlizzardLanternerRenderer::new);
        EntityRendererRegistry.register(WinterheartEntities.RIME_SPRITE, RimeSpriteRenderer::new);
        EntityRendererRegistry.register(WinterheartEntities.GLACIER_WARDEN, GlacierWardenRenderer::new);
        EntityRendererRegistry.register(WinterheartEntities.RIME_SHARD, RimeShardRenderer::new);
    }

    private void registerParticles() {
        ParticleFactoryRegistry.getInstance().register(
                WinterheartParticles.SNOW_FOOTPRINT, sprites -> new FootprintParticle.Provider(sprites, false));
        ParticleFactoryRegistry.getInstance().register(
                WinterheartParticles.SPIRIT_FOOTPRINT, sprites -> new FootprintParticle.Provider(sprites, true));
        ParticleFactoryRegistry.getInstance().register(
                WinterheartParticles.HEARTH_EMBER, HearthEmberParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(
                WinterheartParticles.FROST_WIND_SNOW, FrostWindSnowParticle.Provider::new);
        ParticleFactoryRegistry.getInstance().register(
                WinterheartParticles.GEOTHERMAL_STEAM, GeothermalSteamParticle.Provider::new);
    }

    private void registerNetworking() {
        ClientPlayNetworking.registerGlobalReceiver(WinterheartNetworking.ConfigSyncPayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> WinterheartConfig.applyServerSync(
                        payload.eternalWinterEnabled(),
                        payload.blizzardsEnabled(),
                        payload.footprintsEnabled(),
                        payload.thermalComfortEnabled())));

        ClientPlayNetworking.registerGlobalReceiver(WinterheartNetworking.BlizzardSyncPayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> {
                    handleLevelTransition(ctx.client());
                    ClientWinterState.updateBlizzard(
                            payload.phaseOrdinal(), payload.intensity(), payload.windX(), payload.windZ());
                }));

        ClientPlayNetworking.registerGlobalReceiver(WinterheartNetworking.ThermalSyncPayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> {
                    handleLevelTransition(ctx.client());
                    ClientWinterState.updateThermal(
                            payload.chill(), payload.cozy(), payload.sheltered(), payload.nearHearth());
                }));

        ClientPlayNetworking.registerGlobalReceiver(WinterheartNetworking.FootprintSpawnPayload.TYPE, (payload, ctx) ->
                ctx.client().execute(() -> {
                    if (WinterheartConfig.areFootprintsActive() && ctx.client().level != null) {
                        ctx.client().level.addParticle(
                                payload.spiritGlow() ? WinterheartParticles.SPIRIT_FOOTPRINT : WinterheartParticles.SNOW_FOOTPRINT,
                                payload.x(), payload.y(), payload.z(), payload.yaw(), 0.0, 0.0);
                    }
                }));
    }

    private void registerCompassProperty() {
        ItemPropertiesAccessor.winterheart$register(
                WinterheartItems.RIME_COMPASS,
                ResourceLocation.withDefaultNamespace("angle"),
                new CompassItemPropertyFunction((level, stack, entity) -> {
                    LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
                    return tracker != null ? tracker.target().orElse(null) : null;
                })
        );
    }
}
