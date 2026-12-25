package com.twohearts.mixin;

import com.twohearts.romantic.Action;
import com.twohearts.romantic.PoseState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ставит переносимого игрока на руки, а не на голову. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V",
            at = @At("HEAD"), cancellable = true)
    private void twohearts$carry(Entity passenger, Entity.MoveFunction move, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof Player carrier) || !(passenger instanceof Player)) return;
        PoseState pose = PoseState.get(self.level().isClientSide, carrier.getUUID());
        if (pose == null || pose.action().kind != Action.Kind.CARRY || !pose.partner().equals(passenger.getUUID())) return;

        boolean bridal = pose.action() == Action.CARRY_BRIDAL;
        Vec3 forward = Vec3.directionFromRotation(0, carrier.yBodyRot);
        double distance = bridal ? 0.55 : 0.45;
        double height = bridal ? 0.15 : 0.35;
        move.accept(passenger,
                carrier.getX() + forward.x * distance,
                carrier.getY() + height,
                carrier.getZ() + forward.z * distance);
        ci.cancel();
    }
}
