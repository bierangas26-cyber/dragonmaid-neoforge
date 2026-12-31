package com.example.dragonmaid.client;

import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.LoggerFactory;
import java.io.BufferedReader;
import java.util.Map.Entry;
import net.minecraft.server.packs.resources.Resource;

final class ContinuousWingResources extends SimplePreparableReloadListener<Map<ResourceLocation, ContinuousWingMesh>> {
   static final ContinuousWingResources INSTANCE = new ContinuousWingResources();
   private volatile Map<ResourceLocation, ContinuousWingMesh> meshes = Map.of();

   protected Map<ResourceLocation, ContinuousWingMesh> prepare(ResourceManager resources, ProfilerFiller profiler) {
      HashMap<ResourceLocation, ContinuousWingMesh> result = new HashMap<>();

      for (String species : List.of("ice", "fire", "lightning")) {
         for (String sex : List.of("female", "male")) {
            for (int stage = 3; stage <= 5; stage++) {
               ResourceLocation location = ResourceLocation.fromNamespaceAndPath("dragonmaid", "wing_membranes/" + species + "_" + sex + "_" + stage + ".json");
               if (!resources.getResource(location).isEmpty()) {
                  try (InputStream input = resources.getResourceOrThrow(location).open()) {
                     ContinuousWingMesh mesh = ContinuousWingMesh.parse(
                        JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject()
                     );
                     String model = stage > 3
                        ? "dragon_" + species + "_" + sex + "_stage" + stage
                        : (species.equals("ice") && sex.equals("female") ? "dragon_female.sleep" : "dragon_" + species + "_" + sex);
                     ContinuousWingMesh.require(
                        mesh.id.equals(species + "_" + sex + "_" + stage)
                           && mesh.model.equals(ResourceLocation.fromNamespaceAndPath("dragonmaid", "geo/" + model + ".geo.json")),
                        "model identity"
                     );

                     try (InputStream geometry = resources.getResourceOrThrow(mesh.model).open()) {
                        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(geometry.readAllBytes()));
                        ContinuousWingMesh.require(hash.equals(mesh.modelHash), "model resource changed");
                     }

                     result.put(mesh.model, mesh);
                  } catch (Exception var25) {
                     LoggerFactory.getLogger("DragonMaidWings").warn("Keeping original wings for {}: {}", location, var25.toString());
                  }
               }
            }
         }
      }

      for (Entry<ResourceLocation, Resource> entry : resources.listResources(
            "wing_membranes/appearance", id -> id.getNamespace().equals("dragonmaid") && id.getPath().endsWith(".json")
         )
         .entrySet()) {
         ResourceLocation location = entry.getKey();

         try (BufferedReader input = entry.getValue().openAsReader()) {
            boolean shared = location.getPath().matches("wing_membranes/appearance/native_(ice|fire|lightning)_[345]\\.json");
            ContinuousWingMesh mesh = ContinuousWingMesh.parse(JsonParser.parseReader(input).getAsJsonObject(), shared);
            ContinuousWingMesh.require(location.getPath().equals("wing_membranes/appearance/" + mesh.id + ".json"), "profile identity");

            try (InputStream geometry = resources.getResourceOrThrow(mesh.model).open()) {
               String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(geometry.readAllBytes()));
               ContinuousWingMesh.require(hash.equals(mesh.modelHash), "model resource changed");
            }

            result.put(location, mesh);
         } catch (Exception var22) {
            LoggerFactory.getLogger("DragonMaidWings").warn("Keeping original wings for {}: {}", location, var22.toString());
         }
      }

      return Map.copyOf(result);
   }

   protected void apply(Map<ResourceLocation, ContinuousWingMesh> prepared, ResourceManager resources, ProfilerFiller profiler) {
      this.meshes = prepared;
      ContinuousWingRenderType.clear();
   }

   ContinuousWingMesh get(ResourceLocation model) {
      return this.meshes.get(model);
   }
}
