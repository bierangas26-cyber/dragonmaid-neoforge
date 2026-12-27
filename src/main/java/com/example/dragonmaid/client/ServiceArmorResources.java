package com.example.dragonmaid.client;

import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.util.JsonUtil;

public final class ServiceArmorResources extends SimplePreparableReloadListener<ServiceArmorResources.Snapshot> {
   private static final List<String> DRAGON_SPECIES = List.of("fire", "ice", "lightning");
   private static final Map<ServiceDragonArmorItem.Style, ServiceArmorResources> SETS = Map.of(ServiceDragonArmorItem.Style.SERVICE, new ServiceArmorResources("service", DRAGON_SPECIES), ServiceDragonArmorItem.Style.KIMONO, new ServiceArmorResources("kimono", DRAGON_SPECIES), ServiceDragonArmorItem.Style.XIA, new ServiceArmorResources("xia", DRAGON_SPECIES), ServiceDragonArmorItem.Style.VIKING, new ServiceArmorResources("viking", List.of("fire")), ServiceDragonArmorItem.Style.FROSTSILVER, new ServiceArmorResources("frostsilver", List.of("ice")));
   private static final Map<Integer, List<String>> EXPECTED_SLOTS = Map.of(1, List.of("Head"), 2, List.of("Right Arm", "Left Arm", "arm_lower_right", "arm_lower_left", "hand_right", "hand_left"), 3, List.of("Body"), 4, List.of("Right Leg", "Left Leg", "leg_lower_right", "leg_lower_left", "foot_right", "foot_left"));
   private static final Map<String, ServiceArmorResources.Binding> BINDINGS = Map.ofEntries(Map.entry("Root", new ServiceArmorResources.Binding((String)null, 0.0D, 0.0D, 0.0D)), Map.entry("Waist", new ServiceArmorResources.Binding("Root", 0.0D, 12.0D, 0.0D)), Map.entry("Head", new ServiceArmorResources.Binding("Waist", 0.0D, 24.0D, 0.0D)), Map.entry("Body", new ServiceArmorResources.Binding("Waist", 0.0D, 24.0D, 0.0D)), Map.entry("Right Arm", new ServiceArmorResources.Binding("Waist", -5.0D, 22.0D, 0.0D)), Map.entry("Left Arm", new ServiceArmorResources.Binding("Waist", 5.0D, 22.0D, 0.0D)), Map.entry("arm_lower_right", new ServiceArmorResources.Binding("Right Arm", -5.5D, 18.0D, 0.0D)), Map.entry("arm_lower_left", new ServiceArmorResources.Binding("Left Arm", 5.5D, 18.0D, 0.0D)), Map.entry("hand_right", new ServiceArmorResources.Binding("arm_lower_right", -5.5D, 14.0D, 0.0D)), Map.entry("hand_left", new ServiceArmorResources.Binding("arm_lower_left", 5.5D, 14.0D, 0.0D)), Map.entry("Right Leg", new ServiceArmorResources.Binding("Root", -1.9D, 12.0D, 0.0D)), Map.entry("Left Leg", new ServiceArmorResources.Binding("Root", 1.9D, 12.0D, 0.0D)), Map.entry("leg_lower_right", new ServiceArmorResources.Binding("Right Leg", -1.9D, 6.0D, 0.0D)), Map.entry("leg_lower_left", new ServiceArmorResources.Binding("Left Leg", 1.9D, 6.0D, 0.0D)), Map.entry("foot_right", new ServiceArmorResources.Binding("leg_lower_right", -1.9D, 2.0D, 0.0D)), Map.entry("foot_left", new ServiceArmorResources.Binding("leg_lower_left", 1.9D, 2.0D, 0.0D)));
   private static final List<String> DRAGON_PARTS = List.of("head", "neck", "body", "tail");
   private final ResourceLocation contractPath;
   private final List<String> dragonSpecies;
   private volatile ServiceArmorResources.Snapshot current = ServiceArmorResources.Snapshot.EMPTY;

   static ServiceArmorResources of(ServiceDragonArmorItem.Style style) {
      return (ServiceArmorResources)SETS.get(style);
   }

