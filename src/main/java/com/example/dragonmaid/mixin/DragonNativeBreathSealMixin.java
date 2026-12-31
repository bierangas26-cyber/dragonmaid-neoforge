package com.example.dragonmaid.mixin;

import com.example.dragonmaid.combat.LivingSealCombat;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {IafDragonDestructionManager.class},
   remap = false
)
public abstract class DragonNativeBreathSealMixin {
   public DragonNativeBreathSealMixin() {
   }

   @Inject(
      method = {"destroyAreaBreath"},
      at = {@At("HEAD")}
   )
   private static void dragonmaid$spendBreathImprint(Level level, BlockPos point, DragonBaseEntity dragon, CallbackInfo ci) {
      if (!level.isClientSide() && dragon.isBreathingFire()) {
         LivingSealCombat.sustainedBreath(dragon);
      }
   }
}
