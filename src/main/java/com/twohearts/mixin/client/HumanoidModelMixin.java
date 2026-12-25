package com.twohearts.mixin.client;

import com.twohearts.client.PoseAnimator;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void twohearts$pose(LivingEntity entity, float limbSwing, float limbSwingAmount, float age,
                                float headYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof Player player) {
            PoseAnimator.apply((HumanoidModel<?>) (Object) this, player, age);
        }
    }
}
