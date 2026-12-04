package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class WinterheartSounds {
    private WinterheartSounds() {
    }

    public static final SoundEvent AMBIENT_BLIZZARD_WIND_OUTDOOR = register("ambient.blizzard_wind_outdoor");
    public static final SoundEvent AMBIENT_BLIZZARD_WIND_INDOOR = register("ambient.blizzard_wind_indoor");

    public static final SoundEvent BLOCK_HEARTH_CRACKLE = register("block.hearth_crackle");
    public static final SoundEvent BLOCK_FROST_CHIME = register("block.frost_chime");
    public static final SoundEvent BLOCK_KETTLE_BUBBLE = register("block.kettle_bubble");

    public static final SoundEvent STEP_DEEP_SNOW = register("step.deep_snow");
    public static final SoundEvent ITEM_HORN_OF_CALM = register("item.horn_of_calm");

    public static final SoundEvent ENTITY_FROST_STAG_AMBIENT = register("entity.frost_stag.ambient");
    public static final SoundEvent ENTITY_FROST_STAG_HURT = register("entity.frost_stag.hurt");

    public static final SoundEvent ENTITY_BLIZZARD_LANTERNER_AMBIENT = register("entity.blizzard_lanterner.ambient");
    public static final SoundEvent ENTITY_BLIZZARD_LANTERNER_GIFT = register("entity.blizzard_lanterner.gift");

    public static final SoundEvent ENTITY_RIME_SPRITE_AMBIENT = register("entity.rime_sprite.ambient");
    public static final SoundEvent ENTITY_RIME_SPRITE_FLEE = register("entity.rime_sprite.flee");
    public static final SoundEvent ENTITY_RIME_SPRITE_HURT = register("entity.rime_sprite.hurt");

    public static final SoundEvent ENTITY_GLACIER_WARDEN_AMBIENT = register("entity.glacier_warden.ambient");
    public static final SoundEvent ENTITY_GLACIER_WARDEN_SLAM = register("entity.glacier_warden.slam");
    public static final SoundEvent ENTITY_GLACIER_WARDEN_HURT = register("entity.glacier_warden.hurt");
    public static final SoundEvent ENTITY_GLACIER_WARDEN_DEATH = register("entity.glacier_warden.death");

    private static SoundEvent register(String path) {
        ResourceLocation id = WinterheartMod.id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {
        // Static initialization triggers registration
    }
}
