package com.example.dragonmaid.client;

import com.example.dragonmaid.block.RecallAltarBlockEntity;
import com.example.dragonmaid.recall.RecallContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "dragonmaid",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class RecallAltarRenderer implements BlockEntityRenderer<RecallAltarBlockEntity> {
   private static final ResourceLocation GEM_MODEL = new ResourceLocation("dragonmaid", "block/dragon_recall_altar_gem");
   private static final float GEM_PIVOT_Y = 0.803125F;
   private final BlockRenderDispatcher blocks;

   private RecallAltarRenderer(BlockEntityRendererProvider.Context context) {
      this.blocks = context.getBlockRenderDispatcher();
   }

   @SubscribeEvent
   public static void registerModel(ModelEvent.RegisterAdditional event) {
      event.register(GEM_MODEL);
   }

   @SubscribeEvent
   public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
      event.registerBlockEntityRenderer((BlockEntityType)RecallContent.ALTAR_ENTITY.get(), RecallAltarRenderer::new);
   }

   public void render(RecallAltarBlockEntity altar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      BakedModel model = this.blocks.getBlockModelShaper().getModelManager().getModel(GEM_MODEL);
      pose.pushPose();
      pose.translate(0.5D, (double)altar.gemHeight(partialTick), 0.5D);
      pose.mulPose(Axis.YP.rotation(-altar.gemYaw(partialTick) - ((float)Math.PI / 2F)));
      pose.translate(-0.5D, (double)-0.803125F, -0.5D);
      this.blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.solidBlockSheet()), (BlockState)null, model, 1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, (RenderType)null);
      pose.popPose();
   }
}
