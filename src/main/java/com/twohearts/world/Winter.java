package com.twohearts.world;

import com.twohearts.TwoHearts;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Зима во всём верхнем мире: холодный климат даёт снегопад, лёд на воде
 * и снежный покров при генерации. Плюс наряженные ёлки.
 */
public final class Winter {
    public static final Feature<NoneFeatureConfiguration> FESTIVE_TREE = new FestiveTreeFeature();
    public static final ResourceKey<PlacedFeature> FESTIVE_TREE_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, TwoHearts.id("festive_tree"));

    private Winter() {}

    public static void register() {
        Registry.register(BuiltInRegistries.FEATURE, TwoHearts.id("festive_tree"), FESTIVE_TREE);

        BiomeModifications.create(TwoHearts.id("winter"))
                .add(ModificationPhase.POST_PROCESSING, BiomeSelectors.tag(BiomeTags.IS_OVERWORLD), biome -> {
                    biome.getWeather().setPrecipitation(true);
                    biome.getWeather().setTemperature(0.0F);
                });

        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_OVERWORLD),
                GenerationStep.Decoration.VEGETAL_DECORATION, FESTIVE_TREE_PLACED);
    }
}
