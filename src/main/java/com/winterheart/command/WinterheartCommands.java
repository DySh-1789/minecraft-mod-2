package com.winterheart.command;

import com.mojang.brigadier.CommandDispatcher;
import com.winterheart.thermal.ThermalPlayerHandler;
import com.winterheart.thermal.WinterPlayerData;
import com.winterheart.weather.BlizzardManager;
import com.winterheart.weather.BlizzardPhase;
import com.winterheart.weather.BlizzardStateMachine;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class WinterheartCommands {
    private WinterheartCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("winterheart")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("blizzard")
                        .then(Commands.literal("calm").executes(ctx -> setPhase(ctx.getSource(), BlizzardPhase.CALM_SNOW)))
                        .then(Commands.literal("snowfall").executes(ctx -> setPhase(ctx.getSource(), BlizzardPhase.SNOWFALL)))
                        .then(Commands.literal("blizzard").executes(ctx -> setPhase(ctx.getSource(), BlizzardPhase.BLIZZARD)))
                        .then(Commands.literal("status").executes(ctx -> showBlizzardStatus(ctx.getSource())))
                )
                .then(Commands.literal("thermal")
                        .then(Commands.literal("status").executes(ctx -> showThermalStatus(ctx.getSource())))
                        .then(Commands.literal("reset").executes(ctx -> resetThermal(ctx.getSource())))
                )
        );
    }

    private static int setPhase(CommandSourceStack src, BlizzardPhase phase) {
        BlizzardManager.forcePhase(src.getLevel(), phase);
        src.sendSuccess(() -> Component.literal("Winterheart weather phase set to: " + phase.name()), true);
        return 1;
    }

    private static int showBlizzardStatus(CommandSourceStack src) {
        BlizzardStateMachine m = BlizzardManager.getMachine(src.getLevel());
        src.sendSuccess(() -> Component.literal(String.format(
                "Blizzard phase=%s intensity=%.2f ticksLeft=%d hornCalm=%d wind=(%.2f, %.2f)",
                m.getPhase().name(), m.getIntensity(), m.getTicksRemaining(),
                m.getHornCalmTicks(), m.getWindX(), m.getWindZ())), false);
        return 1;
    }

    private static int showThermalStatus(CommandSourceStack src) {
        if (!(src.getEntity() instanceof ServerPlayer sp)) {
            src.sendFailure(Component.literal("Must be executed by a player."));
            return 0;
        }
        WinterPlayerData data = sp.getAttachedOrCreate(WinterPlayerData.ATTACHMENT);
        src.sendSuccess(() -> Component.literal(String.format(
                "Thermal comfort -> chill=%.1f/100, cozy=%.1f/100", data.chill(), data.cozy())), false);
        return 1;
    }

    private static int resetThermal(CommandSourceStack src) {
        if (!(src.getEntity() instanceof ServerPlayer sp)) {
            src.sendFailure(Component.literal("Must be executed by a player."));
            return 0;
        }
        ThermalPlayerHandler.resetThermal(sp);
        src.sendSuccess(() -> Component.literal("Reset thermal chill/cozy to 0."), true);
        return 1;
    }
}
