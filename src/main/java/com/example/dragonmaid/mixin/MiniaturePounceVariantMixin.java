package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.combat.MiniatureMelee;
import com.example.dragonmaid.combat.MiniaturePounce;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityFireDragon.class, EntityIceDragon.class, EntityLightningDragon.class})
abstract class MiniaturePounceVariantMixin {
   MiniaturePounceVariantMixin() {
   }

   @Inject(
      method = {"aiStep"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$capNativeTackleAcceleration(CallbackInfo ci) {
      MiniaturePounce.limitSpeed((EntityDragonBase)(Object)this);
   }

   @Inject(
      method = {"doHurtTarget"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$doNotBiteDuringTackle(Entity target, CallbackInfoReturnable<Boolean> cir) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (MiniaturePounce.isPouncing(dragon) || MiniatureForm.hasDragonEffect(dragon) && !MiniatureMelee.inReach(dragon, target)) {
         cir.setReturnValue(false);
      }

   }

   @Redirect(
      method = {"aiStep"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/phys/AABB;intersects(Lnet/minecraft/world/phys/AABB;)Z"
)
   )
   private boolean dragonmaid$letNativeLogicResolveContact(AABB bounds, AABB target) {
      return !MiniaturePounce.isPouncing((EntityDragonBase)(Object)this) && bounds.intersects(target);
   }
}
