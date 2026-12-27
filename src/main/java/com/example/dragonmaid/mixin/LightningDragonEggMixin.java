package com.example.dragonmaid.mixin;

import com.example.dragonmaid.egg.LightningEggHatching;
import net.minecraft.world.level.Level;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.EntityDragonEgg;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityDragonEgg.class})
abstract class LightningDragonEggMixin {
   @Unique
   private int dragonmaid$hatchingSignal = -1;

   LightningDragonEggMixin() {
   }

   @Inject(
      method = {"updateEggCondition"},
      remap = false,
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z",
   ordinal = 1,
   remap = true
)}
   )
   private void dragonmaid$beforeLightningHatchClear(CallbackInfo ci) {
      EntityDragonEgg egg = (EntityDragonEgg)(Object)this;
      if (egg.getEggType().dragonType() == DragonType.LIGHTNING) {
         this.dragonmaid$hatchingSignal = LightningEggHatching.signal(egg.level(), egg.blockPosition());
      }

   }

   @ModifyArg(
      method = {"updateEggCondition"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;setGender(Z)V",
   remap = false
),
      index = 0
   )
   private boolean dragonmaid$lightningHatchingGender(boolean vanillaRandom) {
      int signal = this.dragonmaid$hatchingSignal;
      this.dragonmaid$hatchingSignal = -1;
      return signal > 0 ? signal < 8 : vanillaRandom;
   }
}
