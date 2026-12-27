package com.example.dragonmaid.client;

import com.example.dragonmaid.mixin.client.StatueCompositeRenderTypeAccessor;
import com.example.dragonmaid.mixin.client.StatueCompositeStateAccessor;
import com.example.dragonmaid.mixin.client.StatueTextureStateInvoker;
import com.iafenvoy.iceandfire.registry.IafRenderLayers;
import com.google.common.hash.Hashing;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class HumanoidStatueMaterials {
   private static final int CAPACITY = 96;
   private static final Map<HumanoidStatueMaterials.Key, HumanoidStatueMaterials.Material> CACHE = new LinkedHashMap(16, 0.75F, true);
   private static final Map<HumanoidStatueMaterials.Key, HumanoidStatueMaterials.Material> RETIRED = new LinkedHashMap();
   private static final Map<RenderType, Optional<ResourceLocation>> SOURCES = new LinkedHashMap(16, 0.75F, true);
   private static final Map<ResourceLocation, RenderType> PLAIN = new LinkedHashMap(16, 0.75F, true);
   private static long generation;
   private static boolean renderingFrame;

   private HumanoidStatueMaterials() {
   }

   public static MultiBufferSource wrap(MultiBufferSource buffers, ResourceLocation material) {
      return (requested) -> {
         RenderType var10001;
         if (requested instanceof ContinuousWingRenderType wing) {
            var10001 = ContinuousWingRenderType.of(resolve(wing.original, material));
         } else {
            var10001 = resolve(requested, material);
         }

         return buffers.getBuffer(var10001);
      };
   }

   public static void beginFrame() {
      renderingFrame = true;
   }

   public static void endFrame() {
      renderingFrame = false;
      releaseRetired();
   }

   public static void clear() {
      if (!RenderSystem.isOnRenderThreadOrInit()) {
         RenderSystem.recordRenderCall(HumanoidStatueMaterials::clear);
      } else {
         RETIRED.putAll(CACHE);
         CACHE.clear();
         SOURCES.clear();
         PLAIN.clear();
         ++generation;
         if (!renderingFrame) {
            releaseRetired();
         }

      }
   }

   private static RenderType resolve(RenderType requested, ResourceLocation material) {
      RenderSystem.assertOnRenderThreadOrInit();
      Optional<ResourceLocation> source = (Optional)SOURCES.get(requested);
      if (source == null) {
         source = sourceTexture(requested);
         SOURCES.put(requested, source);
         trim(SOURCES);
      }

      if (source.isEmpty()) {
         return plain(material);
      } else {
         HumanoidStatueMaterials.Key key = new HumanoidStatueMaterials.Key((ResourceLocation)source.get(), material, generation);
         HumanoidStatueMaterials.Material found = (HumanoidStatueMaterials.Material)CACHE.get(key);
         if (found != null) {
            return found.renderType();
         } else {
            found = (HumanoidStatueMaterials.Material)RETIRED.remove(key);
            if (found == null) {
               found = compose(key);
            }

            CACHE.put(key, found);

            while(CACHE.size() > 96) {
               Iterator<Map.Entry<HumanoidStatueMaterials.Key, HumanoidStatueMaterials.Material>> oldest = CACHE.entrySet().iterator();
               Map.Entry<HumanoidStatueMaterials.Key, HumanoidStatueMaterials.Material> entry = (Map.Entry)oldest.next();
               oldest.remove();
               RETIRED.put((HumanoidStatueMaterials.Key)entry.getKey(), (HumanoidStatueMaterials.Material)entry.getValue());
            }

            return found.renderType();
         }
      }
   }

   private static Optional<ResourceLocation> sourceTexture(RenderType requested) {
      if (requested instanceof StatueCompositeRenderTypeAccessor composite) {
         try {
            StatueCompositeStateAccessor state = (StatueCompositeStateAccessor)(Object)composite.dragonmaid$statueCompositeState();
            StatueTextureStateInvoker texture = (StatueTextureStateInvoker)state.dragonmaid$statueTextureState();
            return texture.dragonmaid$statueCutoutTexture();
         } catch (RuntimeException var4) {
            return Optional.empty();
         }
      } else {
         return Optional.empty();
      }
   }

   private static HumanoidStatueMaterials.Material compose(HumanoidStatueMaterials.Key key) {
      NativeImage result = null;
      DynamicTexture texture = null;

      HumanoidStatueMaterials.Material material;
      try {
         NativeImage source = read(key.source());

         HumanoidStatueMaterials.Material var28;
         try {
            NativeImage materialR244 = read(key.material());

            try {
               result = new NativeImage(source.getWidth(), source.getHeight(), false);

               for(int y = 0; y < result.getHeight(); ++y) {
                  for(int x = 0; x < result.getWidth(); ++x) {
                     int surface = materialR244.getPixelRGBA(x % materialR244.getWidth(), y % materialR244.getHeight());
                     int alpha = (source.getPixelRGBA(x, y) >>> 24) * (surface >>> 24) / 255;
                     result.setPixelRGBA(x, y, surface & 16777215 | alpha << 24);
                  }
               }

               String digest = Hashing.sha256().hashString(String.valueOf(key.source()) + "\n" + String.valueOf(key.material()), StandardCharsets.UTF_8).toString();
               ResourceLocation runtime = new ResourceLocation("dragonmaid", "statue_material/" + Long.toUnsignedString(key.generation(), 16) + "/" + digest);
               RenderType renderType = materialType(runtime, key.material());
               texture = new DynamicTexture(result);
               result = null;
               Minecraft.getInstance().getTextureManager().register(runtime, texture);
               texture = null;
               var28 = new HumanoidStatueMaterials.Material(runtime, renderType);
            } catch (Throwable var18) {
               if (materialR244 != null) {
                  try {
                     materialR244.close();
                  } catch (Throwable var17) {
                     var18.addSuppressed(var17);
                  }
               }

               throw var18;
            }

            if (materialR244 != null) {
               materialR244.close();
            }
         } catch (Throwable var19) {
            if (source != null) {
               try {
                  source.close();
               } catch (Throwable var16) {
                  var19.addSuppressed(var16);
               }
            }

            throw var19;
         }

         if (source != null) {
            source.close();
         }

         return var28;
      } catch (RuntimeException | IOException var20) {
         material = new HumanoidStatueMaterials.Material((ResourceLocation)null, plain(key.material()));
      } finally {
         if (texture != null) {
            texture.close();
         }

         if (result != null) {
            result.close();
         }

      }

      return material;
   }

   private static NativeImage read(ResourceLocation location) throws IOException {
      NativeImage image = null;

      try {
         InputStream input = Minecraft.getInstance().getResourceManager().getResourceOrThrow(location).open();

         NativeImage var3;
         try {
            image = NativeImage.read(input);
            var3 = image;
         } catch (Throwable var6) {
            if (input != null) {
               try {
                  input.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (input != null) {
            input.close();
         }

         return var3;
      } catch (RuntimeException | IOException var7) {
         if (image != null) {
            image.close();
         }

         throw var7;
      }
   }

   private static RenderType plain(ResourceLocation material) {
      RenderType found = (RenderType)PLAIN.get(material);
      if (found == null) {
         found = materialType(material, material);
         PLAIN.put(material, found);
         trim(PLAIN);
      }

      return found;
   }

   private static RenderType materialType(ResourceLocation texture, ResourceLocation material) {
      return material.getPath().contains("destroy_stage_") ? IafRenderLayers.getStoneCrackRenderType(texture) : RenderType.entityCutoutNoCull(texture);
   }

   private static void releaseRetired() {
      if (!RenderSystem.isOnRenderThreadOrInit()) {
         RenderSystem.recordRenderCall(HumanoidStatueMaterials::releaseRetired);
      } else {
         for(HumanoidStatueMaterials.Material entry : RETIRED.values()) {
            if (entry.runtimeTexture() != null) {
               Minecraft.getInstance().getTextureManager().release(entry.runtimeTexture());
            }
         }

         RETIRED.clear();
      }
   }

   private static <K, V> void trim(Map<K, V> cache) {
      while(cache.size() > 96) {
         Iterator<K> oldest = cache.keySet().iterator();
         oldest.next();
         oldest.remove();
      }

   }

   private static record Key(ResourceLocation source, ResourceLocation material, long generation) {
   }

   private static record Material(ResourceLocation runtimeTexture, RenderType renderType) {
   }
}
