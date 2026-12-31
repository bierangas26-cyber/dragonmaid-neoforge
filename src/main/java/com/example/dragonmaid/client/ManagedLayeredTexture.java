package com.example.dragonmaid.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

final class ManagedLayeredTexture extends AbstractTexture {
   private final List<ManagedLayeredTexture.Layer> layers;
   private ManagedLayeredTexture.PendingImage pending;
   private boolean closed;

   ManagedLayeredTexture(List<ManagedLayeredTexture.Layer> layers) {
      if (layers.isEmpty()) {
         throw new IllegalArgumentException("A layered texture needs a base image");
      } else {
         this.layers = List.copyOf(layers);
      }
   }

   public void load(ResourceManager resources) throws IOException {
      ManagedLayeredTexture.PendingImage next = new ManagedLayeredTexture.PendingImage(this.compose(resources));
      ManagedLayeredTexture.PendingImage previous;
      synchronized(this) {
         if (this.closed) {
            next.close();
            throw new IOException("Service layered texture already closed");
         }

         previous = this.pending;
         this.pending = next;
      }

      if (previous != null) {
         previous.close();
      }

      try {
         if (RenderSystem.isOnRenderThreadOrInit()) {
            this.upload(next);
         } else {
            RenderSystem.recordRenderCall(() -> this.upload(next));
         }

      } catch (Error | RuntimeException var8) {
         synchronized(this) {
            if (this.pending == next) {
               this.pending = null;
            }
         }

         next.close();
         throw var8;
      }
   }

   private NativeImage compose(ResourceManager resources) throws IOException {
      NativeImage base = readLayer(resources, (ManagedLayeredTexture.Layer)this.layers.get(0));
      boolean complete = false;

      NativeImage var15;
      try {
         for(int layer = 1; layer < this.layers.size(); ++layer) {
            NativeImage overlay = readLayer(resources, (ManagedLayeredTexture.Layer)this.layers.get(layer));

            try {
               for(int y = 0; y < Math.min(overlay.getHeight(), base.getHeight()); ++y) {
                  for(int x = 0; x < Math.min(overlay.getWidth(), base.getWidth()); ++x) {
                     base.blendPixel(x, y, overlay.getPixelRGBA(x, y));
                  }
               }
            } catch (Throwable var13) {
               if (overlay != null) {
                  try {
                     overlay.close();
                  } catch (Throwable var12) {
                     var13.addSuppressed(var12);
                  }
               }

               throw var13;
            }

            if (overlay != null) {
               overlay.close();
            }
         }

         complete = true;
         var15 = base;
      } finally {
         if (!complete) {
            base.close();
         }

      }

      return var15;
   }

   private static NativeImage readLayer(ResourceManager resources, ManagedLayeredTexture.Layer layer) throws IOException {
      NativeImage image = null;

      try {
         InputStream stream = resources.getResourceOrThrow(layer.texture()).open();

         try {
            image = NativeImage.read(stream);
            if (layer.color() != 16777215) {
               tintCloth(image, layer.color());
            }
         } catch (Throwable var7) {
            if (stream != null) {
               try {
                  stream.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (stream != null) {
            stream.close();
         }

         return image;
      } catch (RuntimeException | Error | IOException var8) {
         if (image != null) {
            image.close();
         }

         throw var8;
      }
   }

   private static void tintCloth(NativeImage image, int color) {
      int dyeRed = color >> 16 & 255;
      int dyeGreen = color >> 8 & 255;
      int dyeBlue = color & 255;

      for(int y = 0; y < image.getHeight(); ++y) {
         for(int x = 0; x < image.getWidth(); ++x) {
            int pixel = image.getPixelRGBA(x, y);
            int alpha = pixel >>> 24;
            int red = pixel & 255;
            int green = pixel >> 8 & 255;
            int blue = pixel >> 16 & 255;
            if (alpha != 0 && Math.min(red, Math.min(green, blue)) >= 112) {
               int dyedRed = red * dyeRed / 255;
               int dyedGreen = green * dyeGreen / 255;
               int dyedBlue = blue * dyeBlue / 255;
               image.setPixelRGBA(x, y, alpha << 24 | dyedBlue << 16 | dyedGreen << 8 | dyedRed);
            }
         }
      }

   }

   private void upload(ManagedLayeredTexture.PendingImage next) {
      NativeImage image = next.take();
      if (image != null) {
         synchronized(this) {
            try {
               if (!this.closed && this.pending == next) {
                  this.pending = null;
                  RenderSystem.assertOnRenderThreadOrInit();
                  TextureUtil.prepareImage(this.getId(), image.getWidth(), image.getHeight());
                  image.upload(0, 0, 0, false);
                  return;
               }
            } finally {
               image.close();
            }

         }
      }
   }

   public void close() {
      ManagedLayeredTexture.PendingImage canceled;
      synchronized(this) {
         this.closed = true;
         canceled = this.pending;
         this.pending = null;
      }

      if (canceled != null) {
         canceled.close();
      }

   }

   static record Layer(ResourceLocation texture, int color) {
   }

   private static final class PendingImage {
      private NativeImage image;

      PendingImage(NativeImage image) {
         this.image = image;
      }

      synchronized NativeImage take() {
         NativeImage result = this.image;
         this.image = null;
         return result;
      }

      void close() {
         NativeImage owned = this.take();
         if (owned != null) {
            owned.close();
         }

      }
   }
}
