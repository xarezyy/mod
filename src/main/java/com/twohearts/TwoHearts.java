package com.twohearts;

import com.twohearts.blocks.ModBlocks;
import com.twohearts.items.ModItems;
import com.twohearts.items.ScarfWarmth;
import com.twohearts.network.Network;
import com.twohearts.romantic.HeartsCommands;
import com.twohearts.romantic.InteractionManager;
import com.twohearts.romantic.SeatEntity;
import com.twohearts.world.Winter;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class TwoHearts implements ModInitializer {
    public static final String MOD_ID = "twohearts";

    public static final EntityType<SeatEntity> SEAT = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, id("seat"),
            EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.0F, 0.0F)
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(8)
                    .build("seat"));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModItems.register();
        ModBlocks.register();
        Winter.register();
        Network.register();
        InteractionManager.register();
        HeartsCommands.register();
        ScarfWarmth.register();
    }
}
