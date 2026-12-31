package com.example.dragonmaid.client;

import com.example.dragonmaid.item.ServiceDragonArmorItem;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.google.common.hash.HashCode;
import com.google.common.hash.Hasher;
import com.google.common.hash.Hashing;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import com.iafenvoy.iceandfire.item.armor.ItemDragonArmor;

public final class ServiceDragonArmorTextures {
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final int CACHE_CAPACITY = 96;
   private static final long IDLE_NANOS = TimeUnit.SECONDS.toNanos(120L);
   private static final long MAINTENANCE_NANOS = TimeUnit.SECONDS.toNanos(1L);
   private static final Set<ResourceLocation> RETIRED = new LinkedHashSet();
   private static final IdleResourceCache<List<ManagedLayeredTexture.Layer>, ResourceLocation> CACHE = new IdleResourceCache<>(96, IDLE_NANOS, RETIRED::add);
   private static long nextMaintenance;
   private static long generation;
   private static boolean renderingFrame;

   private ServiceDragonArmorTextures() {
   }

   public static boolean hasCustomArmor(EntityDragonBase dragon) {
      if (dragon.dragonInventory == null) {
         return false;
      } else {
         for(EquipmentSlot slot : SLOTS) {
            if (ServiceDragonArmorItem.styleOf(dragon.getItemBySlot(slot), dragon) != null) {
               return true;
            }
         }

         return false;
      }
   }

   public static ResourceLocation texture(EntityDragonBase dragon) {
      RenderSystem.assertOnRenderThread();
      ArrayList<ManagedLayeredTexture.Layer> layers = new ArrayList(SLOTS.length);

      for(int i = 0; i < SLOTS.length; ++i) {
         ItemStack stack = dragon.getItemBySlot(SLOTS[i]);
         ServiceDragonArmorItem.Style style = ServiceDragonArmorItem.styleOf(stack, dragon);
         ResourceLocation texture;
         if (style != null) {
            texture = ServiceArmorResources.of(style).dragonTexture(dragon, i + 1);
         } else {
            ItemStack armorStack = dragon.getItemBySlot(SLOTS[i]);
            ResourceLocation armorTexture = armorStack.getItem() instanceof ItemDragonArmor itemDragonArmor ? itemDragonArmor.type.getTexture(SLOTS[i]) : null;
            if (armorTexture == null) {
               continue;
            }

            texture = armorTexture;
         }

         layers.add(new ManagedLayeredTexture.Layer(texture, ServiceDragonArmorItem.dyeColor(stack)));
      }

      return composite(List.copyOf(layers));
   }

   static ResourceLocation dyedTexture(ResourceLocation texture, ItemStack armor) {
      int color = ServiceDragonArmorItem.dyeColor(armor);
      return color == 16777215 ? texture : composite(List.of(new ManagedLayeredTexture.Layer(texture, color)));
   }

   private static ResourceLocation composite(List<ManagedLayeredTexture.Layer> key) {
      RenderSystem.assertOnRenderThread();
      return (ResourceLocation)CACHE.get(key, System.nanoTime(), () -> {
         Hasher hasher = Hashing.sha256().newHasher();

         for(ManagedLayeredTexture.Layer layer : key) {
            hasher.putString(layer.texture().toString(), StandardCharsets.UTF_8).putByte((byte)0).putInt(layer.color());
         }

         HashCode digest = hasher.hash();
         ResourceLocation location = new ResourceLocation("dragonmaid", "service_armor/composite/" + Long.toUnsignedString(generation, 16) + "/" + String.valueOf(digest));
         if (!RETIRED.remove(location)) {
            Minecraft.getInstance().getTextureManager().register(location, new ManagedLayeredTexture(key));
         }

         return location;
      });
   }

   static void beginFrame() {
      renderingFrame = true;
   }

   static void endFrame() {
      renderingFrame = false;
      releaseRetired();
   }

   static void tick() {
      long now = System.nanoTime();
      if (nextMaintenance == 0L || now - nextMaintenance >= 0L) {
         nextMaintenance = now + MAINTENANCE_NANOS;
         CACHE.evictIdle(now);
         if (!renderingFrame) {
            releaseRetired();
         }

      }
   }

   static void clearCache() {
      Runnable clear = () -> {
         CACHE.clear();
         ++generation;
         nextMaintenance = 0L;
         if (!renderingFrame) {
            releaseRetired();
         }

      };
      if (RenderSystem.isOnRenderThread()) {
         clear.run();
      } else {
         RenderSystem.recordRenderCall(clear::run);
      }

   }

   private static void releaseRetired() {
      RenderSystem.assertOnRenderThread();
      TextureManager textures = Minecraft.getInstance().getTextureManager();
      RETIRED.forEach(textures::release);
      RETIRED.clear();
   }
}