   private ServiceArmorResources(String set, List<String> dragonSpecies) {
      this.contractPath = new ResourceLocation("dragonmaid", "armor/" + set + "/" + set + "_armor_contract.json");
      this.dragonSpecies = dragonSpecies;
   }

   protected ServiceArmorResources.Snapshot prepare(ResourceManager resources, ProfilerFiller profiler) {
      try {
         JsonObject contract = read(resources, this.contractPath);
         requireString(contract, "schema", "dragonmaid.service-armor.v1");
         requireString(contract, "binding", "existing_bone_final_space");
         requireString(contract, "tail_mode", "existing_dynamic_overlay");
         Map<String, Integer> slots = loadSlots(object(contract, "slots"));
         HashMap<Boolean, ServiceArmorResources.HumanModel> human = new HashMap();
         JsonObject humanData = object(contract, "human");

         for(boolean male : new boolean[]{false, true}) {
            JsonObject entry = object(humanData, male ? "male" : "female");
            ResourceLocation geometry = location(entry, "model");
            ResourceLocation texture = location(entry, "texture");
            validatePng(resources, texture, 128, 128);
            HashMap<String, List<GeoCube>> model = new HashMap(loadModel(read(resources, geometry), geometry, slots));
            List<GeoCube> veil = List.of();
            if (entry.has("translucent_head_cubes")) {
               int count = entry.get("translucent_head_cubes").getAsInt();
               List<GeoCube> head = (List)model.getOrDefault("Head", List.of());
               require(count > 0 && count < head.size(), String.valueOf(geometry) + " translucent head cube count");
               int first = head.size() - count;
               veil = List.copyOf(head.subList(first, head.size()));
               model.put("Head", List.copyOf(head.subList(0, first)));
            }

            human.put(male, new ServiceArmorResources.HumanModel(texture, Map.copyOf(model), veil));
         }

         HashMap<String, List<ResourceLocation>> dragon = new HashMap();
         HashMap<String, DragonArmorOrnaments.Mesh> ornaments = new HashMap();
         JsonObject dragonData = object(contract, "dragon");

         for(String species : this.dragonSpecies) {
            JsonObject entry = object(dragonData, species);
            ArrayList<ResourceLocation> textures = new ArrayList();

            for(String part : DRAGON_PARTS) {
               ResourceLocation texture = location(entry, part);
               validatePng(resources, texture, 512, 256);
               textures.add(texture);
            }

            dragon.put(species, List.copyOf(textures));
            if (entry.has("ornaments")) {
               JsonObject overlay = object(entry, "ornaments");
               ResourceLocation geometry = location(overlay, "model");
               ResourceLocation texture = location(overlay, "texture");
               validatePng(resources, texture, 128, 128);
               ornaments.put(species, DragonArmorOrnaments.bake(read(resources, geometry), texture));
            }
         }

         return new ServiceArmorResources.Snapshot(Map.copyOf(human), Map.copyOf(slots), Map.copyOf(dragon), Map.copyOf(ornaments));
      } catch (RuntimeException | IOException var19) {
         throw new IllegalStateException("Cannot load dragon armor contract " + String.valueOf(this.contractPath) + ": " + var19.getMessage(), var19);
      }
   }

   private static Map<String, Integer> loadSlots(JsonObject source) {
      require(source.keySet().equals(Set.of("1", "2", "3", "4")), "exact inventory slots 1..4");
      HashMap<String, Integer> slots = new HashMap();

      for(Map.Entry<Integer, List<String>> entry : EXPECTED_SLOTS.entrySet()) {
         String key = Integer.toString(entry.getKey());
         JsonArray bones = source.getAsJsonArray(key);
         require(bones != null && bones.size() == ((List)entry.getValue()).size(), "slot " + key + " bone count");
         HashSet<String> delivered = new HashSet();

         for(JsonElement bone : bones) {
            String name = bone.getAsString();
            require(delivered.add(name), "duplicate slot bone " + name);
            require(slots.put(name, (Integer)entry.getKey()) == null, "bone occurs in multiple slots: " + name);
         }

         require(delivered.equals(Set.copyOf((Collection)entry.getValue())), "slot " + key + " existing bone names");
      }

      return slots;
   }

