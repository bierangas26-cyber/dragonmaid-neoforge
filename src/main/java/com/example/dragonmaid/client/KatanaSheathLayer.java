package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.item.DragonBloodBladeItem;
import com.example.dragonmaid.item.DragonsteelBladeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

final class KatanaSheathLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static final ResourceLocation DRAGONBONE_KATANA = new ResourceLocation("dragonmaid", "dragonbone_katana");
   static final float THIRD_PERSON_SCALE = 1.0625F;

   static KatanaSheathLayer.Style style(ItemStack weapon) {
      ResourceLocation id = ForgeRegistries.ITEMS.getKey(weapon.getItem());
      if (weapon.getItem() instanceof DragonsteelBladeItem && id != null && "dragonmaid".equals(id.getNamespace())) {
         KatanaSheathLayer.Style var10000;
         switch (id.getPath()) {
            case "dragonsteel_fire_katana":
               var10000 = KatanaSheathLayer.Style.DRAGONSTEEL_FIRE;
               break;
            case "dragonsteel_ice_katana":
               var10000 = KatanaSheathLayer.Style.DRAGONSTEEL_ICE;
               break;
            case "dragonsteel_lightning_katana":
               var10000 = KatanaSheathLayer.Style.DRAGONSTEEL_LIGHTNING;
               break;
            default:
               var10000 = KatanaSheathLayer.Style.STANDARD;
         }

         return var10000;
      } else {
         return !(weapon.getItem() instanceof DragonBloodBladeItem) && !DRAGONBONE_KATANA.equals(id) ? KatanaSheathLayer.Style.STANDARD : KatanaSheathLayer.Style.DRAGONBONE;
      }
   }

   static float gripOffset(ItemStack weapon) {
      return style(weapon).gripOffset;
   }

   KatanaSheathLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
      super(parent);
   }

   public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
      if (!player.isInvisible()) {
         ItemStack weapon = player.getMainHandItem();
         boolean mainHand = SpecialWeapons.isKatana(weapon);
         if (!mainHand) {
            weapon = player.getOffhandItem();
            if (!SpecialWeapons.isKatana(weapon)) {
               return;
            }
         }

         boolean rightHip = mainHand && player.getMainArm() == HumanoidArm.LEFT;
         pose.pushPose();

         try {
            mountOnPlayer(pose, (PlayerModel)this.getParentModel(), rightHip, PlayerKatanaGrip.sheathTilt((PlayerModel)this.getParentModel(), player));
            renderModel(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(player, 0.0F), style(weapon));
         } finally {
            pose.popPose();
         }

      }
   }

   static void mountOnPlayer(PoseStack pose, PlayerModel<?> model, boolean rightHip, float tilt) {
      (rightHip ? model.rightLeg : model.leftLeg).translateAndRotate(pose);
      pose.translate(0.0F, -tilt / 256.0F, -tilt / 144.0F);
      pose.scale(rightHip ? 1.0F : -1.0F, -1.0F, 1.0F);
      mount(pose, -3.0D, tilt);
   }

   static void renderMounted(PoseStack pose, MultiBufferSource buffers, int light, int overlay, double offsetX, KatanaSheathLayer.Style style) {
      mount(pose, offsetX, 0.0F);
      renderModel(pose, buffers, light, overlay, style);
   }

   private static void mount(PoseStack pose, double offsetX, float tilt) {
      pose.translate(offsetX / 16.0D, -0.025D, 0.0D);
      pose.mulPose(Axis.XP.rotationDegrees(-30.0F));
      if (tilt != 0.0F) {
         pose.mulPose(Axis.ZP.rotationDegrees(-tilt));
      }

      pose.scale(1.0625F, 1.0625F, 1.0625F);
   }

   static void renderModel(PoseStack pose, MultiBufferSource buffers, int light, int overlay, KatanaSheathLayer.Style style) {
      BakedGeoModel model = (BakedGeoModel)GeckoLibCache.getBakedModels().get(style.model);
      if (model != null) {
         VertexConsumer vertices = buffers.getBuffer(style.type);
         Vector3f normal = new Vector3f();
         Vector4f point = new Vector4f();
         PoseStack.Pose base = pose.last();
         pose.pushPose();

         try {
            PoseStack.Pose matrix = pose.last();
            GeoCube previous = null;

            for(GeoBone root : model.topLevelBones()) {
               for(GeoCube cube : root.getCubes()) {
                  if (previous == null || !previous.rotation().equals(cube.rotation()) || !previous.pivot().equals(cube.pivot())) {
                     matrix.pose().set(base.pose());
                     matrix.normal().set(base.normal());
                     RenderUtils.translateToPivotPoint(pose, cube);
                     RenderUtils.rotateMatrixAroundCube(pose, cube);
                     RenderUtils.translateAwayFromPivotPoint(pose, cube);
                  }

                  previous = cube;

                  for(GeoQuad quad : cube.quads()) {
                     if (quad != null) {
                        matrix.normal().transform(normal.set(quad.normal())).normalize();

                        for(GeoVertex vertex : quad.vertices()) {
                           Vector3f position = vertex.position();
                           matrix.pose().transform(point.set(position.x(), position.y(), position.z(), 1.0F));
                           vertices.vertex(point.x, point.y, point.z, 1.0F, 1.0F, 1.0F, 1.0F, vertex.texU(), vertex.texV(), overlay, light, normal.x, normal.y, normal.z);
                        }
                     }
                  }
               }
            }
         } finally {
            pose.popPose();
         }

      }
   }

   static enum Style {
      STANDARD("katana_sheath", 0.3F),
      DRAGONBONE("dragonbone_katana_sheath", 0.315625F),
      DRAGONSTEEL_FIRE("dragonsteel_fire_katana_sheath", 0.3125F),
      DRAGONSTEEL_ICE("dragonsteel_ice_katana_sheath", 0.3125F),
      DRAGONSTEEL_LIGHTNING("dragonsteel_lightning_katana_sheath", 0.3125F);

      final ResourceLocation model;
      final RenderType type;
      final float gripOffset;

      private Style(String asset, float gripOffset) {
         this.model = new ResourceLocation("dragonmaid", "geo/" + asset + ".geo.json");
         this.type = RenderType.entityCutoutNoCull(new ResourceLocation("dragonmaid", "textures/item/" + asset + ".png"));
         this.gripOffset = gripOffset;
      }
   }
}
