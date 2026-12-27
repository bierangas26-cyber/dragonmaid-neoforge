package com.example.dragonmaid.client;

import com.example.dragonmaid.entity.ModEntities;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "dragonmaid",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class ReinforcedHornRendering {
   private ReinforcedHornRendering() {
   }

   @SubscribeEvent
   public static void register(EntityRenderersEvent.RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)ModEntities.REINFORCED_HORN.get(), ItemEntityRenderer::new);
   }
}
