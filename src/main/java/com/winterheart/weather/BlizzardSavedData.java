package com.winterheart.weather;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class BlizzardSavedData extends SavedData {
    private static final String DATA_NAME = "winterheart_blizzard";
    private final BlizzardStateMachine machine = new BlizzardStateMachine();

    public static final Factory<BlizzardSavedData> FACTORY = new Factory<>(
            BlizzardSavedData::new,
            BlizzardSavedData::load,
            null
    );

    public BlizzardStateMachine getMachine() {
        return machine;
    }

    public static BlizzardSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static BlizzardSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        BlizzardSavedData data = new BlizzardSavedData();
        BlizzardPhase phase = BlizzardPhase.byOrdinal(tag.getInt("Phase"));
        int ticksRemaining = tag.contains("TicksRemaining") ? tag.getInt("TicksRemaining") : 12000;
        float intensity = tag.contains("Intensity") ? tag.getFloat("Intensity") : phase.getTargetIntensity();
        if (!Float.isFinite(intensity)) intensity = phase.getTargetIntensity();
        float windAngle = tag.contains("WindAngle") ? tag.getFloat("WindAngle") : 0.65f;
        if (!Float.isFinite(windAngle)) windAngle = 0.65f;
        int hornCalm = tag.getInt("HornCalmTicks");
        data.machine.loadState(phase, ticksRemaining, intensity, windAngle, hornCalm);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Phase", machine.getPhase().ordinal());
        tag.putInt("TicksRemaining", machine.getTicksRemaining());
        tag.putFloat("Intensity", machine.getIntensity());
        tag.putFloat("WindAngle", machine.getWindAngleRadians());
        tag.putInt("HornCalmTicks", machine.getHornCalmTicks());
        return tag;
    }
}
