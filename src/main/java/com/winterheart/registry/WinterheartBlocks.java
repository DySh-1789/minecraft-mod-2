package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import com.winterheart.block.CarvedWinterLanternBlock;
import com.winterheart.block.FrostChimeBlock;
import com.winterheart.block.FrostwoodSaplingBlock;
import com.winterheart.block.FrostwoodStairBlock;
import com.winterheart.block.GeothermalVentBlock;
import com.winterheart.block.HearthKettleBlock;
import com.winterheart.block.LanternBerryBushBlock;
import com.winterheart.block.OfferingTableBlock;
import com.winterheart.block.WinterHearthBlock;
import com.winterheart.world.biome.WinterheartFeatures;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class WinterheartBlocks {
    private static final List<Item> BLOCK_ITEMS = new ArrayList<>();

    private WinterheartBlocks() {
    }

    // Frostwood wood set
    public static final Block FROSTWOOD_LOG = registerWithItem("frostwood_log",
            new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LOG).mapColor(MapColor.COLOR_LIGHT_BLUE)));

    public static final Block STRIPPED_FROSTWOOD_LOG = registerWithItem("stripped_frostwood_log",
            new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_SPRUCE_LOG).mapColor(MapColor.SNOW)));

    public static final Block FROSTWOOD_PLANKS = registerWithItem("frostwood_planks",
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS).mapColor(MapColor.SNOW)));

    public static final Block FROSTWOOD_STAIRS = registerWithItem("frostwood_stairs",
            new FrostwoodStairBlock(FROSTWOOD_PLANKS.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(FROSTWOOD_PLANKS)));

    public static final Block FROSTWOOD_SLAB = registerWithItem("frostwood_slab",
            new SlabBlock(BlockBehaviour.Properties.ofFullCopy(FROSTWOOD_PLANKS)));

    public static final Block FROSTWOOD_FENCE = registerWithItem("frostwood_fence",
            new FenceBlock(BlockBehaviour.Properties.ofFullCopy(FROSTWOOD_PLANKS)));

    public static final Block FROSTWOOD_LEAVES = registerWithItem("frostwood_leaves",
            new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LEAVES).mapColor(MapColor.COLOR_CYAN)));

    public static final Block FROSTWOOD_SAPLING = registerWithItem("frostwood_sapling",
            new FrostwoodSaplingBlock(WinterheartFeatures.FROSTWOOD_TREE_GROWER,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_SAPLING)));

    // Frost Dunes & Geothermal materials
    public static final Block FROST_SAND = registerWithItem("frost_sand",
            new ColoredFallingBlock(new ColorRGBA(0xD8E8F0),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.SNOW).sound(SoundType.SAND)));

    public static final Block CARVED_FROSTSTONE = registerWithItem("carved_froststone",
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS).mapColor(MapColor.ICE)));

    public static final Block FROSTSTONE_BRICKS = registerWithItem("froststone_bricks",
            new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).mapColor(MapColor.ICE)));

    public static final Block GEOTHERMAL_VENT = registerWithItem("geothermal_vent",
            new GeothermalVentBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.BASALT)
                    .lightLevel(state -> 4)
                    .requiresCorrectToolForDrops()));

    public static final Block LANTERN_BERRY_BUSH = registerOnly("lantern_berry_bush",
            new LanternBerryBushBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .randomTicks()
                    .noCollission()
                    .sound(SoundType.SWEET_BERRY_BUSH)
                    .pushReaction(PushReaction.DESTROY)
                    .lightLevel(state -> state.getValue(SweetBerryBushBlock.AGE) >= 2 ? 7 : 2)));

    // Cozy Traditions & Functional Blocks
    public static final Block WINTER_HEARTH = registerWithItem("winter_hearth",
            new WinterHearthBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(WinterHearthBlock.LIT) ? 15 : 0)));

    public static final Block HEARTH_KETTLE = registerWithItem("hearth_kettle",
            new HearthKettleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.8F, 4.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final Block FROST_CHIME = registerWithItem("frost_chime",
            new FrostChimeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.ICE)
                    .strength(1.0F)
                    .sound(SoundType.AMETHYST)
                    .noOcclusion()
                    .lightLevel(state -> 5)));

    public static final Block CARVED_WINTER_LANTERN = registerWithItem("carved_winter_lantern",
            new CarvedWinterLanternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).lightLevel(s -> 15)));

    public static final Block HEARTH_LANTERN = registerWithItem("hearth_lantern",
            new CarvedWinterLanternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).lightLevel(s -> 15)));

    public static final Block OFFERING_TABLE = registerWithItem("offering_table",
            new OfferingTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(OfferingTableBlock.HAS_OFFERING) ? 7 : 0)));

    private static <T extends Block> T registerOnly(String path, T block) {
        ResourceLocation id = WinterheartMod.id(path);
        return Registry.register(BuiltInRegistries.BLOCK, id, block);
    }

    private static <T extends Block> T registerWithItem(String path, T block) {
        ResourceLocation id = WinterheartMod.id(path);
        T registered = Registry.register(BuiltInRegistries.BLOCK, id, block);
        Item blockItem = Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(registered, new Item.Properties()));
        BLOCK_ITEMS.add(blockItem);
        return registered;
    }

    public static List<Item> getRegisteredBlockItems() {
        return Collections.unmodifiableList(BLOCK_ITEMS);
    }

    public static void init() {
        net.fabricmc.fabric.api.registry.StrippableBlockRegistry.register(FROSTWOOD_LOG, STRIPPED_FROSTWOOD_LOG);
        net.fabricmc.fabric.api.registry.FlammableBlockRegistry flammable =
                net.fabricmc.fabric.api.registry.FlammableBlockRegistry.getDefaultInstance();
        flammable.add(FROSTWOOD_LOG, 5, 5);
        flammable.add(STRIPPED_FROSTWOOD_LOG, 5, 5);
        flammable.add(FROSTWOOD_PLANKS, 5, 20);
        flammable.add(FROSTWOOD_STAIRS, 5, 20);
        flammable.add(FROSTWOOD_SLAB, 5, 20);
        flammable.add(FROSTWOOD_FENCE, 5, 20);
        flammable.add(FROSTWOOD_LEAVES, 30, 60);
    }
}
