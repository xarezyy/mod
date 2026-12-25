package com.twohearts.mixin;

import com.twohearts.romantic.InteractionManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Обязательно разъединить пару ДО того, как ваниль начнёт удалять игрока:
 * иначе при выходе «пассажира» игра удалит и того, кто его нёс.
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "remove", at = @At("HEAD"))
    private void twohearts$release(ServerPlayer player, CallbackInfo ci) {
        InteractionManager.forget(player);
    }
}
