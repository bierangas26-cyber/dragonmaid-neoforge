package com.example.dragonmaid.client;

import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.logging.LogUtils;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtils;

final class RescueTailLayer {
   private final PoseStack anchor = new PoseStack();
   private final Quaternionf rotation = new Quaternionf();
   private RescueTailLayer.Assets assets;
   private float time;

   RescueTailLayer() {
   }

   void clear() {
      this.assets = null;
   }

   void capture(PoseStack pose, GeoBone bone, EntityDragonBase dragon, float partial) {
      if (dragon != null && !dragon.isInvisible()) {
         TailSweepTimeline.Frame frame = ClientTailSweepAnimations.frame(dragon, partial);
         if (frame != null && frame.motion().rescue() && !(frame.weight() < 1.0F) && !(frame.tick() < 10.0) && !(frame.tick() >= 29.0)) {
            this.assets = dragon instanceof EntityFireDragon
               ? RescueTailLayer.Assets.FIRE
               : (dragon instanceof EntityLightningDragon ? RescueTailLayer.Assets.LIGHTNING : RescueTailLayer.Assets.ICE);
            this.time = (float)frame.tick();
            this.anchor.last().pose().set(pose.last().pose());
            this.anchor.last().normal().set(pose.last().normal());
            RenderUtils.prepMatrixForBone(this.anchor, bone);
            RenderUtils.translateToPivotPoint(this.anchor, bone);
            this.anchor.scale(1.0F / bone.getScaleX(), 1.0F / bone.getScaleY(), 1.0F / bone.getScaleZ());
         }
      }
   }

   private float sample(float[][] track, int axis) {
      int i = 1;

      while (i < track.length && track[i][0] < this.time) {
         i++;
      }

      if (i == track.length) {
         return track[i - 1][axis];
      } else {
         float[] a = track[i - 1];
         float[] b = track[i];
         float t = Math.max(0.0F, (this.time - a[0]) / (b[0] - a[0]));
         return a[axis] + (b[axis] - a[axis]) * t;
      }
   }

   void draw(MultiBufferSource buffers, float alpha) {
      if (this.assets != null && this.assets.mesh != null) {
         float scale = this.sample(this.assets.mesh.scale, 1);
         this.anchor.scale(scale, scale, scale);
         float rad = (float) (Math.PI / 180.0);

         for (RescueTailLayer.Segment part : this.assets.mesh.parts) {
            this.anchor.translate(part.delta[0], part.delta[1], part.delta[2]);
            this.anchor
               .mulPose(
                  this.rotation
                     .rotationZYX(
                        this.sample(part.rotation, 3) * (float) (Math.PI / 180.0),
                        this.sample(part.rotation, 2) * (float) (Math.PI / 180.0),
                        this.sample(part.rotation, 1) * (float) (Math.PI / 180.0)
                     )
               );
            if (!(this.time < part.fade[0]) && !(this.time >= part.fade[3])) {
               int phase = this.time < part.fade[1] ? 0 : (this.time < part.fade[2] ? 1 : 2);
               VertexConsumer out = buffers.getBuffer(this.assets.layers[phase]);
               Pose pose = this.anchor.last();
               float[] v = part.vertices;

               for (int i = 0; i < v.length; i += 5) {
                  out.vertex(pose.pose(), v[i], v[i + 1], v[i + 2])
                     .color(1.0F, 1.0F, 1.0F, alpha)
                     .uv(v[i + 3], v[i + 4])
                     .overlayCoords(OverlayTexture.NO_OVERLAY)
                     .uv2(15728880)
                     .normal(pose.normal(), 0.0F, 1.0F, 0.0F)
                     .endVertex();
               }
            }
         }
      }
   }

   private static enum Assets {
      ICE(""),
      FIRE("fire/"),
      LIGHTNING("lightning/");

      final RescueTailLayer.Mesh mesh;
      final RenderType[] layers = new RenderType[3];

      private Assets(String folder) {
         String path = "textures/entity/" + folder + "rescue_tail";
         this.mesh = load(path);

         for (int i = 0; i < this.layers.length; i++) {
            this.layers[i] = RenderType.entityTranslucent(new ResourceLocation("dragonmaid", path + "_" + i + ".png"));
         }
      }

      private static RescueTailLayer.Mesh load(String path) {
         try {
            RescueTailLayer.Mesh var2;
            try (InputStreamReader reader = new InputStreamReader(
                  RescueTailLayer.class.getResourceAsStream("/assets/dragonmaid/" + path + ".json"), StandardCharsets.UTF_8
               )) {
               var2 = (RescueTailLayer.Mesh)new Gson().fromJson(reader, RescueTailLayer.Mesh.class);
            }

            return var2;
         } catch (Exception var6) {
            LogUtils.getLogger().error("Unable to load rescue tail {}", path, var6);
            return null;
         }
      }
   }

   private static record Mesh(float[][] scale, RescueTailLayer.Segment[] parts) {
   }

   private static record Segment(float[] delta, float[] fade, float[] vertices, float[][] rotation) {
   }
}
