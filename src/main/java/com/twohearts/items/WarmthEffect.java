package com.twohearts.items;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** «Тепло рядом»: полсердца каждые 5 секунд и защита от замерзания. */
public class WarmthEffect extends MobEffect {
    public WarmthEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFF8FB1);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.setTicksFrozen(0);
        if (entity.tickCount % 100 < 20 && entity.getHealth() < entity.getMaxHealth()) {
            entity.heal(1.0F);
        }
        return true;
    }
}