   private static Map<String, List<GeoCube>> loadModel(JsonObject geo, ResourceLocation source, Map<String, Integer> slots) {
      requireString(geo, "format_version", "1.12.0");
      JsonArray geometries = geo.getAsJsonArray("minecraft:geometry");
      require(geometries != null && geometries.size() == 1, String.valueOf(source) + " single geometry");
      JsonObject geometry = geometries.get(0).getAsJsonObject();
      JsonObject description = object(geometry, "description");
      require(description.get("texture_width").getAsDouble() == 128.0D && description.get("texture_height").getAsDouble() == 128.0D, String.valueOf(source) + " logical texture must be 128x128");
      JsonArray rawBones = geometry.getAsJsonArray("bones");
      require(rawBones != null, String.valueOf(source) + " bones");
      HashSet<String> found = new HashSet();

      for(JsonElement element : rawBones) {
         JsonObject bone = element.getAsJsonObject();
         String name = bone.get("name").getAsString();
         require(found.add(name), String.valueOf(source) + " duplicate bone " + name);
         if (BINDINGS.containsKey(name)) {
            ServiceArmorResources.Binding expected = (ServiceArmorResources.Binding)BINDINGS.get(name);
            if (expected.parent() == null) {
               require(!bone.has("parent"), String.valueOf(source) + " Root has no parent");
            } else {
               requireString(bone, "parent", expected.parent());
            }

            requireVector(bone.getAsJsonArray("pivot"), new double[]{expected.x(), expected.y(), expected.z()}, String.valueOf(source) + " " + name + " pivot");

            for(String key : List.of("rotation", "position")) {
               if (bone.has(key)) {
                  requireVector(bone.getAsJsonArray(key), new double[]{0.0D, 0.0D, 0.0D}, String.valueOf(source) + " " + name + " " + key);
               }
            }

            if (bone.has("scale")) {
               requireVector(bone.getAsJsonArray("scale"), new double[]{1.0D, 1.0D, 1.0D}, String.valueOf(source) + " " + name + " scale");
            }

            require(!bone.has("neverRender") || !bone.get("neverRender").getAsBoolean(), String.valueOf(source) + " hidden equipment bone " + name);
         }

         JsonArray cubes = bone.getAsJsonArray("cubes");
         if (cubes != null && !cubes.isEmpty()) {
            require(slots.containsKey(name), String.valueOf(source) + " clothing cubes on unsupported bone " + name);

            for(JsonElement cube : cubes) {
               validateCube(cube.getAsJsonObject(), String.valueOf(source) + " " + name);
            }
         }
      }

      require(found.containsAll(BINDINGS.keySet()), String.valueOf(source) + " missing existing equipment bones or ancestors");
      BakedGeoModel baked = BakedModelFactory.getForNamespace("dragonmaid").constructGeoModel(GeometryTree.fromModel((Model)JsonUtil.GEO_GSON.fromJson(geo, Model.class)));
      HashMap<String, List<GeoCube>> meshes = new HashMap();

      for(GeoBone root : baked.topLevelBones()) {
         collectCubes(root, slots, meshes);
      }

      return Map.copyOf(meshes);
   }

   private static void collectCubes(GeoBone bone, Map<String, Integer> slots, Map<String, List<GeoCube>> result) {
      if (slots.containsKey(bone.getName())) {
         result.put(bone.getName(), List.copyOf(bone.getCubes()));
      }

      for(GeoBone child : bone.getChildBones()) {
         collectCubes(child, slots, result);
      }

   }

