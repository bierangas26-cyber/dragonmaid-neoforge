package com.example.dragonmaid.client;

import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.LoggerFactory;

final class ContinuousWingResources extends SimplePreparableReloadListener<Map<ResourceLocation, ContinuousWingMesh>> {
   static final ContinuousWingResources INSTANCE = new ContinuousWingResources();
   private volatile Map<ResourceLocation, ContinuousWingMesh> meshes = Map.of();

   ContinuousWingResources() {
   }

   protected Map<ResourceLocation, ContinuousWingMesh> prepare(ResourceManager resources, ProfilerFiller profiler) {
      HashMap<ResourceLocation, ContinuousWingMesh> result = new HashMap();

      for(String species : List.of("ice", "fire", "lightning")) {
         for(String sex : List.of("female", "male")) {
            for(int stage = 3; stage <= 5; ++stage) {
               ResourceLocation location = new ResourceLocation("dragonmaid", "wing_membranes/" + species + "_" + sex + "_" + stage + ".json");
               if (!resources.getResource(location).isEmpty()) {
                  try {
                     InputStream input = resources.getResourceOrThrow(location).open();

                     try {
                        ContinuousWingMesh mesh = ContinuousWingMesh.parse(JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject());
                        String model = stage > 3 ? "dragon_" + species + "_" + sex + "_stage" + stage : (species.equals("ice") && sex.equals("female") ? "dragon_female.sleep" : "dragon_" + species + "_" + sex);
                        ContinuousWingMesh.require(mesh.id.equals(species + "_" + sex + "_" + stage) && mesh.model.equals(new ResourceLocation("dragonmaid", "geo/" + model + ".geo.json")), "model identity");
                        InputStream geometry = resources.getResourceOrThrow(mesh.model).open();

                        try {
                           String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(geometry.readAllBytes()));
                           ContinuousWingMesh.require(hash.equals(mesh.modelHash), "model resource changed");
                        } catch (Throwable var23) {
                           if (geometry != null) {
                              try {
                                 geometry.close();
                              } catch (Throwable var19) {
                                 var23.addSuppressed(var19);
                              }
                           }

                           throw var23;
                        }

                        if (geometry != null) {
                           geometry.close();
                        }

                        result.put(mesh.model, mesh);
                     } catch (Throwable var24) {
                        if (input != null) {
                           try {
                              input.close();
                           } catch (Throwable var18) {
                              var24.addSuppressed(var18);
                           }
                        }

                        throw var24;
                     }

                     if (input != null) {
                        input.close();
                     }
                  } catch (Exception var25) {
                     LoggerFactory.getLogger("DragonMaidWings").warn("Keeping original wings for {}: {}", location, var25.toString());
                  }
               }
            }
         }
      }

      for(Map.Entry<ResourceLocation, Resource> entry : resources.listResources("wing_membranes/appearance", (id) -> id.getNamespace().equals("dragonmaid") && id.getPath().endsWith(".json")).entrySet()) {
         ResourceLocation location = (ResourceLocation)entry.getKey();

         try {
            BufferedReader input = ((Resource)entry.getValue()).openAsReader();

            try {
               boolean shared = location.getPath().matches("wing_membranes/appearance/native_(ice|fire|lightning)_[345]\\.json");
               ContinuousWingMesh mesh = ContinuousWingMesh.parse(JsonParser.parseReader(input).getAsJsonObject(), shared);
               ContinuousWingMesh.require(location.getPath().equals("wing_membranes/appearance/" + mesh.id + ".json"), "profile identity");
               InputStream geometry = resources.getResourceOrThrow(mesh.model).open();

               try {
                  String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(geometry.readAllBytes()));
                  ContinuousWingMesh.require(hash.equals(mesh.modelHash), "model resource changed");
               } catch (Throwable var20) {
                  if (geometry != null) {
                     try {
                        geometry.close();
                     } catch (Throwable var17) {
                        var20.addSuppressed(var17);
                     }
                  }

                  throw var20;
               }

               if (geometry != null) {
                  geometry.close();
               }

               result.put(location, mesh);
            } catch (Throwable var21) {
               if (input != null) {
                  try {
                     input.close();
                  } catch (Throwable var16) {
                     var21.addSuppressed(var16);
                  }
               }

               throw var21;
            }

            if (input != null) {
               input.close();
            }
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
      return (ContinuousWingMesh)this.meshes.get(model);
   }
}
