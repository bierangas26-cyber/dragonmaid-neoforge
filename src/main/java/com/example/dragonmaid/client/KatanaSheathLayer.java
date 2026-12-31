package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.SpecialWeapons;
import com.example.dragonmaid.item.DragonBloodBladeItem;
import com.example.dragonmaid.item.DragonsteelBladeItem;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class KatanaSheathLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final Identifier DRAGONBONE_KATANA = Identifier.fromNamespaceAndPath("dragonmaid", "dragonbone_katana");
   static final float THIRD_PERSON_SCALE = 1.0625F;

   static KatanaSheathLayer.Style style(ItemStack weapon) {
      Identifier id = BuiltInRegistries.ITEM.getKey(weapon.getItem());
      if (weapon.getItem() instanceof DragonsteelBladeItem && id != null && "dragonmaid".equals(id.getNamespace())) {
         String var2 = id.getPath();

         return switch (var2) {
            case "dragonsteel_fire_katana" -> KatanaSheathLayer.Style.DRAGONSTEEL_FIRE;
            case "dragonsteel_ice_katana" -> KatanaSheathLayer.Style.DRAGONSTEEL_ICE;
            case "dragonsteel_lightning_katana" -> KatanaSheathLayer.Style.DRAGONSTEEL_LIGHTNING;
            default -> KatanaSheathLayer.Style.STANDARD;
         };
      } else {
         return !(weapon.getItem() instanceof DragonBloodBladeItem) && !DRAGONBONE_KATANA.equals(id)
         ? KatanaSheathLayer.Style.STANDARD
         : KatanaSheathLayer.Style.DRAGONBONE;
      }
   }

   static float gripOffset(ItemStack weapon) {
      return style(weapon).gripOffset;
   }

   KatanaSheathLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
      super(parent);
   }

   @Override
   public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float headYaw, float headPitch) {
      AbstractClientPlayer player = HumanoidRidingPose.player(state);
      if (player == null || state.isInvisible) {
         return;
      }
      ItemStack weapon = player.getMainHandItem();
      boolean mainHand = SpecialWeapons.isKatana(weapon);
      if (!mainHand) {
         weapon = player.getOffhandItem();
         if (!SpecialWeapons.isKatana(weapon)) {
            return;
         }
      }

      boolean rightHip = mainHand && state.mainArm == HumanoidArm.LEFT;
      pose.pushPose();
      try (DragonGeometry buffers = new DragonGeometry(collector)) {
         PlayerModel model = this.getParentModel();
         mountOnPlayer(pose, model, rightHip, PlayerKatanaGrip.sheathTilt(model, player));
         renderModel(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(state, 0.0F), style(weapon));
      } finally {
         pose.popPose();
      }
   }

   static void mountOnPlayer(PoseStack pose, PlayerModel model, boolean rightHip, float tilt) {
      (rightHip ? model.rightLeg : model.leftLeg).translateAndRotate(pose);
      pose.translate(0.0F, -tilt / 256.0F, -tilt / 144.0F);
      pose.scale(rightHip ? 1.0F : -1.0F, -1.0F, 1.0F);
      mount(pose, -3.0, tilt);
   }

   static void renderMounted(PoseStack pose, MultiBufferSource buffers, int light, int overlay, double offsetX, KatanaSheathLayer.Style style) {
      mount(pose, offsetX, 0.0F);
      renderModel(pose, buffers, light, overlay, style);
   }

   private static void mount(PoseStack pose, double offsetX, float tilt) {
      pose.translate(offsetX / 16.0, -0.025, 0.0);
      pose.mulPose(Axis.XP.rotationDegrees(-30.0F));
      if (tilt != 0.0F) {
         pose.mulPose(Axis.ZP.rotationDegrees(-tilt));
      }

      pose.scale(1.0625F, 1.0625F, 1.0625F);
   }

   static void renderModel(PoseStack pose, MultiBufferSource buffers, int light, int overlay, KatanaSheathLayer.Style style) {
      PoseGeometry model = (PoseGeometry)PoseGeometry.model(style.model);
      if (model != null) {
         VertexConsumer vertices = buffers.getBuffer(style.type);
         Vector3f normal = new Vector3f();
         Vector4f point = new Vector4f();
         Pose base = pose.last();
         pose.pushPose();

         try {
            Pose matrix = pose.last();
            GeoCube previous = null;

            for (PoseBone root : model.topLevelBones()) {
               for (GeoCube cube : root.getCubes()) {
                  if (previous == null || !previous.rotation().equals(cube.rotation()) || !previous.pivot().equals(cube.pivot())) {
                     matrix.pose().set(base.pose());
                     matrix.normal().set(base.normal());
                     cube.translateToPivotPoint(pose);
                     cube.rotate(pose);
                     cube.translateAwayFromPivotPoint(pose);
                  }

                  previous = cube;

                  for (GeoQuad quad : cube.quads()) {
                     if (quad != null) {
                        matrix.normal().transform(normal.set(quad.normalVec())).normalize();

                        for (GeoVertex vertex : quad.vertices()) {
                           Vector3f position = PoseGeometry.position(vertex);
                           matrix.pose().transform(point.set(position.x(), position.y(), position.z(), 1.0F));
                           // 1.21.1: 15 参 vertex(...) 已移除，改用 addVertex + setXxx。
                           vertices.addVertex(point.x, point.y, point.z)
                              .setColor(1.0F, 1.0F, 1.0F, 1.0F)
                              .setUv(vertex.texU(), vertex.texV())
                              .setOverlay(overlay)
                              .setLight(light)
                              .setNormal(normal.x, normal.y, normal.z);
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

      final Identifier model;
      final RenderType type;
      final float gripOffset;

      private Style(String asset, float gripOffset) {
         this.model = Identifier.fromNamespaceAndPath("dragonmaid", "geckolib/models/" + asset + ".geo.json");
         this.type = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath("dragonmaid", "textures/item/" + asset + ".png"));
         this.gripOffset = gripOffset;
      }
   }
}
