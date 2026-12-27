package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.StarterCompanionScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityRenderer.class})
public abstract class StarterPreviewNameMixin {
   public StarterPreviewNameMixin() {
   }

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$skipPreviewNameTag(Entity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, CallbackInfo ci) {
      if (StarterCompanionScreen.isPreview(entity)) {
         ci.cancel();
      }

   }
}
