package com.winterheart.client.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.winterheart.client.atmosphere.ClientWinterState;
import com.winterheart.config.WinterheartConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    @Shadow
    private static float fogRed;
    @Shadow
    private static float fogGreen;
    @Shadow
    private static float fogBlue;

    @Inject(method = "setupColor", at = @At("RETURN"))
    private static void winterheart$tintBlizzardFogColor(Camera camera, float partialTick, ClientLevel level,
                                                         int renderDistanceChunks, float bossColorModifier, CallbackInfo ci) {
        if (!WinterheartConfig.get().eternalWinterEnabled || !level.dimension().equals(Level.OVERWORLD)) return;
        if (camera.getFluidInCamera() != FogType.NONE) return;
        if (camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return;
        }

        float intensity = ClientWinterState.getBlizzardIntensity();
        float shelter = ClientWinterState.getShelterFactor();
        float outdoorStorm = Math.max(0.0f, intensity - 0.35f) * (1.0f - shelter * 0.85f);
        if (outdoorStorm <= 0.02f) return;

        float blend = Math.min(0.68f, outdoorStorm * 0.95f);
        float targetR = 0.82f;
        float targetG = 0.89f;
        float targetB = 0.95f;

        fogRed = fogRed + (targetR - fogRed) * blend;
        fogGreen = fogGreen + (targetG - fogGreen) * blend;
        fogBlue = fogBlue + (targetB - fogBlue) * blend;
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0.0f);
    }

    @Inject(method = "setupFog", at = @At("RETURN"))
    private static void winterheart$tightenBlizzardFog(Camera camera, FogRenderer.FogMode fogMode,
                                                       float farPlaneDistance, boolean isFoggy, float partialTick, CallbackInfo ci) {
        if (isFoggy) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(Level.OVERWORLD)) return;
        if (!WinterheartConfig.get().eternalWinterEnabled) return;
        if (camera.getFluidInCamera() != FogType.NONE) return;
        if (camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return;
        }

        float intensity = ClientWinterState.getBlizzardIntensity();
        float shelter = ClientWinterState.getShelterFactor();
        float outdoorStorm = Math.max(0.0f, intensity - 0.35f) * (1.0f - shelter * 0.85f);
        if (outdoorStorm <= 0.05f) return;

        float stormEnd = Math.min(farPlaneDistance, Math.max(16.0f, 95.0f - outdoorStorm * 65.0f));
        float stormStart = Math.max(0.0f, Math.min(stormEnd - 4.0f, 36.0f - outdoorStorm * 30.0f));

        if (fogMode == FogRenderer.FogMode.FOG_TERRAIN) {
            RenderSystem.setShaderFogStart(stormStart);
            RenderSystem.setShaderFogEnd(stormEnd);
        } else if (fogMode == FogRenderer.FogMode.FOG_SKY) {
            RenderSystem.setShaderFogStart(0.0f);
            RenderSystem.setShaderFogEnd(Math.min(farPlaneDistance, stormEnd * 1.1f));
        }
    }
}
