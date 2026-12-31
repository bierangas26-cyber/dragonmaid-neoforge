package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.CombatLists;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.combat.LivingSealCombat;
import com.example.dragonmaid.combat.NativeBreathAccessories;
import com.example.dragonmaid.combat.SafeDragonCharges;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonChargeEntity;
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

@Mixin({DragonChargeEntity.class})
public abstract class DragonChargeMixin {
   public DragonChargeMixin() {
   }

   @Shadow
   protected abstract void onHit(HitResult var1);

   @Redirect(
      method = {"tick"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/iafenvoy/iceandfire/entity/DragonChargeEntity;onHit(Lnet/minecraft/world/phys/HitResult;)V"
      )
   )
   private void dragonmaid$trackNativeChargeHit(DragonChargeEntity charge, HitResult hit) {
      if (!charge.level().isClientSide() && charge.getOwner() instanceof DragonBaseEntity dragon) {
         LivingSealCombat.hit(dragon, LivingSealCombat.shot(charge), () -> {
            this.onHit(hit);
            return true;
         });
      } else {
         this.onHit(hit);
      }
   }

   @Inject(
      method = {"onHit"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$safeImpact(HitResult hit, CallbackInfo ci) {
      DragonChargeEntity charge = (DragonChargeEntity)(Object)this;
      if (SafeDragonCharges.isSafe(charge)) {
         SafeDragonCharges.impact(charge, hit);
         ci.cancel();
      }
   }

   @ModifyArg(
      method = {"onHit"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"
      ),
      index = 1
   )
   private float dragonmaid$nativeChargeDamage(float amount) {
      return amount * NativeBreathAccessories.chargeMultiplier((DragonChargeEntity)(Object)this);
   }

   @Redirect(
      method = {"onHit"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/iafenvoy/iceandfire/entity/DragonChargeEntity;destroyArea(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;)V",
         remap = false
      )
   )
   private void dragonmaid$useChargeSnapshot(DragonChargeEntity charge, Level level, BlockPos pos, DragonBaseEntity dragon) {
      NativeBreathAccessories.withBlast(charge, dragon, () -> charge.destroyArea(level, pos, dragon));
   }

   @Inject(
      method = {"canHitMob"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$noFriendlyCollision(Entity entity, CallbackInfoReturnable<Boolean> cir) {
      DragonChargeEntity charge = (DragonChargeEntity)(Object)this;
      if (SafeDragonCharges.isSafe(charge)) {
         boolean var10001;
         label23: {
            if (charge.getOwner() instanceof DragonBaseEntity dragon && entity instanceof LivingEntity living && HumanoidTargetGoal.isEnemy(dragon, living)) {
               var10001 = true;
               break label23;
            }

            var10001 = false;
         }

         cir.setReturnValue(var10001);
      } else if (charge.getOwner() instanceof DragonBaseEntity dragon && entity instanceof LivingEntity living && CombatLists.protectedFrom(dragon, living)) {
         cir.setReturnValue(false);
      }
   }

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$expire(CallbackInfo ci) {
      DragonChargeEntity charge = (DragonChargeEntity)(Object)this;
      SafeDragonCharges.age(charge);
      if (charge.isRemoved()) {
         ci.cancel();
      }
   }
}
