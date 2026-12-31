package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.NativeTailReach;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonAttacks.Ground;
import com.iafenvoy.iceandfire.entity.ai.DragonAIAttackMeleeGoal;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.example.dragonmaid.combat.DragonCombatAccessories;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(
   value = {DragonAIAttackMeleeGoal.class},
   remap = false
)
public abstract class DragonFrostyTailGoalMixin {
   @Shadow
   protected DragonBaseEntity dragon;

   @Inject(
      method = {"getAttackReachSqr"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void dragonmaid$nativeMeleeStartReach(LivingEntity target, CallbackInfoReturnable<Double> cir) {
      if (!DragonForms.isHumanoid(this.dragon)) {
         double multiplier = switch (this.dragon.groundAttack) {
            case TAIL_WHIP -> NativeTailReach.enhanced(this.dragon) ? 1.2 : 1.0;
            case BITE -> DragonCombatAccessories.clawRadius(this.dragon, 1.0);
            default -> 1.0;
         };
         if (multiplier != 1.0) {
         double original = (Double)cir.getReturnValue();
            double strikeRadius = NativeTailReach.baseStrikeRadius(this.dragon) * multiplier;
            double extended = Math.min(original * multiplier * multiplier, Math.max(original, strikeRadius * strikeRadius));
         cir.setReturnValue(extended);
      }
   }
}

   @ModifyConstant(
      method = {"tick"},
      constant = {@Constant(
         intValue = 20
      )},
      remap = false
   )
   private int dragonmaid$wildAttackInterval(int ticks) {
      return !DragonForms.isHumanoid(this.dragon) && DragonCombatAccessories.wild(this.dragon) ? 17 : ticks;
   }
}
