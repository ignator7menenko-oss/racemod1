package com.racemod;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Фаербол гаста, который не ломает блоки. */
public class RaceFireball extends LargeFireball {
    public RaceFireball(Level level, LivingEntity owner, Vec3 direction) {
        super(level, owner, direction, 1);
    }

    @Override
    protected void onHit(HitResult result) {
        if (level().isClientSide()) return;
        if (result instanceof EntityHitResult hit) onHitEntity(hit);
        level().explode(this, getX(), getY(), getZ(), 1.5F, false, Level.ExplosionInteraction.NONE);
        discard();
    }
}
