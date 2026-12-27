package com.example.dragonmaid.client;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.json.raw.FaceUV.Rotation;
import software.bernie.geckolib.loading.object.BakedModelFactory;

final class TailArmorMesh {
   private static final int[][] ISLANDS = new int[][]{{75, 35, 4, 5, 6}, {95, 33, 3, 4, 8}, {72, 21, 3, 3, 9}, {94, 20, 2, 2, 8}, {94, 9, 2, 2, 8}, {42, 17, 4, 2, 8}};
   static final float SHELL = 0.0075F;

   private TailArmorMesh() {
   }

   static int segment(String name) {
      byte var10000;
      switch (name) {
         case "tail_1":
            var10000 = 0;
            break;
         case "tail_2":
            var10000 = 1;
            break;
         case "tail_3":
            var10000 = 2;
            break;
         case "tail_4":
            var10000 = 3;
            break;
         case "tail_5":
            var10000 = 4;
            break;
         case "tail_6":
            var10000 = 5;
            break;
         default:
            var10000 = -1;
      }

      return var10000;
   }

   static GeoCube bake(GeoCube source, int segment) {
      Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
      Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);

      for(GeoQuad quad : source.quads()) {
         if (quad != null) {
            for(GeoVertex vertex : quad.vertices()) {
               min.min(vertex.position());
               max.max(vertex.position());
            }
         }
      }

      Vector3f center = (new Vector3f(min)).add(max).mul(0.5F);
      BakedModelFactory.VertexSet unit = new BakedModelFactory.VertexSet(Vec3.ZERO, new Vec3(1.0D, 1.0D, 1.0D), 0.0D);
      GeoQuad[] quads = new GeoQuad[source.quads().length];

      for(int q = 0; q < quads.length; ++q) {
         GeoQuad original = source.quads()[q];
         if (original != null) {
            Direction var10000;
            switch (original.direction()) {
               case NORTH:
                  var10000 = Direction.UP;
                  break;
               case SOUTH:
                  var10000 = Direction.DOWN;
                  break;
               case UP:
                  var10000 = Direction.SOUTH;
                  break;
               case DOWN:
                  var10000 = Direction.NORTH;
                  break;
               default:
                  var10000 = original.direction();
            }

            Direction nativeFace = var10000;
            float[] rect = rectangle(segment, nativeFace);
            GeoQuad reference = GeoQuad.build(unit.verticesForQuad(nativeFace, true, false), rect[0], rect[1], rect[2], rect[3], Rotation.NONE, 256.0F, 128.0F, false, nativeFace);
            GeoVertex[] vertices = new GeoVertex[4];

            for(int i = 0; i < 4; ++i) {
               Vector3f p = original.vertices()[i].position();
               int x = p.x > center.x ? 1 : 0;
               int y = p.y > center.y ? 1 : 0;
               int z = p.z > center.z ? 1 : 0;
               GeoVertex uv = corner(reference, x, 1 - z, y);
               vertices[i] = new GeoVertex((new Vector3f(p)).add((float)(2 * x - 1) * 0.0075F, (float)(2 * y - 1) * 0.0075F, (float)(2 * z - 1) * 0.0075F), uv.texU(), uv.texV());
            }

            quads[q] = new GeoQuad(vertices, new Vector3f(original.normal()), original.direction());
         }
      }

      return new GeoCube(quads, source.pivot(), source.rotation(), source.size(), source.inflate() + (double)0.0075F, source.mirror());
   }

   private static GeoVertex corner(GeoQuad quad, int x, int y, int z) {
      for(GeoVertex vertex : quad.vertices()) {
         Vector3f p = vertex.position();
         if (p.x == (float)x && p.y == (float)y && p.z == (float)z) {
            return vertex;
         }
      }

      throw new IllegalStateException("Tail armor UV corner outside native face");
   }

   private static float[] rectangle(int segment, Direction face) {
      int[] island = ISLANDS[segment];
      int u = island[0];
      int v = island[1];
      int w = island[2];
      int h = island[3];
      int d = island[4];
      float[] var10000;
      switch (face) {
         case NORTH:
            var10000 = new float[]{(float)(u + d), (float)(v + d), (float)w, (float)h};
            break;
         case SOUTH:
            var10000 = new float[]{(float)(u + d + w + d), (float)(v + d), (float)w, (float)h};
            break;
         case UP:
            var10000 = new float[]{(float)(u + d), (float)v, (float)w, (float)d};
            break;
         case DOWN:
            var10000 = new float[]{(float)(u + d + w), (float)(v + d), (float)w, (float)(-d)};
            break;
         case WEST:
            var10000 = new float[]{(float)(u + d + w), (float)(v + d), (float)d, (float)h};
            break;
         case EAST:
            var10000 = new float[]{(float)u, (float)(v + d), (float)d, (float)h};
            break;
         default:
            throw new IncompatibleClassChangeError();
      }

      return var10000;
   }
}