   static void validateCube(JsonObject cube, String label) {
      finiteVector(cube.getAsJsonArray("origin"), 3, label + " cube origin");
      JsonArray size = cube.getAsJsonArray("size");
      finiteVector(size, 3, label + " cube size");

      for(JsonElement component : size) {
         require(component.getAsDouble() >= 0.0D, label + " non-negative cube size");
      }

      for(String key : List.of("pivot", "rotation")) {
         if (cube.has(key)) {
            finiteVector(cube.getAsJsonArray(key), 3, label + " cube " + key);
         }
      }

      if (cube.has("inflate")) {
         require(Double.isFinite(cube.get("inflate").getAsDouble()), label + " cube inflate");
      }

      JsonElement uv = cube.get("uv");
      require(uv != null, label + " cube UV");
      if (uv.isJsonArray()) {
         JsonArray box = uv.getAsJsonArray();
         finiteVector(box, 2, label + " box UV");
         double u = box.get(0).getAsDouble();
         double v = box.get(1).getAsDouble();
         double width = Math.floor(size.get(0).getAsDouble());
         double height = Math.floor(size.get(1).getAsDouble());
         double depth = Math.floor(size.get(2).getAsDouble());
         require(u >= 0.0D && v >= 0.0D && u + 2.0D * (width + depth) <= 128.0D && v + depth + height <= 128.0D, label + " box UV bounds");
      } else {
         JsonObject faces = uv.getAsJsonObject();
         require(!faces.keySet().isEmpty() && Set.of("north", "south", "east", "west", "up", "down").containsAll(faces.keySet()), label + " UV face names");

         for(Map.Entry<String, JsonElement> face : faces.entrySet()) {
            JsonObject data = ((JsonElement)face.getValue()).getAsJsonObject();
            JsonArray start = data.getAsJsonArray("uv");
            JsonArray extent = data.getAsJsonArray("uv_size");
            finiteVector(start, 2, label + " " + (String)face.getKey() + " UV");
            finiteVector(extent, 2, label + " " + (String)face.getKey() + " UV size");

            for(int axis = 0; axis < 2; ++axis) {
               double a = start.get(axis).getAsDouble();
               double b = a + extent.get(axis).getAsDouble();
               require(Math.min(a, b) >= 0.0D && Math.max(a, b) <= 128.0D, label + " " + (String)face.getKey() + " signed UV bounds");
            }

            if (data.has("uv_rotation")) {
               double angle = data.get("uv_rotation").getAsDouble();
               require(angle == 0.0D || angle == 90.0D || angle == 180.0D || angle == 270.0D, label + " UV rotation");
            }
         }
      }

   }

   private static JsonObject read(ResourceManager resources, ResourceLocation location) throws IOException {
      InputStreamReader reader = new InputStreamReader(resources.getResourceOrThrow(location).open(), StandardCharsets.UTF_8);

      JsonObject var3;
      try {
         var3 = JsonParser.parseReader(reader).getAsJsonObject();
      } catch (Throwable var6) {
         try {
            reader.close();
         } catch (Throwable var5) {
            var6.addSuppressed(var5);
         }

         throw var6;
      }

      reader.close();
      return var3;
   }

