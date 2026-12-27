package com.example.dragonmaid.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.util.JsonUtil;
import software.bernie.geckolib.util.RenderUtils;

final class FemaleChestplateMesh {
   private final float[] geometry;
   private final Map<String, float[]> uvProfiles;
   private final int cubeCount;

   private FemaleChestplateMesh(float[] geometry, Map<String, float[]> profiles, int cubes) {
      this.geometry = geometry;
      this.uvProfiles = Map.copyOf(profiles);
      this.cubeCount = cubes;
   }

   int cubeCount() {
      return this.cubeCount;
   }

   int vertexCount() {
      return this.geometry.length / 6;
   }

   static FemaleChestplateMesh load(JsonObject geo, JsonObject profiles) {
      require("dragonmaid.chestplate.uv-profiles.v1".equals(profiles.get("schema").getAsString()), "UV schema");
      require("1.12.0".equals(geo.get("format_version").getAsString()), "geo format");
      JsonArray geometries = geo.getAsJsonArray("minecraft:geometry");
      require(geometries.size() == 1, "single geometry");
      JsonArray bones = geometries.get(0).getAsJsonObject().getAsJsonArray("bones");
      require(bones.size() == 1, "single Body root");
      JsonObject body = bones.get(0).getAsJsonObject();
      require("Body".equals(body.get("name").getAsString()), "Body root name");
      require(!body.has("parent"), "root parent absent");
      requireVector(body.getAsJsonArray("pivot"), new double[]{0.0D, 24.0D, 0.0D}, "Body pivot");

      for(String key : new String[]{"rotation", "position"}) {
         if (body.has(key)) {
            requireVector(body.getAsJsonArray(key), new double[]{0.0D, 0.0D, 0.0D}, "Body " + key);
         }
      }

      if (body.has("scale")) {
         requireVector(body.getAsJsonArray("scale"), new double[]{1.0D, 1.0D, 1.0D}, "Body scale");
      }

      JsonArray cubes = body.getAsJsonArray("cubes");
      JsonArray order = profiles.getAsJsonArray("cube_order");
      require(cubes.size() > 0 && cubes.size() == order.size(), "cube order length");
      HashSet<String> names = new HashSet();

      for(JsonElement name : order) {
         require(names.add(name.getAsString()), "unique cube names");
      }

      float[] geometry = null;
      HashMap<String, float[]> bakedProfiles = new HashMap();

      for(String profileName : new String[]{"iaf_metal_64x64", "minecraft_64x32"}) {
         JsonObject profile = profiles.getAsJsonObject("profiles").getAsJsonObject(profileName);
         int width = profile.get("texture_width").getAsInt();
         int height = profile.get("texture_height").getAsInt();
         require(width == 64 && height == (profileName.equals("iaf_metal_64x64") ? 64 : 32), "profile dimensions");
         JsonObject mapped = geo.deepCopy();
         JsonObject model = mapped.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
         model.getAsJsonObject("description").addProperty("texture_width", width);
         model.getAsJsonObject("description").addProperty("texture_height", height);
         JsonArray mappedCubes = model.getAsJsonArray("bones").get(0).getAsJsonObject().getAsJsonArray("cubes");
         JsonObject faces = profile.getAsJsonObject("cube_faces");
         require(faces.size() == order.size(), "profile cube count");

         for(int i = 0; i < order.size(); ++i) {
            JsonObject faceUV = faces.getAsJsonObject(order.get(i).getAsString());
            require(faceUV != null && faceUV.size() == 6, "six cube faces");

            for(String face : new String[]{"north", "south", "east", "west", "up", "down"}) {
               JsonObject data = faceUV.getAsJsonObject(face);
               require(data != null, "face " + face);
               validateUV(data, width, height);
            }

            if (profileName.equals("iaf_metal_64x64")) {
               require(cubes.get(i).getAsJsonObject().get("uv").equals(faceUV), "geo/default UV order " + i);
            }

            mappedCubes.get(i).getAsJsonObject().add("uv", faceUV.deepCopy());
         }

         BakedGeoModel baked = BakedModelFactory.getForNamespace("dragonmaid").constructGeoModel(GeometryTree.fromModel((Model)JsonUtil.GEO_GSON.fromJson(mapped, Model.class)));
         List<GeoCube> bakedCubes = ((GeoBone)baked.topLevelBones().get(0)).getCubes();
         float[] positions = new float[cubes.size() * 6 * 4 * 6];
         float[] uvs = new float[cubes.size() * 6 * 4 * 2];
         int index = 0;

         for(GeoCube cube : bakedCubes) {
            PoseStack pose = new PoseStack();
            RenderUtils.translateToPivotPoint(pose, cube);
            RenderUtils.rotateMatrixAroundCube(pose, cube);
            RenderUtils.translateAwayFromPivotPoint(pose, cube);

            for(GeoQuad quad : cube.quads()) {
               require(quad != null && quad.vertices().length == 4, "complete quad");
               Vector3f normal = pose.last().normal().transform(new Vector3f(quad.normal()));
               RenderUtils.fixInvertedFlatCube(cube, normal);

               for(GeoVertex vertex : quad.vertices()) {
                  Vector3f point = pose.last().pose().transformPosition(new Vector3f(vertex.position()));
                  int g = index * 6;
                  positions[g] = point.x;
                  positions[g + 1] = point.y;
                  positions[g + 2] = point.z;
                  positions[g + 3] = normal.x;
                  positions[g + 4] = normal.y;
                  positions[g + 5] = normal.z;
                  uvs[index * 2] = vertex.texU();
                  uvs[index * 2 + 1] = vertex.texV();
                  ++index;
               }
            }
         }

         require(index * 6 == positions.length, "complete mesh");
         if (geometry == null) {
            geometry = positions;
         } else {
            require(Arrays.equals(geometry, positions), "UV profiles share identical geometry");
         }

         bakedProfiles.put(profileName, uvs);
      }

      return new FemaleChestplateMesh(geometry, bakedProfiles, cubes.size());
   }

