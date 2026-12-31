package com.example.dragonmaid.mixin;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({OwnerHurtByTargetGoal.class})
abstract class DragonOwnerHurtGoalMixin {
   @Shadow
   @Final
   private TamableAnimal tameAnimal;

   DragonOwnerHurtGoalMixin() {
   }

   @Inject(
      method = {"canUse"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$respectSleepingAffinity(CallbackInfoReturnable<Boolean> cir) {
      if (this.tameAnimal instanceof DragonBaseEntity dragon && DragonForms.state(dragon).dragonmaid$ignoreOwnerHurtMemory(dragon.getOwner())) {
         cir.setReturnValue(false);
      }
   }
}
