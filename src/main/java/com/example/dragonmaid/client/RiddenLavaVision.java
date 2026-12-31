package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.KnowledgeSupport;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent.OverlayType;
import net.neoforged.neoforge.client.event.ViewportEvent.RenderFog;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class RiddenLavaVision {
   private RiddenLavaVision() {
   }

   @SubscribeEvent
   public static void improveLavaFog(RenderFog event) {
      Camera camera = event.getCamera();
      if (event.getType() == FogType.LAVA && protectedRider(camera)) {
         event.setNearPlaneDistance(Math.max(event.getNearPlaneDistance(), 1.0F));
         event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), 12.0F));
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void clearFireOverlay(RenderBlockScreenEffectEvent event) {
      if (event.getOverlayType() == OverlayType.FIRE) {
         Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
         if (camera.getEntity() == event.getPlayer() && camera.getFluidInCamera() == FogType.LAVA && protectedRider(camera)) {
            event.setCanceled(true);
         }
      }
   }

   private static boolean protectedRider(Camera camera) {
      if (camera.getEntity() instanceof LocalPlayer player
         && player.getVehicle() instanceof DragonBaseEntity dragon
         && KnowledgeSupport.hasRiddenFireProtection(dragon, player)) {
         return true;
      }

      return false;
   }
}
