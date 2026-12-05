package com.frostglow.command;

import com.frostglow.compat.IrisCompat;
import com.frostglow.compat.WinterheartBridge;
import com.frostglow.config.FrostglowConfig;
import com.frostglow.config.QualityPreset;
import com.frostglow.shader.FrostglowPipeline;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

public final class FrostglowCommands {
    private static final List<String> PRESET_NAMES = List.of("off", "low", "medium", "high");
    private static final List<String> OPTION_NAMES = List.of(
            "aurora", "bloom", "mist", "lights", "grading", "frost", "sparkle", "iris_yield", "winterheart_sync"
    );
    private static final List<String> TOGGLE_VALUES = List.of("on", "off");

    private static final SuggestionProvider<FabricClientCommandSource> PRESET_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(PRESET_NAMES, builder);
    private static final SuggestionProvider<FabricClientCommandSource> OPTION_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(OPTION_NAMES, builder);
    private static final SuggestionProvider<FabricClientCommandSource> TOGGLE_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(TOGGLE_VALUES, builder);

    private FrostglowCommands() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("frostglow")
                .then(ClientCommandManager.literal("status")
                        .executes(ctx -> sendStatus(ctx.getSource())))
                .then(ClientCommandManager.literal("toggle")
                        .executes(ctx -> toggleEnabled(ctx.getSource())))
                .then(ClientCommandManager.literal("preset")
                        .then(ClientCommandManager.argument("preset", StringArgumentType.word())
                                .suggests(PRESET_SUGGESTIONS)
                                .executes(ctx -> setPreset(ctx.getSource(), StringArgumentType.getString(ctx, "preset")))))
                .then(ClientCommandManager.literal("scale")
                        .then(ClientCommandManager.argument("value", FloatArgumentType.floatArg(0.5f, 1.0f))
                                .executes(ctx -> setScale(ctx.getSource(), FloatArgumentType.getFloat(ctx, "value")))))
                .then(ClientCommandManager.literal("set")
                        .then(ClientCommandManager.argument("option", StringArgumentType.word())
                                .suggests(OPTION_SUGGESTIONS)
                                .then(ClientCommandManager.argument("value", StringArgumentType.word())
                                        .suggests(TOGGLE_SUGGESTIONS)
                                        .executes(ctx -> setOption(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "option"),
                                                StringArgumentType.getString(ctx, "value"))))))
                .then(ClientCommandManager.literal("reload")
                        .executes(ctx -> reloadAll(ctx.getSource())))
        );
    }

    private static int sendStatus(FabricClientCommandSource source) {
        FrostglowConfig config = FrostglowConfig.get();
        Component activeState;
        if (!config.isActive()) {
            activeState = Component.translatable("message.frostglow.off");
        } else if (config.yieldToIrisShaders && IrisCompat.isExternalShaderPackActive()) {
            activeState = Component.translatable("message.frostglow.iris_active");
        } else {
            activeState = Component.translatable("message.frostglow.on");
        }
        String winterheartState = (config.winterheartIntegration && WinterheartBridge.isAvailable()) ? "ON" : "OFF";
        String irisYieldState = config.yieldToIrisShaders ? "ON" : "OFF";
        source.sendFeedback(Component.translatable(
                "message.frostglow.status",
                activeState,
                config.preset.name(),
                String.format(Locale.ROOT, "%.2f", config.effectScale),
                winterheartState,
                irisYieldState
        ));
        return 1;
    }

    private static int toggleEnabled(FabricClientCommandSource source) {
        FrostglowConfig config = FrostglowConfig.get();
        boolean active = config.toggleEnabled();
        FrostglowConfig.saveDefault();
        if (!active) {
            FrostglowPipeline.getInstance().invalidate();
        }
        Component state = Component.translatable(active ? "message.frostglow.on" : "message.frostglow.off");
        source.sendFeedback(Component.translatable("message.frostglow.toggled", state));
        return 1;
    }

    private static int setPreset(FabricClientCommandSource source, String rawPreset) {
        QualityPreset parsed = QualityPreset.fromString(rawPreset);
        if (parsed == null) {
            source.sendError(Component.translatable("message.frostglow.invalid_preset", rawPreset));
            return 0;
        }
        FrostglowConfig config = FrostglowConfig.get();
        config.setPreset(parsed);
        FrostglowConfig.saveDefault();
        if (!config.isActive()) {
            FrostglowPipeline.getInstance().invalidate();
        }
        source.sendFeedback(Component.translatable("message.frostglow.preset_cycled", parsed.name()));
        return 1;
    }

    private static int setScale(FabricClientCommandSource source, float value) {
        FrostglowConfig config = FrostglowConfig.get();
        config.effectScale = value;
        config.sanitize();
        FrostglowConfig.saveDefault();
        FrostglowPipeline.getInstance().invalidate();
        source.sendFeedback(Component.translatable(
                "message.frostglow.scale_updated",
                String.format(Locale.ROOT, "%.2f", config.effectScale)
        ));
        return 1;
    }

    private static int setOption(FabricClientCommandSource source, String optionRaw, String valueRaw) {
        Boolean parsedBool = parseToggle(valueRaw);
        if (parsedBool == null) {
            source.sendError(Component.translatable("message.frostglow.invalid_option", valueRaw));
            return 0;
        }
        boolean enable = parsedBool;
        String option = optionRaw.toLowerCase(Locale.ROOT);
        FrostglowConfig config = FrostglowConfig.get();

        switch (option) {
            case "aurora" -> config.auroraEnabled = enable;
            case "bloom" -> config.bloomEnabled = enable;
            case "mist" -> config.volumetricMistEnabled = enable;
            case "lights" -> config.dynamicWarmLightsEnabled = enable;
            case "grading" -> config.colorGradingEnabled = enable;
            case "frost" -> config.frostVignetteEnabled = enable;
            case "sparkle" -> config.snowSparkleEnabled = enable;
            case "iris_yield" -> config.yieldToIrisShaders = enable;
            case "winterheart_sync" -> config.winterheartIntegration = enable;
            default -> {
                source.sendError(Component.translatable("message.frostglow.invalid_option", optionRaw));
                return 0;
            }
        }

        FrostglowConfig.saveDefault();
        source.sendFeedback(Component.translatable(
                "message.frostglow.option_updated",
                option,
                Component.translatable(enable ? "message.frostglow.on" : "message.frostglow.off")
        ));
        return 1;
    }

    private static int reloadAll(FabricClientCommandSource source) {
        FrostglowConfig.loadDefault();
        boolean ok = FrostglowPipeline.getInstance().reloadShaders();
        if (ok) {
            source.sendFeedback(Component.translatable("message.frostglow.reloaded"));
            return 1;
        }
        String err = FrostglowPipeline.getInstance().getLastErrorMessage();
        source.sendError(Component.translatable("message.frostglow.reload_failed", err != null ? err : "unknown"));
        return 0;
    }

    private static Boolean parseToggle(String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "on", "true", "1" -> Boolean.TRUE;
            case "off", "false", "0" -> Boolean.FALSE;
            default -> null;
        };
    }
}
