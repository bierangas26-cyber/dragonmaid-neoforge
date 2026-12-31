package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.BondRescueGoal;
import com.example.dragonmaid.data.DragonEvents;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Player.class})
public abstract class PlayerAbsorptionAlertMixin {
   @Unique
   private float dragonmaid$absorptionBeforeHit;

   public PlayerAbsorptionAlertMixin() {
   }

   @Inject(
      method = {"actuallyHurt"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$beforeHit(DamageSource source, float amount, CallbackInfo ci) {
      this.dragonmaid$absorptionBeforeHit = ((Player)(Object)this).getAbsorptionAmount();
   }

   @ModifyVariable(
      method = {"actuallyHurt"},
      ordinal = 1,
      at = @At(
   value = "INVOKE_ASSIGN",
   remap = false,
   target = "Lnet/minecraftforge/common/ForgeHooks;onLivingDamage(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F"
)
   )
   private float dragonmaid$absorbedHit(float damage, DamageSource source, float amount) {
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
