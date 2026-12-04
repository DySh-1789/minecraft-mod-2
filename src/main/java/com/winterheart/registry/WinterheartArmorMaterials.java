package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;

public final class WinterheartArmorMaterials {
    private WinterheartArmorMaterials() {
    }

    public static final Holder<ArmorMaterial> WINTER_ATTIRE = Registry.registerForHolder(
            BuiltInRegistries.ARMOR_MATERIAL,
            WinterheartMod.id("winter_attire"),
            new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 2);
                        map.put(ArmorItem.Type.LEGGINGS, 4);
                        map.put(ArmorItem.Type.CHESTPLATE, 5);
                        map.put(ArmorItem.Type.HELMET, 2);
                        map.put(ArmorItem.Type.BODY, 4);
                    }),
                    14,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(ItemTags.WOOL),
                    List.of(new ArmorMaterial.Layer(WinterheartMod.id("winter_attire"))),
                    0.0F,
                    0.0F
            )
    );

    public static void init() {
        // Static initialization triggers registration
    }
}
