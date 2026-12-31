package com.example.dragonmaid.client;

import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import com.iafenvoy.iceandfire.item.armor.ItemDragonArmor;
import com.iafenvoy.iceandfire.data.DragonArmorMaterial;
import net.minecraft.world.item.ItemStack;

final class TailArmorLayer extends GeoRenderLayer<IceFemaleAnimatable> {
   private final IceFemaleRenderer parent;
   private final Map<GeoCube, GeoCube> shells = new WeakHashMap();

   TailArmorLayer(IceFemaleRenderer parent) {
      super(parent);
      this.parent = parent;
   }

   public void renderForBone(PoseStack pose, IceFemaleAnimatable animatable, GeoBone bone, RenderType renderType, MultiBufferSource buffers, VertexConsumer vertices, float partial, int light, int overlay) {
      int segment = TailArmorMesh.segment(bone.getName());
      EntityDragonBase dragon = (EntityDragonBase)this.parent.getCurrentEntity();
      if (segment >= 0 && !dragon.isInvisible() && dragon.dragonInventory != null && !bone.isHidden() && !bone.getCubes().isEmpty()) {
         ItemStack tailArmor = dragon.dragonInventory.getItem(4);
         if (tailArmor.getItem() instanceof ItemDragonArmor) {
            if (!this.parent.queueArmor(pose, bone, true)) {
               try {
                  this.drawArmor(pose, bone, buffers, light);
               } finally {
                  buffers.getBuffer(renderType);
               }

            }
         }
      }
   }

   void drawArmor(PoseStack pose, GeoBone bone, MultiBufferSource buffers, int light) {
      EntityDragonBase dragon = (EntityDragonBase)this.parent.getCurrentEntity();
      int segment = TailArmorMesh.segment(bone.getName());
      ItemStack stack = dragon.dragonInventory.getItem(4);
      ResourceLocation texture = DragonArmorMaterial.getArmorTexture(stack, EquipmentSlot.FEET);
      if (texture == null) return;
      ServiceDragonArmorItem.Style style = ServiceDragonArmorItem.styleOf(stack);
      if (style != null) {
         texture = ServiceDragonArmorTextures.dyedTexture(ServiceArmorResources.of(style).humanoidTailTexture(dragon), stack);
      }

      GeoCube shell = (GeoCube)this.shells.computeIfAbsent((GeoCube)bone.getCubes().get(0), (key) -> TailArmorMesh.bake(key, segment));
      pose.pushPose();

      try {
         this.parent.renderCube(pose, shell, buffers.getBuffer(RenderType.armorCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      } finally {
         pose.popPose();
      }

   }
}
