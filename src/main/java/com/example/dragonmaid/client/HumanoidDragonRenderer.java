package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.HumanoidRoar;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.HumanoidWater;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

public final class HumanoidDragonRenderer extends LivingEntityRenderer<EntityDragonBase, HumanoidModel<EntityDragonBase>> {
   private Matrix4f mouthRenderInverse;
   private static final ResourceLocation PLACEHOLDER = new ResourceLocation("minecraft", "textures/entity/player/wide/steve.png");
   private static final ResourceLocation FEMALE = new ResourceLocation("minecraft", "textures/entity/player/slim/alex.png");

   public HumanoidDragonRenderer(EntityRendererProvider.Context context, boolean slim) {
      super(context, createPoseModel(context, slim), 0.4F);
      this.addLayer(new HumanoidDragonRenderer.DragonArmorLayer(this, context));
      this.addLayer(new HumanoidBannerLayer(this, context));
      this.addLayer(new RenderLayer<EntityDragonBase, HumanoidModel<EntityDragonBase>>(this) {
         public void render(PoseStack pose, MultiBufferSource buffers, int light, EntityDragonBase dragon, float limb, float amount, float partial, float age, float yaw, float pitch) {
            if (HumanoidDragonRenderer.this.mouthRenderInverse != null) {
               pose.pushPose();
               ((HumanoidModel)this.getParentModel()).head.translateAndRotate(pose);
               ClientMouthEffects.capture(dragon, HumanoidDragonRenderer.this.mouthRenderInverse, pose, 0.0F, -0.09375F, -0.253125F, partial);
               pose.popPose();
               HumanoidDragonRenderer.this.mouthRenderInverse = null;
            }
         }
      });
   }

   public void render(EntityDragonBase dragon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      this.mouthRenderInverse = ClientMouthEffects.begin(dragon, pose);

      try {
         super.render(dragon, yaw, partial, pose, buffers, light);
      } finally {
         this.mouthRenderInverse = null;
      }

   }

   static HumanoidModel<EntityDragonBase> createPoseModel(EntityRendererProvider.Context context, boolean slim) {
      return createPoseModel(context, slim, true);
   }

   static HumanoidModel<EntityDragonBase> createPoseModel(EntityRendererProvider.Context context, boolean slim, final boolean commandSitting) {
      return new HumanoidModel<EntityDragonBase>(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER)) {
         public void setupAnim(EntityDragonBase dragon, float limb, float amount, float age, float yaw, float pitch) {
            if (dragon.isModelDead()) {
               this.riding = false;
               this.crouching = false;
               this.attackTime = 0.0F;
               this.swimAmount = 0.0F;
               super.setupAnim(dragon, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
               this.head.xRot = this.head.yRot = this.head.zRot = 0.0F;
               this.rightArm.xRot = this.rightArm.yRot = this.rightArm.zRot = 0.0F;
               this.leftArm.xRot = this.leftArm.yRot = this.leftArm.zRot = 0.0F;
               this.rightLeg.xRot = this.rightLeg.yRot = this.rightLeg.zRot = 0.0F;
               this.leftLeg.xRot = this.leftLeg.yRot = this.leftLeg.zRot = 0.0F;
               this.body.yScale = HumanoidLife.isInjured(dragon) ? 1.0F + 0.008F * Mth.sin(age * 0.1F) : 1.0F;
               this.hat.copyFrom(this.head);
            } else {
               this.body.yScale = 1.0F;
               this.riding = dragon.isPassenger() || commandSitting && DragonForms.isSeated(dragon);
               this.crouching = !this.riding && dragon.getPose() == Pose.CROUCHING;
               super.setupAnim(dragon, limb, amount, age, yaw, pitch);
               if (!HumanoidWater.submerged(dragon)) {
                  int action = DragonForms.state(dragon).dragonmaid$getAction();
                  if (action == 1) {
                     this.rightArm.xRot = -1.5F;
                     this.leftArm.xRot = -0.4F;
                  }

                  if (action == 2) {
                     this.rightArm.xRot = -1.2F;
                     this.leftArm.xRot = -1.2F;
                  }

                  if (action == 3) {
                     this.rightArm.xRot = -0.65F;
                     this.leftArm.xRot = -0.65F;
                  }

                  if (action == 4) {
                     this.rightArm.xRot = -0.35F;
                     this.leftArm.xRot = -0.35F;
                  }

                  if (action == 5 || HumanoidRoar.isRoaring(dragon)) {
                     this.head.xRot = -0.4F;
                     this.rightArm.xRot = -0.75F;
                     this.leftArm.xRot = -0.75F;
                     this.rightArm.zRot = 0.35F;
                     this.leftArm.zRot = -0.35F;
                  }

                  this.hat.copyFrom(this.head);
               }
            }
         }
      };
   }

   public ResourceLocation getTextureLocation(EntityDragonBase dragon) {
      return dragon.isMale() ? PLACEHOLDER : FEMALE;
   }

