package com.twohearts.client;

import com.twohearts.romantic.PoseState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Позы рук, головы и корпуса. Переход от обычной позы плавный. */
public final class PoseAnimator {
    private static final float BLEND_TICKS = 8.0F;

    private PoseAnimator() {}

    public static void apply(HumanoidModel<?> model, Player player, float age) {
        PoseState pose = PoseState.CLIENT.get(player.getUUID());
        if (pose == null) return;
        float t = Mth.clamp((player.level().getGameTime() - pose.start() + age % 1.0F) / BLEND_TICKS, 0.0F, 1.0F);
        t = t * t * (3.0F - 2.0F * t);

        // +1, если партнёр слева от персонажа, -1 если справа.
        float side = 1.0F;
        Player partner = player.level().getPlayerByUUID(pose.partner());
        if (partner != null && partner != player) {
            float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
            double dot = (partner.getX() - player.getX()) * Mth.cos(yaw)
                    + (partner.getZ() - player.getZ()) * Mth.sin(yaw);
            side = dot >= 0 ? 1.0F : -1.0F;
        }
        float breath = Mth.sin(age * 0.12F) * 0.04F;

        switch (pose.action()) {
            case KISS -> {
                blend(model.body, 0.15F, 0, 0, t);
                blend(model.head, 0.25F, 0, pose.initiator() ? 0.2F : -0.2F, t);
                model.head.z = Mth.lerp(t, model.head.z, -2.5F);
                blend(model.rightArm, -0.5F, -0.3F, 0, t);
                blend(model.leftArm, -0.5F, 0.3F, 0, t);
            }
            case HUG, HUG_LONG -> {
                float squeeze = breath * 2.0F;
                blend(model.rightArm, -1.35F, -0.65F - squeeze, 0, t);
                blend(model.leftArm, -1.35F, 0.65F + squeeze, 0, t);
                blend(model.head, 0.15F, 0, pose.initiator() ? 0.3F : -0.3F, t);
            }
            case HUG_BACK -> {
                if (pose.initiator()) {
                    blend(model.rightArm, -1.15F, -0.7F - breath, 0, t);
                    blend(model.leftArm, -1.15F, 0.7F + breath, 0, t);
                    blend(model.head, 0.3F, 0, 0.3F, t);
                } else {
                    blend(model.rightArm, -0.9F, -0.55F, 0, t);
                    blend(model.leftArm, -0.9F, 0.55F, 0, t);
                    blend(model.head, -0.1F, model.head.yRot, -0.25F, t);
                }
            }
            case HOLD_HANDS -> {
                ModelPart arm = side > 0 ? model.leftArm : model.rightArm;
                blend(arm, arm.xRot * 0.2F, 0, -side * 0.45F, t);
            }
            case CARRY, CARRY_BRIDAL -> {
                if (pose.initiator()) {
                    blend(model.rightArm, -1.15F + breath, -0.2F, 0, t);
                    blend(model.leftArm, -1.15F + breath, 0.2F, 0, t);
                } else if (pose.action() == com.twohearts.romantic.Action.CARRY_BRIDAL) {
                    blend(model.rightLeg, -0.35F, 0, 0, t);
                    blend(model.leftLeg, -0.5F, 0, 0, t);
                    blend(model.rightArm, -0.9F, -0.5F, 0, t);
                    blend(model.leftArm, -0.4F, 0, 0, t);
                } else {
                    blend(model.rightArm, -0.6F, -0.25F, 0, t);
                    blend(model.leftArm, -0.6F, 0.25F, 0, t);
                }
            }
            case LEAN, SLEEP -> {
                boolean sleeping = pose.action() == com.twohearts.romantic.Action.SLEEP;
                // Инициатор склоняется к плечу, партнёр чуть наклоняет голову навстречу.
                if (pose.initiator()) {
                    blend(model.body, 0, 0, side * 0.14F, t);
                    blend(model.head, sleeping ? 0.35F + breath : 0.1F, 0, side * 0.55F, t);
                    model.head.x = Mth.lerp(t, model.head.x, side * 1.8F);
                } else {
                    blend(model.head, 0.05F, model.head.yRot, side * 0.15F, t);
                }
            }
            case TEA -> {
                // Кружка в правой руке периодически поднимается ко рту.
                float sip = Math.max(0.0F, Mth.sin(age * 0.11F + (pose.initiator() ? 0.0F : 1.2F)));
                blend(model.rightArm, -0.75F - sip * 0.85F, -0.15F - sip * 0.25F, 0, t);
                blend(model.head, -0.15F * sip, model.head.yRot, 0, t);
            }
            case WISH -> {
                blend(model.rightArm, -1.0F, -0.75F, 0, t);
                blend(model.leftArm, -1.0F, 0.75F, 0, t);
                blend(model.head, -0.4F, 0, 0, t);
            }
            default -> {}
        }
        // Внешний слой головы копируем сами; рукава и штаны PlayerModel скопирует после нас.
        model.hat.copyFrom(model.head);
    }

    private static void blend(ModelPart part, float x, float y, float z, float t) {
        part.xRot = Mth.lerp(t, part.xRot, x);
        part.yRot = Mth.lerp(t, part.yRot, y);
        part.zRot = Mth.lerp(t, part.zRot, z);
    }
}