   private static void validatePng(ResourceManager resources, ResourceLocation texture, int width, int height) throws IOException {
      InputStream stream = resources.getResourceOrThrow(texture).open();

      try {
         NativeImage image = NativeImage.read(stream);

         try {
            require(image.getWidth() == width && image.getHeight() == height, String.valueOf(texture) + " PNG must be " + width + "x" + height);
         } catch (Throwable var10) {
            if (image != null) {
               try {
                  image.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (image != null) {
            image.close();
         }
      } catch (Throwable var11) {
         if (stream != null) {
            try {
               stream.close();
            } catch (Throwable var8) {
               var11.addSuppressed(var8);
            }
         }

         throw var11;
      }

      if (stream != null) {
         stream.close();
      }

   }

   private static JsonObject object(JsonObject parent, String key) {
      require(parent.has(key) && parent.get(key).isJsonObject(), "object " + key);
      return parent.getAsJsonObject(key);
   }

   private static ResourceLocation location(JsonObject parent, String key) {
      require(parent.has(key) && parent.get(key).isJsonPrimitive(), "resource " + key);
      ResourceLocation location = new ResourceLocation(parent.get(key).getAsString());
      require("dragonmaid".equals(location.getNamespace()), "service resource namespace " + String.valueOf(location));
      return location;
   }

   private static void finiteVector(JsonArray actual, int count, String label) {
      require(actual != null && actual.size() == count, label);

      for(JsonElement component : actual) {
         require(Double.isFinite(component.getAsDouble()), label + " finite components");
      }

   }

   private static void requireVector(JsonArray actual, double[] expected, String label) {
      finiteVector(actual, expected.length, label);

      for(int axis = 0; axis < expected.length; ++axis) {
         require(actual.get(axis).getAsDouble() == expected[axis], label + " canonical existing rig");
      }

   }

   private static void requireString(JsonObject object, String key, String expected) {
      require(object.has(key) && expected.equals(object.get(key).getAsString()), key + " must be " + expected);
   }

   private static void require(boolean condition, String detail) {
      if (!condition) {
         throw new IllegalArgumentException("Invalid dragon attire: " + detail);
      }
   }

   protected void apply(ServiceArmorResources.Snapshot snapshot, ResourceManager resources, ProfilerFiller profiler) {
      this.current = snapshot;
      ServiceDragonArmorTextures.clearCache();
   }

   public List<GeoCube> forBone(boolean male, String bone) {
      ServiceArmorResources.HumanModel model = (ServiceArmorResources.HumanModel)this.current.human().get(male);
      return model == null ? List.of() : (List)model.cubes().getOrDefault(bone, List.of());
   }

   List<GeoCube> veil() {
      ServiceArmorResources.HumanModel model = (ServiceArmorResources.HumanModel)this.current.human().get(false);
      return model == null ? List.of() : model.veil();
   }

   public int slotForBone(String bone) {
      return this.current.slots().getOrDefault(bone, 0);
   }

   public ResourceLocation humanTexture(boolean male) {
      ServiceArmorResources.HumanModel model = (ServiceArmorResources.HumanModel)this.current.human().get(male);
      if (model == null) {
         throw new IllegalStateException("Missing dragon armor resources: " + String.valueOf(this.contractPath));
      } else {
         return model.texture();
      }
   }

   public ResourceLocation dragonTexture(EntityDragonBase dragon, int inventorySlot) {
      return this.dragonTexture(speciesOf(dragon), inventorySlot);
   }

   ResourceLocation humanoidTailTexture(EntityDragonBase dragon) {
      String species = this.dragonSpecies.size() == 1 ? (String)this.dragonSpecies.get(0) : speciesOf(dragon);
      return this.dragonTexture(species, 4);
   }

   private ResourceLocation dragonTexture(String species, int inventorySlot) {
      if (inventorySlot >= 1 && inventorySlot <= 4) {
         List<ResourceLocation> textures = (List)this.current.dragon().get(species);
         if (textures == null) {
            throw new IllegalStateException("Missing dragon armor resources for " + species + ": " + String.valueOf(this.contractPath));
         } else {
            return (ResourceLocation)textures.get(inventorySlot - 1);
         }
      } else {
         throw new IllegalArgumentException("Dragon armor inventory slot must be 1..4: " + inventorySlot);
      }
   }

   DragonArmorOrnaments.Mesh ornaments(EntityDragonBase dragon) {
      return (DragonArmorOrnaments.Mesh)this.current.ornaments().get(speciesOf(dragon));
   }

   private static String speciesOf(EntityDragonBase dragon) {
      return dragon instanceof EntityIceDragon ? "ice" : (dragon instanceof EntityLightningDragon ? "lightning" : "fire");
   }

   private static record Binding(String parent, double x, double y, double z) {
   }

   private static record HumanModel(ResourceLocation texture, Map<String, List<GeoCube>> cubes, List<GeoCube> veil) {
   }

   static record Snapshot(Map<Boolean, ServiceArmorResources.HumanModel> human, Map<String, Integer> slots, Map<String, List<ResourceLocation>> dragon, Map<String, DragonArmorOrnaments.Mesh> ornaments) {
      static final ServiceArmorResources.Snapshot EMPTY = new ServiceArmorResources.Snapshot(Map.of(), Map.of(), Map.of(), Map.of());
   }
}
