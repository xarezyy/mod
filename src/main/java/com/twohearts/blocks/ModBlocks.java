package com.twohearts.blocks;

import com.twohearts.TwoHearts;
import com.twohearts.items.ModItems;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.List;

/** Новогодние блоки и своя вкладка в творческом режиме. */
public final class ModBlocks {
    private static final List<Block> ALL = new ArrayList<>();

    public static final Block GARLAND_NEEDLES = block("garland_needles", new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT).strength(0.4F).sound(SoundType.GRASS).lightLevel(state -> 11)));
    public static final Block FESTIVE_STAR = block("festive_star", new StarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD).instabreak().sound(SoundType.AMETHYST).lightLevel(state -> 15)
            .noCollission().noOcclusion()));
    public static final Block RED_GIFT = gift("red_gift", MapColor.COLOR_RED);
    public static final Block BLUE_GIFT = gift("blue_gift", MapColor.COLOR_BLUE);
    public static final Block GREEN_GIFT = gift("green_gift", MapColor.COLOR_GREEN);
    public static final Block CANDY_CANE_BLOCK = block("candy_cane_block", new RotatedPillarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.8F).sound(SoundType.WOOD)));
    public static final Block FESTIVE_LAMP = block("festive_lamp", new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD).strength(0.5F).sound(SoundType.GLASS).lightLevel(state -> 15)));

    private ModBlocks() {}

    private static Block gift(String name, MapColor color) {
        return block(name, new Block(BlockBehaviour.Properties.of()
                .mapColor(color).strength(0.5F).sound(SoundType.WOOL)));
    }

    private static Block block(String name, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, TwoHearts.id(name), block);
        Registry.register(BuiltInRegistries.ITEM, TwoHearts.id(name), new BlockItem(block, new Item.Properties()));
        ALL.add(block);
        return block;
    }

    public static void register() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TwoHearts.id("new_year"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.twohearts.new_year"))
                .icon(() -> new ItemStack(FESTIVE_STAR))
                .displayItems((parameters, output) -> {
                    ALL.forEach(output::accept);
                    output.accept(ModItems.RED_SCARF);
                    output.accept(ModItems.PINK_SCARF);
                    output.accept(ModItems.HOT_COCOA);
                })
                .build());
    }
}
