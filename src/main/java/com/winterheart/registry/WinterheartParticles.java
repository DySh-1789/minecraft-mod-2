package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class WinterheartParticles {
    private WinterheartParticles() {
    }

    public static final SimpleParticleType SNOW_FOOTPRINT = register("snow_footprint", FabricParticleTypes.simple(true));
    public static final SimpleParticleType SPIRIT_FOOTPRINT = register("spirit_footprint", FabricParticleTypes.simple(true));
    public static final SimpleParticleType HEARTH_EMBER = register("hearth_ember", FabricParticleTypes.simple(false));
    public static final SimpleParticleType FROST_WIND_SNOW = register("frost_wind_snow", FabricParticleTypes.simple(false));
    public static final SimpleParticleType GEOTHERMAL_STEAM = register("geothermal_steam", FabricParticleTypes.simple(false));

    private static SimpleParticleType register(String path, SimpleParticleType type) {
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, WinterheartMod.id(path), type);
    }

    public static void init() {
        // Static initialization triggers registration
    }
}
