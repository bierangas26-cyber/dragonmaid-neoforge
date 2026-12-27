package com.example.dragonmaid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

final class ArticulatedArmorMesh {
   final List<ArticulatedArmorMesh.Vertex> vertices;

   private ArticulatedArmorMesh(List<ArticulatedArmorMesh.Vertex> vertices) {
      this.vertices = List.copyOf(vertices);
   }

   static List<ArticulatedArmorMesh.Vertex> capture(ModelPart part) {
      part.x = part.y = part.z = part.xRot = part.yRot = part.zRot = 0.0F;
      ArticulatedArmorMesh.Capture output = new ArticulatedArmorMesh.Capture();
      part.render(new PoseStack(), output, 0, OverlayTexture.NO_OVERLAY);
      return List.copyOf(output.vertices);
   }

   static ArticulatedArmorMesh slice(List<ArticulatedArmorMesh.Vertex> source, float fromPixels, float toPixels, float originPixels) {
      ArrayList<ArticulatedArmorMesh.Vertex> result = new ArrayList();

      for(int i = 0; i < source.size(); i += 4) {
         List<ArticulatedArmorMesh.Vertex> polygon = new ArrayList(source.subList(i, i + 4));
         List<ArticulatedArmorMesh.Vertex> var13 = clip(polygon, fromPixels / 16.0F, true);
         var13 = clip(var13, toPixels / 16.0F, false);
         if (var13.size() == 4) {
            for(ArticulatedArmorMesh.Vertex v : var13) {
               result.add(new ArticulatedArmorMesh.Vertex(v.x, v.y - originPixels / 16.0F, v.z, v.u, v.v, v.nx, v.ny, v.nz));
            }
         } else {
            for(int t = 1; t + 1 < var13.size(); ++t) {
               for(int index : new int[]{0, t, t + 1, t + 1}) {
                  ArticulatedArmorMesh.Vertex v = (ArticulatedArmorMesh.Vertex)var13.get(index);
                  result.add(new ArticulatedArmorMesh.Vertex(v.x, v.y - originPixels / 16.0F, v.z, v.u, v.v, v.nx, v.ny, v.nz));
               }
            }
         }
      }

      return new ArticulatedArmorMesh(result);
   }

   private static List<ArticulatedArmorMesh.Vertex> clip(List<ArticulatedArmorMesh.Vertex> polygon, float boundary, boolean lower) {
      ArrayList<ArticulatedArmorMesh.Vertex> out = new ArrayList();
      if (polygon.isEmpty()) {
         return out;
      } else {
         ArticulatedArmorMesh.Vertex a = (ArticulatedArmorMesh.Vertex)polygon.get(polygon.size() - 1);
         boolean aIn = lower ? a.y >= boundary : a.y <= boundary;

         for(ArticulatedArmorMesh.Vertex b : polygon) {
            boolean bIn = lower ? b.y >= boundary : b.y <= boundary;
            if (aIn != bIn) {
               out.add(a.between(b, (boundary - a.y) / (b.y - a.y)));
            }

            if (bIn) {
               out.add(b);
            }

            a = b;
            aIn = bIn;
         }

         return out;
      }
   }

   void render(PoseStack pose, VertexConsumer output, int light) {
      this.render(pose, output, light, 1.0F, 1.0F, 1.0F);
   }

   void render(PoseStack pose, VertexConsumer output, int light, float red, float green, float blue) {
      Vector3f p = new Vector3f();
      Vector3f n = new Vector3f();

      for(ArticulatedArmorMesh.Vertex v : this.vertices) {
         pose.last().pose().transformPosition(p.set(v.x, v.y, v.z));
         pose.last().normal().transform(n.set(v.nx, v.ny, v.nz)).normalize();
         output.vertex(p.x, p.y, p.z, red, green, blue, 1.0F, v.u, v.v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
      }

   }

   private static final class Capture implements VertexConsumer {
      final List<ArticulatedArmorMesh.Vertex> vertices = new ArrayList();
      float x;
      float y;
      float z;
      float u;
      float v;
      float nx;
      float ny;
      float nz;

      private Capture() {
      }

      public VertexConsumer vertex(double x, double y, double z) {
         this.x = (float)x;
         this.y = (float)y;
         this.z = (float)z;
         return this;
      }

      public VertexConsumer uv(float u, float v) {
         this.u = u;
         this.v = v;
         return this;
      }

      public VertexConsumer normal(float x, float y, float z) {
         this.nx = x;
         this.ny = y;
         this.nz = z;
         return this;
      }

      public VertexConsumer color(int r, int g, int b, int a) {
         return this;
      }

      public VertexConsumer overlayCoords(int u, int v) {
         return this;
      }

      public VertexConsumer uv2(int u, int v) {
         return this;
      }

      public void endVertex() {
         this.vertices.add(new ArticulatedArmorMesh.Vertex(this.x, this.y, this.z, this.u, this.v, this.nx, this.ny, this.nz));
      }

      public void defaultColor(int r, int g, int b, int a) {
      }

      public void unsetDefaultColor() {
      }
   }

   static record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
      ArticulatedArmorMesh.Vertex between(ArticulatedArmorMesh.Vertex b, float t) {
         return new ArticulatedArmorMesh.Vertex(this.x + (b.x - this.x) * t, this.y + (b.y - this.y) * t, this.z + (b.z - this.z) * t, this.u + (b.u - this.u) * t, this.v + (b.v - this.v) * t, this.nx, this.ny, this.nz);
      }
   }
}
