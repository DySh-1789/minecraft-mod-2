package com.frostglow;

import com.frostglow.atmosphere.AtmosphereStateCollector;
import com.frostglow.command.FrostglowCommands;
import com.frostglow.compat.IrisCompat;
import com.frostglow.compat.WinterheartBridge;
import com.frostglow.config.FrostglowConfig;
import com.frostglow.config.QualityPreset;
import com.frostglow.shader.FrostglowPipeline;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.InvalidateRenderStateCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FrostglowClient implements ClientModInitializer {
    public static final String MOD_ID = "frostglow";
    public static final Logger LOGGER = LoggerFactory.getLogger("Frostglow");

    private static final AtmosphereStateCollector COLLECTOR = new AtmosphereStateCollector();
    private static KeyMapping cyclePresetKey;
    private static ClientLevel lastClientLevel;

    @Override
    public void onInitializeClient() {
        FrostglowConfig.loadDefault();
        IrisCompat.init();
        WinterheartBridge.init();

        cyclePresetKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.frostglow.cycle_preset",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "key.category.frostglow"
        ));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                FrostglowCommands.register(dispatcher));

        ClientTickEvents.START_CLIENT_TICK.register(FrostglowClient::handleLevelTransition);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleLevelTransition(client);
            if (cyclePresetKey != null) {
                while (cyclePresetKey.consumeClick()) {
                    FrostglowConfig config = FrostglowConfig.get();
                    QualityPreset next = config.preset.next();
                    config.setPreset(next);
                    FrostglowConfig.saveDefault();
                    if (!config.isActive()) {
                        FrostglowPipeline.getInstance().invalidate();
                    }
                    if (client.player != null) {
                        client.player.displayClientMessage(
                                Component.translatable("message.frostglow.preset_cycled", config.preset.name()),
                                true
                        );
                    }
                }
            }
            COLLECTOR.tick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            lastClientLevel = null;
            COLLECTOR.reset();
            FrostglowPipeline.getInstance().invalidate();
        });

        WorldRenderEvents.END.register(ctx -> FrostglowPipeline.getInstance().render(ctx, COLLECTOR));
        InvalidateRenderStateCallback.EVENT.register(() -> FrostglowPipeline.getInstance().invalidate());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> FrostglowPipeline.getInstance().destroy());

        LOGGER.info("Frostglow v1.0.1 initialized (preset={}, winterheartBridge={}).",
                FrostglowConfig.get().preset, WinterheartBridge.isAvailable());
    }

    private static void handleLevelTransition(Minecraft client) {
        if (client != null && client.level != lastClientLevel) {
            lastClientLevel = client.level;
            COLLECTOR.reset();
        }
    }
}
