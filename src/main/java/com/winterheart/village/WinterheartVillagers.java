package com.winterheart.village;

import com.google.common.collect.ImmutableSet;
import com.winterheart.WinterheartMod;
import com.winterheart.item.relic.RimeCompassItem;
import com.winterheart.registry.WinterheartBlocks;
import com.winterheart.registry.WinterheartItems;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public final class WinterheartVillagers {
    private WinterheartVillagers() {
    }

    public static final PoiType HEARTHKEEPER_POI = PointOfInterestHelper.register(
            WinterheartMod.id("hearthkeeper"),
            1, 1,
            WinterheartBlocks.OFFERING_TABLE
    );

    public static final ResourceKey<PoiType> HEARTHKEEPER_POI_KEY = ResourceKey.create(
            Registries.POINT_OF_INTEREST_TYPE,
            WinterheartMod.id("hearthkeeper")
    );

    public static final VillagerProfession HEARTHKEEPER = Registry.register(
            BuiltInRegistries.VILLAGER_PROFESSION,
            WinterheartMod.id("hearthkeeper"),
            new VillagerProfession(
                    "hearthkeeper",
                    holder -> holder.is(HEARTHKEEPER_POI_KEY),
                    holder -> holder.is(HEARTHKEEPER_POI_KEY),
                    ImmutableSet.of(WinterheartItems.LANTERN_BERRIES, WinterheartItems.WARMTH_BUNDLE),
                    ImmutableSet.of(WinterheartBlocks.WINTER_HEARTH),
                    SoundEvents.VILLAGER_WORK_CLERIC
            )
    );

    public static void init() {
        registerVillagerTrades();
        registerWanderingTraderOffers();
    }

    private static void registerVillagerTrades() {
        // Level 1: Novice - Lanterns, snacks, lantern berries & fuel
        TradeOfferHelper.registerVillagerOffers(HEARTHKEEPER, 1, list -> {
            list.add(buyForEmeralds(WinterheartItems.LANTERN_BERRIES, 8, 1, 16, 2));
            list.add(buyForEmeralds(WinterheartBlocks.FROSTWOOD_LOG, 12, 1, 16, 2));
            list.add(sellForEmeralds(2, WinterheartBlocks.CARVED_WINTER_LANTERN, 1, 12, 2));
            list.add(sellForEmeralds(2, WinterheartItems.FROST_FLATBREAD, 2, 12, 2));
        });

        // Level 2: Apprentice - Ember logs, berry brew & basic warm-biome materials (sand, terracotta)
        TradeOfferHelper.registerVillagerOffers(HEARTHKEEPER, 2, list -> {
            list.add(sellForEmeralds(3, WinterheartItems.EMBER_HEART_LOG, 2, 12, 5));
            list.add(sellForEmeralds(4, WinterheartItems.SPICED_BERRY_BREW, 1, 10, 5));
            list.add(sellForEmeralds(2, Items.TERRACOTTA, 8, 12, 5));
            list.add(sellForEmeralds(1, Items.SAND, 8, 12, 5));
        });

        // Level 3: Journeyman - Chimes, winter attire & jungle/swamp vanilla progression items
        TradeOfferHelper.registerVillagerOffers(HEARTHKEEPER, 3, list -> {
            list.add(sellForEmeralds(7, WinterheartBlocks.FROST_CHIME, 1, 8, 10));
            list.add(sellForEmeralds(6, WinterheartItems.WINTER_HOOD, 1, 4, 10));
            list.add(sellForEmeralds(8, WinterheartItems.WINTER_BOOTS, 1, 4, 10));
            list.add(sellForEmeralds(3, Items.BAMBOO, 6, 12, 8));
            list.add(sellForEmeralds(4, Items.COCOA_BEANS, 4, 12, 8));
            list.add(sellForEmeralds(2, Items.GREEN_DYE, 4, 12, 8));
        });

        // Level 4: Expert - Honey draft, warmth bundles, full coat/leggings & ancient shards
        TradeOfferHelper.registerVillagerOffers(HEARTHKEEPER, 4, list -> {
            list.add(sellForEmeralds(6, WinterheartItems.HEARTH_HONEY_DRAFT, 1, 8, 15));
            list.add(sellForEmeralds(5, WinterheartItems.WARMTH_BUNDLE, 1, 8, 15));
            list.add(sellForEmeralds(10, WinterheartItems.WINTER_COAT, 1, 3, 15));
            list.add(sellForEmeralds(9, WinterheartItems.WINTER_LEGGINGS, 1, 3, 15));
            list.add(sellForEmeralds(11, WinterheartItems.ANCIENT_RIME_SHARD, 1, 6, 18));
        });

        // Level 5: Master - Explorer Map to Winterheart Shrine (bounded radius) & Hearth Lantern
        TradeOfferHelper.registerVillagerOffers(HEARTHKEEPER, 5, list -> {
            list.add((entity, random) -> {
                if (!(entity.level() instanceof ServerLevel sl)) return null;
                BlockPos shrinePos = sl.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)
                        ? com.winterheart.world.WinterSearchCache.findNearestShrine(sl, entity.blockPosition(), 6)
                        : null;
                if (shrinePos == null) {
                    return new MerchantOffer(new ItemCost(Items.EMERALD, 14),
                            new ItemStack(WinterheartItems.RIME_COMPASS, 1), 3, 25, 0.2F);
                }
                ItemStack map = MapItem.create(sl, shrinePos.getX(), shrinePos.getZ(), (byte) 2, true, true);
                MapItem.renderBiomePreviewMap(sl, map);
                MapItemSavedData.addTargetDecoration(map, shrinePos, "+", MapDecorationTypes.BLUE_MARKER);
                map.set(DataComponents.ITEM_NAME, Component.translatable("item.winterheart.shrine_map"));
                return new MerchantOffer(new ItemCost(Items.EMERALD, 14), java.util.Optional.of(new ItemCost(Items.COMPASS, 1)),
                        map, 4, 30, 0.2F);
            });
            list.add(sellForEmeralds(8, WinterheartBlocks.HEARTH_LANTERN, 1, 8, 20));
            list.add(sellForEmeralds(16, WinterheartItems.WAYFARER_STEW, 3, 8, 20));
        });
    }

    private static void registerWanderingTraderOffers() {
        TradeOfferHelper.registerWanderingTraderOffers(1, list -> {
            list.add(sellForEmeralds(3, WinterheartItems.LANTERN_BERRIES, 4, 8, 2));
            list.add(sellForEmeralds(4, Items.BAMBOO, 4, 8, 2));
            list.add(sellForEmeralds(4, Items.COCOA_BEANS, 3, 8, 2));
            list.add(sellForEmeralds(5, Items.JUNGLE_SAPLING, 1, 4, 3));
            list.add(sellForEmeralds(5, Items.ACACIA_SAPLING, 1, 4, 3));
        });
    }

    private static VillagerTrades.ItemListing sellForEmeralds(int emeraldCost, ItemLike item, int count, int maxUses, int xp) {
        return (entity, random) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, emeraldCost),
                new ItemStack(item, count),
                maxUses, xp, 0.05F
        );
    }

    private static VillagerTrades.ItemListing buyForEmeralds(ItemLike item, int itemCount, int emeraldGain, int maxUses, int xp) {
        return (entity, random) -> new MerchantOffer(
                new ItemCost(item, itemCount),
                new ItemStack(Items.EMERALD, emeraldGain),
                maxUses, xp, 0.05F
        );
    }
}
