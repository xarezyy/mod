package com.twohearts.items;

import com.twohearts.TwoHearts;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public final class ModItems {
    public static final Holder<MobEffect> WARMTH = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT, TwoHearts.id("warmth"), new WarmthEffect());

    public static final Item RED_SCARF = item("red_scarf", new Item(new Item.Properties().stacksTo(1)));
    public static final Item PINK_SCARF = item("pink_scarf", new Item(new Item.Properties().stacksTo(1)));
    public static final Item HOT_COCOA = item("hot_cocoa", new CocoaItem(new Item.Properties()
            .stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.4F).alwaysEdible().build())));

    private ModItems() {}

    private static Item item(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, TwoHearts.id(name), item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(RED_SCARF);
            entries.accept(PINK_SCARF);
            entries.accept(HOT_COCOA);
        });
    }
}
