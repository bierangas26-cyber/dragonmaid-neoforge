package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.CombatLists;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.combat.LivingSealCombat;
import com.example.dragonmaid.combat.NativeBreathAccessories;
import com.example.dragonmaid.combat.SafeDragonCharges;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityDragonCharge;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityDragonCharge.class})
public abstract class DragonChargeMixin {
   public DragonChargeMixin() {
   }

   @Shadow
   protected abstract void onHit(HitResult var1);

   @Redirect(
      method = {"tick"},
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonCharge;onHit(Lnet/minecraft/world/phys/HitResult;)V"
)
   )
   private void dragonmaid$trackNativeChargeHit(EntityDragonCharge charge, HitResult hit) {
      if (!charge.level().isClientSide) {
         Entity var4 = charge.getOwner();
         if (var4 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var4;
            LivingSealCombat.hit(dragon, LivingSealCombat.shot(charge), () -> {
               this.onHit(hit);
               return true;
            });
            return;
         }
      }

      this.onHit(hit);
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

   @ModifyArg(
      method = {"onHit"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"
),
      index = 1
   )
   private float dragonmaid$nativeChargeDamage(float amount) {
      return amount * NativeBreathAccessories.chargeMultiplier((EntityDragonCharge)(Object)this);
   }

   @Redirect(
      method = {"onHit"},
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonCharge;destroyArea(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;)V",
   remap = false
)
   )
   private void dragonmaid$useChargeSnapshot(EntityDragonCharge charge, Level level, BlockPos pos, EntityDragonBase dragon) {
      NativeBreathAccessories.withBlast(charge, dragon, () -> charge.destroyArea(level, pos, dragon));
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
         label23: {
            Entity var8 = charge.getOwner();
            if (var8 instanceof EntityDragonBase) {
               EntityDragonBase dragon = (EntityDragonBase)var8;
               if (entity instanceof LivingEntity) {
                  LivingEntity living = (LivingEntity)entity;
                  if (HumanoidTargetGoal.isEnemy(dragon, living)) {
                     var10001 = true;
                     break label23;
                  }
               }
            }

            var10001 = false;
         }

         cir.setReturnValue(var10001);
      } else {
         Entity var9 = charge.getOwner();
         if (var9 instanceof EntityDragonBase) {
            EntityDragonBase dragon = (EntityDragonBase)var9;
            if (entity instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)entity;
               if (CombatLists.protectedFrom(dragon, living)) {
                  cir.setReturnValue(false);
               }
            }
         }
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
