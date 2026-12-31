package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.combat.HumanoidMeleeMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"fuzs.forgeconfigscreens.client.gui.screens.EditEnumScreen"},
   remap = false
)
public abstract class ForgeConfigMeleeChoicesMixin {
   @Shadow
   @Final
   @Mutable
   private Enum<?>[] allValues;

   public ForgeConfigMeleeChoicesMixin() {
   }

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void dragonmaid$availableModes(CallbackInfo ci) {
      if (this.allValues instanceof HumanoidMeleeMode[]) {
         this.allValues = HumanoidMeleeMode.selectableValues(false);
      }
   }
}