   private static void validateUV(JsonObject data, int width, int height) {
      JsonArray uv = data.getAsJsonArray("uv");
      JsonArray size = data.getAsJsonArray("uv_size");
      require(uv.size() == 2 && size.size() == 2, "UV vector dimensions");
      require(!data.has("uv_rotation") || data.get("uv_rotation").getAsDouble() == 0.0D, "v1 unrotated UV");

      for(int axis = 0; axis < 2; ++axis) {
         double start = uv.get(axis).getAsDouble();
         double extent = size.get(axis).getAsDouble();
         double end = start + extent;
         require(Double.isFinite(start) && Double.isFinite(extent) && Math.min(start, end) >= 0.0D && Math.max(start, end) <= (double)(axis == 0 ? width : height), "UV endpoint bounds");
      }

   }

   private static void requireVector(JsonArray actual, double[] expected, String label) {
      require(actual != null && actual.size() == expected.length, label);

      for(int i = 0; i < expected.length; ++i) {
         require(actual.get(i).getAsDouble() == expected[i], label);
      }

   }

   private static void require(boolean valid, String detail) {
      if (!valid) {
         throw new IllegalArgumentException("Invalid female chestplate interface: " + detail);
      }
   }

   void render(PoseStack pose, VertexConsumer output, int light, FemaleChestplateMaterial material) {
      float[] uvs = (float[])this.uvProfiles.get(material.uvProfile());
      Vector3f point = new Vector3f();
      Vector3f normal = new Vector3f();

      for(int i = 0; i < this.vertexCount(); ++i) {
         int g = i * 6;
         pose.last().pose().transformPosition(point.set(this.geometry[g], this.geometry[g + 1], this.geometry[g + 2]));
         pose.last().normal().transform(normal.set(this.geometry[g + 3], this.geometry[g + 4], this.geometry[g + 5])).normalize();
         output.vertex(point.x, point.y, point.z, material.red, material.green, material.blue, 1.0F, uvs[i * 2], uvs[i * 2 + 1], OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
      }

   }
}
