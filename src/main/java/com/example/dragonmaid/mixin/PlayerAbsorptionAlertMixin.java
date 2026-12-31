package com.example.dragonmaid.mixin;

import net.minecraft.server.level.ServerLevel;
import com.example.dragonmaid.data.DragonEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.example.dragonmaid.combat.BondRescueGoal;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

@Mixin({Player.class})
public abstract class PlayerAbsorptionAlertMixin {
   @Unique
   private float dragonmaid$absorptionBeforeHit;

   @Inject(
      method = {"actuallyHurt"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$beforeHit(ServerLevel level, DamageSource source, float amount, CallbackInfo ci) {
      this.dragonmaid$absorptionBeforeHit = ((Player)(Object)this).getAbsorptionAmount();
   }

   @Redirect(
      method = {"actuallyHurt"},
      slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setAbsorptionAmount(F)V")),
      at = @At(value = "INVOKE", ordinal = 0,
         target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;getNewDamage()F")
   )
   private float dragonmaid$absorbedHit(DamageContainer container, ServerLevel level, DamageSource source, float amount) {
      float damage = container.getNewDamage();
      if ((Object)this instanceof ServerPlayer player) {
         if (amount > 0.0F && player.getAbsorptionAmount() < this.dragonmaid$absorptionBeforeHit) {
            DragonEvents.recordOwnerDamage(player, source);
         }

         return BondRescueGoal.protect(player, source, this.dragonmaid$absorptionBeforeHit, damage);
      } else {
         return damage;
      }
   }
}
