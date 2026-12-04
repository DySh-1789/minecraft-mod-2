package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class WinterheartCreativeTab {
    private WinterheartCreativeTab() {
    }

    public static final CreativeModeTab MAIN_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            WinterheartMod.id("main"),
            FabricItemGroup.builder()
                    .icon(() -> new ItemStack(WinterheartBlocks.WINTER_HEARTH))
                    .title(Component.translatable("itemGroup.winterheart.main"))
                    .displayItems((params, output) -> {
                        for (Item blockItem : WinterheartBlocks.getRegisteredBlockItems()) {
                            output.accept(blockItem);
                        }
                        for (Item item : WinterheartItems.getRegisteredItems()) {
                            output.accept(item);
                        }
                    })
                    .build()
    );

    public static void init() {
        // Static initialization triggers registration
    }
}
