package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import com.winterheart.block.entity.FrostChimeBlockEntity;
import com.winterheart.block.entity.HearthKettleBlockEntity;
import com.winterheart.block.entity.OfferingTableBlockEntity;
import com.winterheart.block.entity.WinterHearthBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class WinterheartBlockEntities {
    private WinterheartBlockEntities() {
    }

    public static final BlockEntityType<WinterHearthBlockEntity> WINTER_HEARTH = register("winter_hearth",
            BlockEntityType.Builder.of(WinterHearthBlockEntity::new, WinterheartBlocks.WINTER_HEARTH).build(null));

    public static final BlockEntityType<HearthKettleBlockEntity> HEARTH_KETTLE = register("hearth_kettle",
            BlockEntityType.Builder.of(HearthKettleBlockEntity::new, WinterheartBlocks.HEARTH_KETTLE).build(null));

    public static final BlockEntityType<FrostChimeBlockEntity> FROST_CHIME = register("frost_chime",
            BlockEntityType.Builder.of(FrostChimeBlockEntity::new, WinterheartBlocks.FROST_CHIME).build(null));

    public static final BlockEntityType<OfferingTableBlockEntity> OFFERING_TABLE = register("offering_table",
            BlockEntityType.Builder.of(OfferingTableBlockEntity::new, WinterheartBlocks.OFFERING_TABLE).build(null));

    private static <T extends BlockEntity> BlockEntityType<T> register(String path, BlockEntityType<T> type) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, WinterheartMod.id(path), type);
    }

    public static void init() {
        // Static initialization triggers registration
    }
}
