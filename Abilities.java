package com.racemod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Фаербол, паутина и рывок. */
public final class Abilities {
    private static final Map<String, Integer> READY_AT = new HashMap<>();

    private static boolean ready(ServerPlayer p, String ability, Races.Stat cooldown) {
        int now = ((ServerLevel) p.level()).getServer().getTickCount();
        String key = p.getStringUUID() + ability;
        int left = READY_AT.getOrDefault(key, 0) - now;
        // left больше минуты бывает только после перезахода в другой мир
        if (left > 0 && left < 1200) {
            RaceLogic.message(p, "Перезарядка: " + (left / 20 + 1) + " с", true);
            return false;
        }
        READY_AT.put(key, now + RaceLogic.value(p, cooldown) * 20);
        return true;
    }

    public static void fireball(ServerPlayer p) {
        if (p.isSpectator() || !RaceLogic.data(p).race.equals("mage")) return;
        if (!ready(p, "fire", Races.Stat.FIRE_CD)) return;
        ServerLevel level = (ServerLevel) p.level();
        Vec3 look = p.getLookAngle();
        RaceFireball ball = new RaceFireball(level, p, look);
        ball.setPos(p.getX() + look.x * 1.5, p.getEyeY() + look.y * 1.5 - 0.5, p.getZ() + look.z * 1.5);
        level.addFreshEntity(ball);
        level.playSound(null, p.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    public static void web(ServerPlayer p) {
        if (p.isSpectator() || !RaceLogic.data(p).race.equals("spider")) return;
        if (!ready(p, "web", Races.Stat.WEB_CD)) return;
        ServerLevel level = (ServerLevel) p.level();
        Vec3 from = p.getEyePosition();
        Vec3 to = from.add(p.getLookAngle().scale(20));
        LivingEntity target = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().expandTowards(to.subtract(from)).inflate(1.0))) {
            if (e == p || !e.isAlive() || !p.hasLineOfSight(e)) continue;
            var hit = e.getBoundingBox().inflate(0.3).clip(from, to);
            if (hit.isPresent() && from.distanceToSqr(hit.get()) < best) {
                best = from.distanceToSqr(hit.get());
                target = e;
            }
        }
        if (target == null) {
            RaceLogic.message(p, "Паутина мимо", true);
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 3), p);
        level.sendParticles(ParticleTypes.ITEM_COBWEB, target.getX(), target.getY() + 1, target.getZ(),
                30, 0.4, 0.6, 0.4, 0.02);
        level.playSound(null, target.blockPosition(), SoundEvents.SPIDER_AMBIENT, SoundSource.PLAYERS, 1.0F, 1.5F);
    }

    public static void dash(ServerPlayer p) {
        if (p.isSpectator() || !RaceLogic.data(p).race.equals("spider")) return;
        if (!ready(p, "dash", Races.Stat.DASH_CD)) return;
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 1.5, look.y * 0.8 + 0.4, look.z * 1.5);
        p.hurtMarked = true;
    }
}
