package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// CE selects sleeping and skeletal textures in DragonColor, before rendering.
@Mixin(value = DragonColor.class, remap = false)
abstract class DragonInjuryTextureMixin {
   @Inject(method = "getTextureByEntity", at = @At("HEAD"), cancellable = true)
   private void dragonmaid$injurySkin(EntityDragonBase dragon, CallbackInfoReturnable<ResourceLocation> cir) {
      if (dragon.getDeathStage() == 0 && dragon.getDragonStage() == 1 && HumanoidLife.isInjured(dragon)) {
         cir.setReturnValue(((DragonColor)(Object)this).getSleepTexture(1));
      }
   }
}
