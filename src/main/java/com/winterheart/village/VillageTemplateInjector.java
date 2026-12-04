package com.winterheart.village;

import com.mojang.datafixers.util.Pair;
import com.winterheart.WinterheartMod;
import com.winterheart.mixin.StructureTemplatePoolAccessor;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;

import java.util.ArrayList;
import java.util.List;

public final class VillageTemplateInjector {
    private static final ResourceKey<StructureProcessorList> EMPTY_PROCESSOR_LIST =
            ResourceKey.create(Registries.PROCESSOR_LIST, ResourceLocation.withDefaultNamespace("empty"));

    private VillageTemplateInjector() {
    }

    public static void inject(MinecraftServer server) {
        Registry<StructureTemplatePool> poolRegistry = server.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        Registry<StructureProcessorList> processorRegistry = server.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST);
        Holder<StructureProcessorList> emptyProcessors = processorRegistry.getHolderOrThrow(EMPTY_PROCESSOR_LIST);

        addBuildingToPool(poolRegistry, emptyProcessors,
                ResourceLocation.withDefaultNamespace("village/snowy/houses"),
                "winterheart:village/hearthkeeper_house",
                6,
                StructureTemplatePool.Projection.RIGID);

        addBuildingToPool(poolRegistry, emptyProcessors,
                ResourceLocation.withDefaultNamespace("village/snowy/decor"),
                "winterheart:village/winter_lantern_post",
                4,
                StructureTemplatePool.Projection.RIGID);

        addBuildingToPool(poolRegistry, emptyProcessors,
                ResourceLocation.withDefaultNamespace("village/snowy/decor"),
                "winterheart:village/offering_spruce",
                3,
                StructureTemplatePool.Projection.RIGID);
    }

    private static void addBuildingToPool(Registry<StructureTemplatePool> poolRegistry,
                                          Holder<StructureProcessorList> emptyProcessors,
                                          ResourceLocation poolId,
                                          String templateId,
                                          int weight,
                                          StructureTemplatePool.Projection projection) {
        StructureTemplatePool pool = poolRegistry.get(poolId);
        if (pool == null) {
            WinterheartMod.LOGGER.debug("Village pool {} not present, skipping injection", poolId);
            return;
        }

        StructureTemplatePoolAccessor accessor = (StructureTemplatePoolAccessor) pool;
        // Avoid duplicate injection or allocation on reload
        String exactMarker = "[" + templateId + "]";
        for (Pair<StructurePoolElement, Integer> existing : accessor.winterheart$getRawTemplates()) {
            if (existing.getFirst().toString().contains(exactMarker)) {
                return;
            }
        }

        SinglePoolElement element = StructurePoolElement.single(templateId, emptyProcessors).apply(projection);

        List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(accessor.winterheart$getRawTemplates());
        raw.add(Pair.of(element, weight));
        accessor.winterheart$setRawTemplates(raw);

        ObjectArrayList<StructurePoolElement> templates = new ObjectArrayList<>(accessor.winterheart$getTemplates());
        for (int i = 0; i < weight; i++) {
            templates.add(element);
        }
        accessor.winterheart$setTemplates(templates);
    }
}
