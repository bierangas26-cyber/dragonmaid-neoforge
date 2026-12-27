package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.MiniatureForm;
import net.minecraft.world.level.Level;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonAttacks;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonAttacks.Ground;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityDragonBase.class})
abstract class MiniatureMeleeSelectionMixin {
   MiniatureMeleeSelectionMixin() {
   }

   @Inject(
      method = {"randomizeAttacks"},
      remap = false,
      at = {@At("RETURN")}
   )
   private void dragonmaid$preferWingsOnGround(CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (dragon.onGround() && !((Level)dragon.level()).isClientSide && MiniatureForm.isMatureMini(dragon) && !dragon.isPassenger() && !dragon.isFlying() && !dragon.isHovering() && dragon.getControllingPassenger() == null) {
         IafDragonAttacks.Ground choice = dragon.groundAttack;
         if (choice == Ground.FIRE || (choice == Ground.TAIL_WHIP || choice == Ground.SHAKE_PREY) && dragon.getRandom().nextBoolean()) {
            dragon.groundAttack = Ground.WING_BLAST;
         }

      }
   }
}
