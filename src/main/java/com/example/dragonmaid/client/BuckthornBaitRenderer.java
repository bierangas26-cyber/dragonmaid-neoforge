package com.example.dragonmaid.client;

import net.minecraft.client.resources.model.ModelResourceLocation;
import com.example.dragonmaid.entity.BuckthornBait;
import com.example.dragonmaid.entity.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "dragonmaid",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class BuckthornBaitRenderer extends EntityRenderer<BuckthornBait> {
   private static final ModelResourceLocation MODEL = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("dragonmaid", "item/buckthorn_bait"));
   private final BlockRenderDispatcher blocks;

   private BuckthornBaitRenderer(Context context) {
      super(context);
      this.blocks = context.getBlockRenderDispatcher();
      this.shadowRadius = 0.82F;
   }

   @SubscribeEvent
   public static void register(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)ModEntities.BUCKTHORN_BAIT.get(), BuckthornBaitRenderer::new);
   }

   @SubscribeEvent
   public static void registerModel(RegisterAdditional event) {
      event.register(MODEL);
   }

   public void render(BuckthornBait bait, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
      pose.pushPose();
      pose.mulPose(Axis.YP.rotationDegrees(-yaw));
      pose.scale(3.25F, 3.25F, 3.25F);
      pose.translate(-0.5, 0.0, -0.5);
      BakedModel model = this.blocks.getBlockModelShaper().getModelManager().getModel(MODEL);
      this.blocks
         .getModelRenderer()
         .renderModel(
            pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1.0F, 1.0F, 1.0F, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null
         );
      pose.popPose();
      super.render(bait, yaw, partialTick, pose, buffers, light);
   }

   public ResourceLocation getTextureLocation(BuckthornBait entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
