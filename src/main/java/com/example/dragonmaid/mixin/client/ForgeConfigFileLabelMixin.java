package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.config.DragonMaidClientConfig;
import com.example.dragonmaid.config.GlobalBalanceConfig;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.config.ModConfig;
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
   targets = {"fuzs.forgeconfigscreens.client.gui.components.ConfigSelectionList$ConfigListEntry"},
   remap = false
)
public abstract class ForgeConfigFileLabelMixin {
   @Shadow
   @Final
   private ModConfig config;
   @Shadow
   @Final
   @Mutable
   private Component nameComponent;
   @Shadow
   @Final
   @Mutable
   private Component typeComponent;

   public ForgeConfigFileLabelMixin() {
   }

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void dragonmaid$translatedFile(CallbackInfo ci) {
      if (this.config.getSpec() == GlobalBalanceConfig.GAMEPLAY || this.config.getSpec() == GlobalBalanceConfig.RECALL) {
         this.nameComponent = Component.translatable(
            this.config.getSpec() == GlobalBalanceConfig.GAMEPLAY ? "config.dragonmaid.file.gameplay" : "config.dragonmaid.file.recall"
         );
         this.typeComponent = Component.translatable("config.dragonmaid.scope.global");
      } else if (GlobalBalanceConfig.worldOverride(this.config)) {
         this.nameComponent = Component.translatable(
            this.config.getSpec() == GlobalBalanceConfig.WORLD_GAMEPLAY ? "config.dragonmaid.file.worldGameplay" : "config.dragonmaid.file.worldRecall"
         );
         this.typeComponent = Component.translatable("config.dragonmaid.scope.world");
      } else if (this.config.getSpec() == DragonMaidClientConfig.SPEC) {
         this.nameComponent = Component.translatable("config.dragonmaid.file.client");
         this.typeComponent = Component.translatable("config.dragonmaid.scope.client");
      }
   }
}
