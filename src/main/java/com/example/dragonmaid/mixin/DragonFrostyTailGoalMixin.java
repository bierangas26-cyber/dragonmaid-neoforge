package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.example.dragonmaid.combat.NativeTailReach;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.ai.DragonAIAttackMelee;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {DragonAIAttackMelee.class},
   remap = false
)
public abstract class DragonFrostyTailGoalMixin {
   @Shadow
   protected EntityDragonBase dragon;

   public DragonFrostyTailGoalMixin() {
   }

   @Inject(
      method = {"getAttackReachSqr"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void dragonmaid$nativeMeleeStartReach(LivingEntity target, CallbackInfoReturnable<Double> cir) {
      if (!DragonForms.isHumanoid(this.dragon)) {
         double var10000;
         switch (this.dragon.groundAttack) {
            case TAIL_WHIP:
               var10000 = NativeTailReach.enhanced(this.dragon) ? 1.2D : 1.0D;
               break;
            case BITE:
               var10000 = DragonCombatAccessories.clawRadius(this.dragon, 1.0D);
               break;
            default:
               var10000 = 1.0D;
         }

         double multiplier = var10000;
         if (multiplier != 1.0D) {
            double original = cir.getReturnValue();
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
      remap = true
   )
   private int dragonmaid$wildAttackInterval(int ticks) {
      return !DragonForms.isHumanoid(this.dragon) && DragonCombatAccessories.wild(this.dragon) ? 17 : ticks;
   }
}
