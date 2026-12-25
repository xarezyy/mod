package com.twohearts.test;

import com.twohearts.blocks.ModBlocks;
import com.twohearts.world.Winter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Optional;

/** Автопроверки на настоящем сервере (запускаются на GitHub). */
public class TwoHeartsGameTest implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void winterIsApplied(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : java.util.List.of(Biomes.PLAINS, Biomes.DESERT, Biomes.JUNGLE)) {
            float temperature = biomes.getOrThrow(key).getBaseTemperature();
            helper.assertTrue(temperature <= 0.15F, "biome is not snowy: " + key.location());
        }
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .containsKey(Winter.FESTIVE_TREE_PLACED), "placed feature is missing");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void festiveTreeGrows(GameTestHelper helper) {
        // Высоко над тестовой клеткой: внутри неё ёлке тесно.
        BlockPos ground = helper.absolutePos(new BlockPos(3, 1, 3)).above(30);
        helper.getLevel().setBlockAndUpdate(ground, Blocks.DIRT.defaultBlockState());
        BlockPos base = ground.above();
        boolean placed = Winter.FESTIVE_TREE.place(NoneFeatureConfiguration.INSTANCE, helper.getLevel(),
                helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().getRandom(), base);
        helper.assertTrue(placed, "tree was not placed");
        helper.assertTrue(helper.getLevel().getBlockState(base.above(8)).is(ModBlocks.FESTIVE_STAR), "no star");
        helper.succeed();
    }
}
