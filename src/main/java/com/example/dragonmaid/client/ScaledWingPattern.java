package com.example.dragonmaid.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;

final class ScaledWingPattern {
   private final Map<GeoBone, List<GeoCube>> cache = new IdentityHashMap<>();
   private final boolean handOnly;

   private ScaledWingPattern(boolean handOnly) {
      this.handOnly = handOnly;
   }

   static ScaledWingPattern apply(NativeImage dst, NativeImage src, String key, boolean handOnly) {
      if (key.contains("_4_")) {
         for (int x = 0; x < 128; x++) {
            if (!handOnly || x >= 113 && x < 119) {
               boolean longBone = x >= 65 && x < 79 || x >= 121;

               for (int y = 0; y < 30; y++) {
                  int sy = longBone ? 100 + (2 * y + 1) * 28 / 60 : 98 + y;
                  paint(dst, src, x, 64 + y, x, sy);
               }
            }
         }

         if (!handOnly) {
            copy(dst, src, 96, 0, 128, 32);
            copy(dst, src, 80, 32, 96, 64);
         }

         return null;
      } else {
         if (!handOnly) {
            for (int y = 0; y < 32; y++) {
               int sy = 98 + (2 * y + 1) * 30 / 64;
               int seam = 112 - y / 2;
               fitRow(dst, src, y, sy, 96, seam, 0);
               fitRow(dst, src, y, sy, seam, 112, 32);
               fitRow(dst, src, y, sy, 112, 120, 80);
            }

            copy(dst, src, 96, 0, 128, 32);
         }

         for (int xx : new int[]{65, 73, 113}) {
            if (!handOnly || xx == 113) {
               for (int u = xx; u < xx + 6; u++) {
                  for (int y = xx == 113 ? 98 : 100; y < 128; y++) {
                     dst.setPixelRGBA(u, y, src.getPixelRGBA(u, y));
                  }
               }
            }
         }

         return new ScaledWingPattern(handOnly);
      }
   }

   private static void fitRow(NativeImage dst, NativeImage src, int y, int sy, int first, int end, int panel) {
      while (first < end && dst.getPixelRGBA(first, y) >>> 24 == 0) {
         first++;
      }

      while (first < end && dst.getPixelRGBA(end - 1, y) >>> 24 == 0) {
         end--;
      }

      int left = panel;
      int right = panel + 32;

      while (left < right && src.getPixelRGBA(left, sy) >>> 24 == 0) {
         left++;
      }

      while (left < right && src.getPixelRGBA(right - 1, sy) >>> 24 == 0) {
         right--;
      }

      if (left != right) {
         for (int x = first; x < end; x++) {
            paint(dst, src, x, y, left + (2 * (x - first) + 1) * (right - left) / (2 * (end - first)), sy);
         }
      }
   }

   private static void copy(NativeImage dst, NativeImage src, int x0, int y0, int x1, int y1) {
      for (int x = x0; x < x1; x++) {
         for (int y = y0; y < y1; y++) {
            paint(dst, src, x, y, x, y);
         }
      }
   }

   private static void paint(NativeImage dst, NativeImage src, int x, int y, int u, int v) {
      int color = src.getPixelRGBA(u, v);
      if (color >>> 24 != 0 && dst.getPixelRGBA(x, y) >>> 24 != 0) {
         dst.setPixelRGBA(x, y, color);
      }
   }

   List<GeoCube> cubes(GeoBone bone) {
      return this.cache.computeIfAbsent(bone, this::remap);
   }

   private List<GeoCube> remap(GeoBone bone) {
      String name = bone.getName();
      int u;
      if (name.startsWith("wing_hand_")) {
         u = 113;
      } else {
         if (this.handOnly) {
            return bone.getCubes();
         }

         if (name.startsWith("wing_finger_")) {
            u = 65;
         } else {
            if (!name.startsWith("wing_tip_") && !name.equals("wing_left") && !name.equals("wing_right")) {
               return bone.getCubes();
            }

            u = 73;
         }
      }

      return bone.getCubes().stream().map(cube -> remap(cube, u)).toList();
   }

   private static GeoCube remap(GeoCube cube, int u) {
      GeoQuad[] quads = (GeoQuad[])cube.quads().clone();

      for (int i = 0; i < quads.length; i++) {
         GeoQuad face = quads[i];
         if (face != null) {
            GeoVertex[] vertices = (GeoVertex[])face.vertices().clone();
            float minV = 1.0F;

            for (GeoVertex vertex : vertices) {
               float x = vertex.texU() * 128.0F;
               if (x < 64.0F || x > 72.0F || vertex.texV() > 0.125F) {
                  return cube;
               }

               minV = Math.min(minV, vertex.texV());
            }

            int v = u == 113 ? 98 : 100;

            for (int j = 0; j < vertices.length; j++) {
               GeoVertex vertex = vertices[j];
               float x = (vertex.texU() * 128.0F - 64.0F) / 8.0F;
               float y = (vertex.texV() - minV) * 16.0F;
               vertices[j] = new GeoVertex(vertex.position(), ((float)u + x * 6.0F) / 128.0F, ((float)v + y * (float)(128 - v)) / 128.0F);
            }

            quads[i] = new GeoQuad(vertices, face.normal(), face.direction());
         }
      }

      return new GeoCube(quads, cube.pivot(), cube.rotation(), cube.size(), cube.inflate(), cube.mirror());
   }
}
