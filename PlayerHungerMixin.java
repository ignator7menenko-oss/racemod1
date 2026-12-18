package com.racemod.mixin;

import com.racemod.RaceLogic;
import com.racemod.Races;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Player.class)
public abstract class PlayerHungerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float racemod$hunger(float amount) {
        if ((Object) this instanceof ServerPlayer player) {
            return amount * (1 + RaceLogic.value(player, Races.Stat.HUNGER) / 100.0F);
        }
        return amount;
    }
}
