package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.combat.SafeDragonCharges;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonCharge;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityDragonCharge.class})
public abstract class DragonChargeMixin {
   public DragonChargeMixin() {
   }

   @Inject(
      method = {"onHit"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$safeImpact(HitResult hit, CallbackInfo ci) {
      EntityDragonCharge charge = (EntityDragonCharge)(Object)this;
      if (SafeDragonCharges.isSafe(charge)) {
         SafeDragonCharges.impact(charge, hit);
         ci.cancel();
      }

   }

   @Inject(
      method = {"canHitMob"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$noFriendlyCollision(Entity entity, CallbackInfoReturnable<Boolean> cir) {
      EntityDragonCharge charge = (EntityDragonCharge)(Object)this;
      if (SafeDragonCharges.isSafe(charge)) {
         boolean var10001;
         label16: {
            Entity var6 = charge.getOwner();
            if (var6 instanceof EntityDragonBase) {
               EntityDragonBase dragon = (EntityDragonBase)var6;
               if (entity instanceof LivingEntity) {
                  LivingEntity living = (LivingEntity)entity;
                  if (HumanoidTargetGoal.isEnemy(dragon, living)) {
                     var10001 = true;
                     break label16;
                  }
               }
            }

            var10001 = false;
         }

         cir.setReturnValue(var10001);
      }

   }

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$expire(CallbackInfo ci) {
      EntityDragonCharge charge = (EntityDragonCharge)(Object)this;
      SafeDragonCharges.age(charge);
      if (charge.isRemoved()) {
         ci.cancel();
      }

   }
}
