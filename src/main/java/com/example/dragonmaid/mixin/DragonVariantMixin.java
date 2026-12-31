package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.example.dragonmaid.combat.NativeTailReach;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonAttacks.Ground;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityFireDragon.class, EntityIceDragon.class, EntityLightningDragon.class})
public abstract class DragonVariantMixin {
   public DragonVariantMixin() {
   }

   @Inject(
      method = {"aiStep"},
      at = {@At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;aiStep()V",
   shift = Shift.AFTER
)},
      cancellable = true
   )
   private void dragonmaid$smallBody(CallbackInfo ci) {
      if (DragonForms.isHumanoid((Entity)(Object)this)) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"doHurtTarget"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$customMelee(Entity target, CallbackInfoReturnable<Boolean> cir) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (DragonForms.isHumanoid(dragon)) {
         cir.setReturnValue(false);
      } else {
         if (dragon.groundAttack == Ground.FIRE && dragon.onGround() && dragon.getControllingPassenger() == null && DragonCombatAccessories.wild(dragon) && (double)dragon.distanceTo(target) < NativeTailReach.baseStrikeRadius(dragon) && dragon.hasLineOfSight(target)) {
            dragon.groundAttack = Ground.BITE;
            dragon.usingGroundAttack = true;
         }

      }
   }

   @Inject(
      method = {"stimulateFire"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$noTerrainBreath(double x, double y, double z, int sync, CallbackInfo ci) {
      if (DragonForms.isHumanoid((Entity)(Object)this)) {
         ci.cancel();
      }

   }
}
