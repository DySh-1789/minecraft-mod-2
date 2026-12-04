package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import com.winterheart.item.WinterAttireItem;
import com.winterheart.item.WinterDrinkItem;
import com.winterheart.item.relic.EternalHearthLanternItem;
import com.winterheart.item.relic.HornOfCalmItem;
import com.winterheart.item.relic.RimeCompassItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.UseAnim;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class WinterheartItems {
    private static final List<Item> ALL_ITEMS = new ArrayList<>();

    private WinterheartItems() {
    }

    // Ingredients & Tradition Materials
    public static final Item LANTERN_BERRIES = register("lantern_berries",
            new ItemNameBlockItem(WinterheartBlocks.LANTERN_BERRY_BUSH, new Item.Properties()
                    .food(new FoodProperties.Builder()
                            .nutrition(3)
                            .saturationModifier(0.4F)
                            .fast()
                            .build())));

    public static final Item EMBER_HEART_LOG = register("ember_heart_log",
            new Item(new Item.Properties()));

    public static final Item WARMTH_BUNDLE = register("warmth_bundle",
            new Item(new Item.Properties().stacksTo(16)));

    public static final Item ANCIENT_RIME_SHARD = register("ancient_rime_shard",
            new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final Item LANTERNER_EMBER = register("lanterner_ember",
            new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final Item GLACIER_CORE = register("glacier_core",
            new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final Item FROST_STAG_ANTLER_SHARD = register("frost_stag_antler_shard",
            new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    // Cozy Drinks & Foods
    public static final Item SPICED_BERRY_BREW = register("spiced_berry_brew",
            new WinterDrinkItem(new Item.Properties()
                    .stacksTo(16)
                    .food(new FoodProperties.Builder()
                            .nutrition(4)
                            .saturationModifier(0.6F)
                            .alwaysEdible()
                            .usingConvertsTo(Items.GLASS_BOTTLE)
                            .build()),
                    UseAnim.DRINK, 50.0f, 3600, 0, "tooltip.winterheart.spiced_berry_brew"));

    public static final Item HEARTH_HONEY_DRAFT = register("hearth_honey_draft",
            new WinterDrinkItem(new Item.Properties()
                    .stacksTo(16)
                    .food(new FoodProperties.Builder()
                            .nutrition(6)
                            .saturationModifier(0.8F)
                            .alwaysEdible()
                            .usingConvertsTo(Items.GLASS_BOTTLE)
                            .build()),
                    UseAnim.DRINK, 80.0f, 4800, 1, "tooltip.winterheart.hearth_honey_draft"));

    public static final Item WAYFARER_STEW = register("wayfarer_stew",
            new WinterDrinkItem(new Item.Properties()
                    .stacksTo(16)
                    .food(new FoodProperties.Builder()
                            .nutrition(10)
                            .saturationModifier(0.9F)
                            .usingConvertsTo(Items.BOWL)
                            .build()),
                    UseAnim.EAT, 60.0f, 3600, 0, "tooltip.winterheart.wayfarer_stew"));

    public static final Item FROST_FLATBREAD = register("frost_flatbread",
            new WinterDrinkItem(new Item.Properties()
                    .food(new FoodProperties.Builder()
                            .nutrition(6)
                            .saturationModifier(0.65F)
                            .build()),
                    UseAnim.EAT, 22.0f, 1200, 0, "tooltip.winterheart.frost_flatbread"));

    // Winter Attire Armor
    public static final Item WINTER_HOOD = register("winter_hood",
            new WinterAttireItem(WinterheartArmorMaterials.WINTER_ATTIRE, ArmorItem.Type.HELMET,
                    new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(12))));

    public static final Item WINTER_COAT = register("winter_coat",
            new WinterAttireItem(WinterheartArmorMaterials.WINTER_ATTIRE, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(12))));

    public static final Item WINTER_LEGGINGS = register("winter_leggings",
            new WinterAttireItem(WinterheartArmorMaterials.WINTER_ATTIRE, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(12))));

    public static final Item WINTER_BOOTS = register("winter_boots",
            new WinterAttireItem(WinterheartArmorMaterials.WINTER_ATTIRE, ArmorItem.Type.BOOTS,
                    new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(12))));

    // Legendary Relics
    public static final Item ETERNAL_HEARTH_LANTERN = register("eternal_hearth_lantern",
            new EternalHearthLanternItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final Item HORN_OF_CALM = register("horn_of_calm",
            new HornOfCalmItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final Item RIME_COMPASS = register("rime_compass",
            new RimeCompassItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // Spawn Eggs
    public static final Item FROST_STAG_SPAWN_EGG = register("frost_stag_spawn_egg",
            new SpawnEggItem(WinterheartEntities.FROST_STAG, 0xE6F2FA, 0x67C8D9, new Item.Properties()));

    public static final Item BLIZZARD_LANTERNER_SPAWN_EGG = register("blizzard_lanterner_spawn_egg",
            new SpawnEggItem(WinterheartEntities.BLIZZARD_LANTERNER, 0x394D63, 0xF5B342, new Item.Properties()));

    public static final Item RIME_SPRITE_SPAWN_EGG = register("rime_sprite_spawn_egg",
            new SpawnEggItem(WinterheartEntities.RIME_SPRITE, 0x8CE3FF, 0x2F6690, new Item.Properties()));

    public static final Item GLACIER_WARDEN_SPAWN_EGG = register("glacier_warden_spawn_egg",
            new SpawnEggItem(WinterheartEntities.GLACIER_WARDEN, 0x2B4257, 0x99E6FF, new Item.Properties()));

    private static <T extends Item> T register(String path, T item) {
        T registered = Registry.register(BuiltInRegistries.ITEM, WinterheartMod.id(path), item);
        ALL_ITEMS.add(registered);
        return registered;
    }

    public static List<Item> getRegisteredItems() {
        return Collections.unmodifiableList(ALL_ITEMS);
    }

    public static void init() {
        // Static initialization triggers registration
    }
}
