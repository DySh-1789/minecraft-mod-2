package com.winterheart.client.atmosphere;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.registry.WinterheartSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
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

        float baseVolume = WinterheartConfig.get().windSoundVolume;
        float intensity = ClientWinterState.getBlizzardIntensity();
        if (baseVolume <= 0.01f || intensity < 0.2f) {
            if (outdoorLoop != null) outdoorLoop.setTargetVolume(0.0f);
            if (indoorLoop != null) indoorLoop.setTargetVolume(0.0f);
            return;
        }

        float shelter = ClientWinterState.getShelterFactor();
        float outdoorVol = baseVolume * Math.max(0.0f, intensity - 0.12f) * (1.0f - shelter * 0.88f);
        float indoorVol = baseVolume * Math.max(0.0f, intensity - 0.25f) * shelter * 0.65f;

        if (outdoorLoop == null || outdoorLoop.isStopped()) {
            outdoorLoop = new WindLoopSound(WinterheartSounds.AMBIENT_BLIZZARD_WIND_OUTDOOR, true);
            client.getSoundManager().play(outdoorLoop);
        }
        if (indoorLoop == null || indoorLoop.isStopped()) {
            indoorLoop = new WindLoopSound(WinterheartSounds.AMBIENT_BLIZZARD_WIND_INDOOR, false);
            client.getSoundManager().play(indoorLoop);
        }

        outdoorLoop.setTargetVolume(outdoorVol);
        indoorLoop.setTargetVolume(indoorVol);
    }

    public static void stopLoops() {
        if (outdoorLoop != null) {
            outdoorLoop.forceStop();
            outdoorLoop = null;
        }
        if (indoorLoop != null) {
            indoorLoop.forceStop();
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
        }

        public void setTargetVolume(float target) {
            this.targetVolume = Math.max(0.001f, Math.min(1.5f, target));
        }

        public void forceStop() {
            this.stop();
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) {
                this.stop();
                return;
            }
            this.x = mc.player.getX();
            this.y = mc.player.getY();
            this.z = mc.player.getZ();
            this.volume += (targetVolume - this.volume) * 0.1f;
            if (outdoor) {
                this.pitch = 0.92f + ClientWinterState.getBlizzardIntensity() * 0.18f;
            }
        }
    }
}
