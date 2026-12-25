package com.twohearts.world;

import com.twohearts.blocks.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Наряженная ёлка с гирляндами, звездой и подарками у ствола. */
public class FestiveTreeFeature extends Feature<NoneFeatureConfiguration> {
    private static final int HEIGHT = 8;
    /** Радиус хвои на каждой высоте, начиная с y = 0. */
    private static final int[] RADIUS = {0, 0, 3, 2, 3, 2, 1, 1};

    public FestiveTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos base = context.origin();
        RandomSource random = context.random();

        BlockState ground = level.getBlockState(base.below());
        if (!ground.is(BlockTags.DIRT) && !ground.is(BlockTags.SAND) && !ground.is(Blocks.SNOW_BLOCK)) return false;
        for (int y = 0; y <= HEIGHT; y++) {
            if (!free(level, base.above(y))) return false;
        }

        BlockState needles = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int y = 2; y < HEIGHT; y++) {
            int radius = RADIUS[y];
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    // Срезаем углы, чтобы крона была круглой.
                    if (x * x + z * z > radius * radius + 1) continue;
                    BlockPos pos = base.offset(x, y, z);
                    if (!free(level, pos)) continue;
                    boolean light = random.nextInt(6) == 0;
                    setBlock(level, pos, light ? ModBlocks.GARLAND_NEEDLES.defaultBlockState() : needles);
                }
            }
        }
        for (int y = 0; y < HEIGHT - 1; y++) {
            setBlock(level, base.above(y), Blocks.SPRUCE_LOG.defaultBlockState());
        }
        setBlock(level, base.above(HEIGHT - 1), needles);
        setBlock(level, base.above(HEIGHT), ModBlocks.FESTIVE_STAR.defaultBlockState());

        BlockState[] gifts = {
                ModBlocks.RED_GIFT.defaultBlockState(),
                ModBlocks.BLUE_GIFT.defaultBlockState(),
                ModBlocks.GREEN_GIFT.defaultBlockState()};
        int[][] spots = {{2, 0}, {-2, 1}, {0, -2}, {1, 2}};
        for (int[] spot : spots) {
            BlockPos pos = base.offset(spot[0], 0, spot[1]);
            if (free(level, pos) && level.getBlockState(pos.below()).isSolid()) {
                setBlock(level, pos, gifts[random.nextInt(gifts.length)]);
            }
        }
        return true;
    }

    private static boolean free(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced();
    }
}
