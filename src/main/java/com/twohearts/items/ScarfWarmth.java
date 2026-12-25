package com.twohearts.items;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;

import java.util.List;

/** Красный и розовый шарфики во вторых руках у двух игроков рядом дают «Тепло рядом». */
public final class ScarfWarmth {
    private static final double RANGE = 8.0;

    private ScarfWarmth() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 40 != 0) return;
            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            for (ServerPlayer red : players) {
                if (!wears(red, ModItems.RED_SCARF)) continue;
                for (ServerPlayer pink : players) {
                    if (pink == red || !wears(pink, ModItems.PINK_SCARF)) continue;
                    if (pink.level() != red.level() || pink.distanceTo(red) > RANGE) continue;
                    warm(red);
                    warm(pink);
                }
            }
        });
    }

    private static boolean wears(ServerPlayer player, Item scarf) {
        return player.getOffhandItem().is(scarf);
    }

    private static void warm(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(ModItems.WARMTH, 100, 0, true, false, true));
    }
}
