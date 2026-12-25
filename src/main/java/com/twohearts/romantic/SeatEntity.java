package com.twohearts.romantic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Невидимое «сиденье». Не сохраняется в мир и исчезает, когда с него встали. */
public class SeatEntity extends Entity {
    /** Где игрок стоял до того, как сел: туда и вернём, чтобы он не застрял в блоке. */
    private Vec3 standUpAt;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public void setStandUpAt(Vec3 pos) {
        this.standUpAt = pos;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 5 && getPassengers().isEmpty()) {
            discard();
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return standUpAt != null ? standUpAt : super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
