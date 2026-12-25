package com.twohearts.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.twohearts.romantic.Action;
import com.twohearts.romantic.PoseState;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Переносимый всегда повёрнут так же, как носильщик (ваниль крутит его вслед за головой),
 * а в позе «как невесту» ещё и лежит горизонтально, лицом вверх.
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("TAIL"))
    private void twohearts$lieInArms(AbstractClientPlayer player, PoseStack stack, float bob, float bodyYaw,
                                     float partialTick, float scale, CallbackInfo ci) {
        PoseState pose = PoseState.CLIENT.get(player.getUUID());
        if (pose == null || pose.action().kind != Action.Kind.CARRY || pose.initiator()) return;
        if (!(player.getVehicle() instanceof Player carrier)) return;
        float wanted = Mth.rotLerp(partialTick, carrier.yBodyRotO, carrier.yBodyRot);
        stack.mulPose(Axis.YP.rotationDegrees(bodyYaw - wanted));
        if (pose.action() != Action.CARRY_BRIDAL) return;
        stack.translate(0.0F, 0.9F, 0.0F);
        stack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        stack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        stack.translate(0.0F, -0.9F, 0.0F);
    }
}
