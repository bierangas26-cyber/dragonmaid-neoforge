package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.DragonArmorOrnaments;
import com.example.dragonmaid.client.ServiceDragonArmorTextures;
import com.iafenvoy.uranus.client.model.AdvancedEntityModel;
import com.iafenvoy.iceandfire.render.entity.layer.LayerDragonArmor;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LayerDragonArmor.class})
public abstract class ServiceDragonArmorMixin extends RenderLayer<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> {
   protected ServiceDragonArmorMixin(RenderLayerParent<EntityDragonBase, AdvancedEntityModel<EntityDragonBase>> parent) {
      super(parent);
   }

   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILcom/iafenvoy/iceandfire/entity/EntityDragonBase;FFFFFF)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void dragonmaid$serviceArmor(PoseStack pose, MultiBufferSource buffers, int light, EntityDragonBase dragon, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo callback) {
      if (ServiceDragonArmorTextures.hasCustomArmor(dragon)) {
         ResourceLocation texture = ServiceDragonArmorTextures.texture(dragon);
         ((AdvancedEntityModel)this.getParentModel()).renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
         DragonArmorOrnaments.render(dragon, (AdvancedEntityModel)this.getParentModel(), pose, buffers, light);
         callback.cancel();
      }
   }
}
