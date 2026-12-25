package com.twohearts.romantic;

import com.twohearts.TwoHearts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Посадка игроков на невидимые сиденья. */
public final class Seats {
    private Seats() {}

    /** Сажает игрока так, чтобы поверхность сиденья была в точке surface. */
    public static boolean sit(ServerPlayer player, Vec3 surface, float yaw) {
        ServerLevel level = player.serverLevel();
        SeatEntity seat = new SeatEntity(TwoHearts.SEAT, level);
        seat.moveTo(surface.x, surface.y, surface.z, yaw, 0.0F);
        seat.setStandUpAt(player.position());
        if (!level.addFreshEntity(seat)) return false;
        player.connection.teleport(surface.x, surface.y, surface.z, yaw, player.getXRot());
        if (!player.startRiding(seat, true)) {
            seat.discard();
            return false;
        }
        return true;
    }

    /** Свободное место с опорой слева или справа от уже сидящего; null, если такого нет. */
    public static Vec3 beside(ServerLevel level, Vec3 surface, float yaw, double distance) {
        double rad = Math.toRadians(yaw);
        Vec3 left = new Vec3(Math.cos(rad), 0, Math.sin(rad));
        for (int side : new int[] {1, -1}) {
            Vec3 spot = surface.add(left.scale(side * distance));
            BlockPos below = BlockPos.containing(spot.x, spot.y - 0.05, spot.z);
            BlockState support = level.getBlockState(below);
            boolean supported = !support.getCollisionShape(level, below).isEmpty();
            AABB upperBody = new AABB(spot.x - 0.25, spot.y + 0.55, spot.z - 0.25,
                    spot.x + 0.25, spot.y + 1.5, spot.z + 0.25);
            if (supported && level.noCollision(upperBody)) return spot;
        }
        return null;
    }
}
