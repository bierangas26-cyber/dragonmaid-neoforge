package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.BuckthornLure;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({FireDragonEntity.class, IceDragonEntity.class, LightningDragonEntity.class})
abstract class BuckthornVariantAttackMixin {
   BuckthornVariantAttackMixin() {
   }

   @ModifyVariable(
      method = {"aiStep"},
      at = @At(
         value = "STORE",
         ordinal = 0
      ),
      ordinal = 0
   )
   private LivingEntity dragonmaid$leaveRoomForBaitApproach(LivingEntity target) {
      return BuckthornLure.approachOverridesAttack((DragonBaseEntity)(Object)this, target) ? null : target;
   }
}