   protected void scale(EntityDragonBase dragon, PoseStack pose, float partial) {
      float scale = DragonForms.modelScale(dragon);
      pose.scale(scale, scale, scale);
   }

   protected void setupRotations(EntityDragonBase dragon, PoseStack pose, float age, float yaw, float partial) {
      super.setupRotations(dragon, pose, age, yaw, partial);
      float rest = dragon.isModelDead() ? 1.0F : Mth.clamp(Mth.lerp(partial, dragon.prevAnimationProgresses[1], dragon.sleepProgress) / 20.0F, 0.0F, 1.0F);
      if (DragonForms.isSeated(dragon)) {
         pose.translate(0.0F, -0.52F * DragonForms.modelScale(dragon) * (1.0F - rest), 0.0F);
      }

      if (rest > 0.0F) {
         pose.translate(0.0F, 0.25F * rest, 0.0F);
         pose.mulPose(Axis.ZP.rotationDegrees(90.0F * rest));
      }

   }

   private static final class DragonArmorLayer extends RenderLayer<EntityDragonBase, HumanoidModel<EntityDragonBase>> {
      private final HumanoidModel<EntityDragonBase> armor;
      private final Map<NativeMetalArmor, HumanoidDragonRenderer.DragonArmorLayer.NativeModels> nativeArmor = new EnumMap(NativeMetalArmor.class);

      DragonArmorLayer(HumanoidDragonRenderer parent, EntityRendererProvider.Context context) {
         super(parent);
         this.armor = new HumanoidModel(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
      }

      public void render(PoseStack pose, MultiBufferSource buffer, int light, EntityDragonBase dragon, float limb, float amount, float partial, float age, float yaw, float pitch) {
         if (!dragon.isInvisible()) {
            for(int slot = 1; slot <= 4; ++slot) {
               ItemStack stack = dragon.dragonInventory.getItem(slot);
               if (!stack.isEmpty()) {
                  NativeMetalArmor metal = NativeMetalArmor.of(stack);
                  if (metal != null) {
                     HumanoidDragonRenderer.DragonArmorLayer.NativeModels models = (HumanoidDragonRenderer.DragonArmorLayer.NativeModels)this.nativeArmor.computeIfAbsent(metal, (keyx) -> new HumanoidDragonRenderer.DragonArmorLayer.NativeModels(keyx.model(true), keyx.model(false)));
                     HumanoidModel<EntityDragonBase> nativeModel = slot != 1 && slot != 4 ? models.outer() : models.inner();
                     ((HumanoidModel)this.getParentModel()).copyPropertiesTo(nativeModel);
                     nativeModel.setAllVisible(false);
                     switch (slot) {
                        case 1:
                           nativeModel.head.visible = true;
                           nativeModel.hat.visible = true;
                           break;
                        case 2:
                           nativeModel.leftArm.visible = true;
                           nativeModel.rightArm.visible = true;
                           break;
                        case 3:
                           nativeModel.body.visible = true;
                           break;
                        case 4:
                           nativeModel.leftLeg.visible = true;
                           nativeModel.rightLeg.visible = true;
                     }

                     nativeModel.renderToBuffer(pose, buffer.getBuffer(RenderType.armorCutoutNoCull(metal.texture(slot))), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                  } else {
                     ((HumanoidModel)this.getParentModel()).copyPropertiesTo(this.armor);
                     this.armor.setAllVisible(false);
                     switch (slot) {
                        case 1:
                           this.armor.head.visible = true;
                           break;
                        case 2:
                           this.armor.leftArm.visible = true;
                           this.armor.rightArm.visible = true;
                           break;
                        case 3:
                           this.armor.body.visible = true;
                           break;
                        case 4:
                           this.armor.leftLeg.visible = true;
                           this.armor.rightLeg.visible = true;
                     }

                     ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
                     String name = key == null ? "" : key.getPath();
                     String material = name.contains("gold") ? "gold" : (name.contains("diamond") ? "diamond" : (name.contains("dragonsteel") ? "netherite" : "iron"));
                     float r = 1.0F;
                     float g = 1.0F;
                     float b = 1.0F;
                     if (name.contains("fire")) {
                        g = 0.55F;
                        b = 0.4F;
                     } else if (name.contains("ice")) {
                        r = 0.55F;
                        g = 0.8F;
                     } else if (name.contains("lightning")) {
                        g = 0.6F;
                     }

                     VertexConsumer vertices = buffer.getBuffer(RenderType.armorCutoutNoCull(new ResourceLocation("minecraft", "textures/models/armor/" + material + "_layer_1.png")));
                     this.armor.renderToBuffer(pose, vertices, light, OverlayTexture.NO_OVERLAY, r, g, b, 1.0F);
                  }
               }
            }

         }
      }

      private static record NativeModels(HumanoidModel<EntityDragonBase> inner, HumanoidModel<EntityDragonBase> outer) {
      }
   }
}
