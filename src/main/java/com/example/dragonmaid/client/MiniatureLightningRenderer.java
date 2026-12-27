package com.example.dragonmaid.client;

import com.example.dragonmaid.combat.MiniatureLightningCharge;
import com.example.dragonmaid.entity.ModEntities;
import com.iafenvoy.iceandfire.render.entity.RenderDragonLightningCharge;
import com.iafenvoy.iceandfire.entity.EntityDragonLightningCharge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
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
public final class MiniatureLightningRenderer extends RenderDragonLightningCharge {
   public MiniatureLightningRenderer(EntityRendererProvider.Context context) {
      super(context);
   }

   @SubscribeEvent
   public static void register(EntityRenderersEvent.RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)ModEntities.MINI_LIGHTNING.get(), MiniatureLightningRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.DRAGON_TRIDENT.get(), DragonTridentRenderer::new);
   }

   public void render(EntityDragonLightningCharge shot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      float var10000;
      label12: {
         pose.pushPose();
         if (shot instanceof MiniatureLightningCharge mini) {
            if (mini.enhanced()) {
               var10000 = 0.54F;
               break label12;
            }
         }

         var10000 = 0.32F;
      }

      float scale = var10000;
      pose.scale(scale, scale, scale);
      super.render(shot, yaw, partial, pose, buffers, light);
      pose.popPose();
   }
}
