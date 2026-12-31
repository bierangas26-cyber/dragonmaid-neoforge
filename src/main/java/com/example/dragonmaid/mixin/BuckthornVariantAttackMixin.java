package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.BuckthornLure;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({EntityFireDragon.class, EntityIceDragon.class, EntityLightningDragon.class})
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
      return BuckthornLure.approachOverridesAttack((EntityDragonBase)(Object)this, target) ? null : target;
   }
}
