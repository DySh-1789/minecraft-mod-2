package com.winterheart;

import com.winterheart.command.WinterheartCommands;
import com.winterheart.config.WinterheartConfig;
import com.winterheart.network.WinterheartNetworking;
import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartArmorMaterials;
import com.winterheart.registry.WinterheartBlockEntities;
import com.winterheart.registry.WinterheartBlocks;
import com.winterheart.registry.WinterheartCreativeTab;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartEntities;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.registry.WinterheartParticles;
import com.winterheart.registry.WinterheartSounds;
import com.winterheart.thermal.ThermalPlayerHandler;
import com.winterheart.thermal.WinterPlayerData;
import com.winterheart.village.VillageTemplateInjector;
import com.winterheart.village.WinterheartVillagers;
import com.winterheart.weather.BlizzardManager;
import com.winterheart.world.HearthTracker;
import com.winterheart.world.biome.WinterheartBiomes;
import com.winterheart.world.biome.WinterheartFeatures;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public class WinterheartMod implements ModInitializer {
    public static final String MOD_ID = "winterheart";
    public static final Logger LOGGER = LoggerFactory.getLogger("Winterheart");

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve("winterheart.json");
        WinterheartConfig.setInstance(WinterheartConfig.loadFromPath(configPath));

        WinterheartSounds.init();
        WinterheartParticles.init();
        WinterheartEffects.init();
        WinterheartArmorMaterials.init();
        WinterheartBlocks.init();
        WinterheartFeatures.init();
        WinterheartBlockEntities.init();
        WinterheartEntities.init();
        WinterheartItems.init();
        WinterheartCreativeTab.init();
        WinterheartVillagers.init();
        WinterPlayerData.init();
        WinterheartNetworking.registerPayloads();

        CompostingChanceRegistry.INSTANCE.add(WinterheartBlocks.FROSTWOOD_LEAVES, 0.30F);
        CompostingChanceRegistry.INSTANCE.add(WinterheartBlocks.FROSTWOOD_SAPLING, 0.30F);
        CompostingChanceRegistry.INSTANCE.add(WinterheartItems.LANTERN_BERRIES, 0.30F);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) ->
                WinterheartCommands.register(dispatcher));

        // Rebuild biome exempt flags cleanly on every tag load (both server and client registries safely!)
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) ->
                WinterheartBiomes.rebuildExemptCache(registries.registryOrThrow(Registries.BIOME)));

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            HearthTracker.clearAll();
            BlizzardManager.resetRuntimeState();
            WinterheartBiomes.rebuildExemptCache(server.registryAccess().registryOrThrow(Registries.BIOME));
            VillageTemplateInjector.inject(server);
        });

        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) {
                WinterheartBiomes.rebuildExemptCache(server.registryAccess().registryOrThrow(Registries.BIOME));
                VillageTemplateInjector.inject(server);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            HearthTracker.clearAll();
            BlizzardManager.resetRuntimeState();
        });

        ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) ->
                HearthTracker.onChunkUnload(world, chunk.getPos()));

        ServerWorldEvents.UNLOAD.register((server, world) ->
                HearthTracker.clearDimension(world.dimension()));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            BlizzardManager.syncToPlayer(handler.player);
            WinterheartAdvancements.award(handler.player, "root");
        });

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            if (!destination.dimension().equals(Level.OVERWORLD)) {
                ThermalPlayerHandler.resetThermal(player);
            } else {
                BlizzardManager.syncToPlayer(player);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(ThermalPlayerHandler::tickServer);

        LOGGER.info("Winterheart v1.0.1 initialized.");
    }
}
