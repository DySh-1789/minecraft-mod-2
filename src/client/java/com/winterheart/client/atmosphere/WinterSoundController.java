package com.winterheart.client.atmosphere;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.registry.WinterheartSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * Manages continuous outdoor wind and muffled indoor wind loops cross-faded by ShelterDetector.
 */
public final class WinterSoundController {
    private static WindLoopSound outdoorLoop;
    private static WindLoopSound indoorLoop;

    private WinterSoundController() {
    }

    public static void tick(Minecraft client) {
        if (client.player == null || client.level == null || !client.level.dimension().equals(Level.OVERWORLD)) {
            stopLoops();
            return;
        }
        if (client.isPaused()) {
            return;
        }

        float cfgVol = WinterheartConfig.get().windSoundVolume;
        float baseVolume = Float.isFinite(cfgVol) ? Math.max(0.0f, Math.min(2.0f, cfgVol)) : 0.0f;
        float intensity = ClientWinterState.getBlizzardIntensity();
        if (baseVolume <= 0.01f || intensity < 0.2f) {
            if (outdoorLoop != null) outdoorLoop.setTargetVolume(0.0f);
            if (indoorLoop != null) indoorLoop.setTargetVolume(0.0f);
            return;
        }

        float shelter = ClientWinterState.getShelterFactor();
        float outdoorVol = Math.min(1.0f, baseVolume * Math.max(0.0f, intensity - 0.12f) * (1.0f - shelter * 0.88f));
        float indoorVol = Math.min(1.0f, baseVolume * Math.max(0.0f, intensity - 0.25f) * shelter * 0.65f);

        SoundManager soundManager = client.getSoundManager();
        if (outdoorVol > 0.005f) {
            if (outdoorLoop == null || outdoorLoop.isStopped() || !soundManager.isActive(outdoorLoop)) {
                outdoorLoop = new WindLoopSound(WinterheartSounds.AMBIENT_BLIZZARD_WIND_OUTDOOR, true);
                soundManager.play(outdoorLoop);
            }
            outdoorLoop.setTargetVolume(outdoorVol);
        } else if (outdoorLoop != null) {
            outdoorLoop.setTargetVolume(0.0f);
        }

        if (indoorVol > 0.005f) {
            if (indoorLoop == null || indoorLoop.isStopped() || !soundManager.isActive(indoorLoop)) {
                indoorLoop = new WindLoopSound(WinterheartSounds.AMBIENT_BLIZZARD_WIND_INDOOR, false);
                soundManager.play(indoorLoop);
            }
            indoorLoop.setTargetVolume(indoorVol);
        } else if (indoorLoop != null) {
            indoorLoop.setTargetVolume(0.0f);
        }
    }

    public static void stopLoops() {
        Minecraft mc = Minecraft.getInstance();
        SoundManager soundManager = mc != null ? mc.getSoundManager() : null;
        if (outdoorLoop != null) {
            outdoorLoop.forceStop();
            if (soundManager != null) soundManager.stop(outdoorLoop);
            outdoorLoop = null;
        }
        if (indoorLoop != null) {
            indoorLoop.forceStop();
            if (soundManager != null) soundManager.stop(indoorLoop);
            indoorLoop = null;
        }
    }

    private static class WindLoopSound extends AbstractTickableSoundInstance {
        private float targetVolume = 0.0f;
        private final boolean outdoor;

        protected WindLoopSound(SoundEvent sound, boolean outdoor) {
            super(sound, SoundSource.AMBIENT, RandomSource.create());
            this.outdoor = outdoor;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.01f;
            this.pitch = outdoor ? 1.0f : 0.92f;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.x = 0.0;
            this.y = 0.0;
            this.z = 0.0;
        }

        public void setTargetVolume(float target) {
            this.targetVolume = Math.max(0.0f, Math.min(1.0f, target));
        }

        public void forceStop() {
            this.stop();
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || !mc.level.dimension().equals(Level.OVERWORLD)) {
                this.stop();
                return;
            }
            if (mc.isPaused()) {
                return;
            }
            this.volume += (targetVolume - this.volume) * 0.12f;
            if (targetVolume <= 0.001f && this.volume <= 0.004f) {
                this.volume = 0.0f;
                this.stop();
                return;
            }
            if (outdoor) {
                this.pitch = 0.92f + ClientWinterState.getBlizzardIntensity() * 0.18f;
            }
        }
    }
}
