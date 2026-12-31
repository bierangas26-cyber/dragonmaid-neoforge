package com.example.dragonmaid.client;

import com.example.dragonmaid.block.RecallAltarBlockEntity;
import com.example.dragonmaid.recall.RecallContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

@EventBusSubscriber(
   modid = "dragonmaid",
   value = {Dist.CLIENT}
)
public final class RecallAltarRenderer implements BlockEntityRenderer<RecallAltarBlockEntity, RecallAltarRenderer.State> {
   private static final Identifier LOCATION = Identifier.fromNamespaceAndPath("dragonmaid", "block/dragon_recall_altar_gem");
   private static final StandaloneModelKey<BlockStateModelPart> MODEL = new StandaloneModelKey<>(LOCATION::toString);

   @SubscribeEvent public static void registerModel(RegisterStandalone event) {
      event.register(MODEL, SimpleUnbakedStandaloneModel.simpleModelWrapper(LOCATION));
   }

   static final class State extends BlockEntityRenderState { float height, yaw; }

   @SuppressWarnings("unchecked")
   @SubscribeEvent public static void registerRenderer(RegisterRenderers event) {
      event.registerBlockEntityRenderer((net.minecraft.world.level.block.entity.BlockEntityType<RecallAltarBlockEntity>) RecallContent.ALTAR_ENTITY.get(), context -> new RecallAltarRenderer());
   }

   @Override public State createRenderState() { return new State(); }

   @Override public void extractRenderState(RecallAltarBlockEntity altar, State state, float partial,
                                           Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
      BlockEntityRenderer.super.extractRenderState(altar, state, partial, camera, breaking);
      state.height = altar.gemHeight(partial);
      state.yaw = altar.gemYaw(partial);
   }

   @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
      pose.pushPose();
      pose.translate(0.5, state.height, 0.5);
      pose.mulPose(Axis.YP.rotation(-state.yaw - (float)(Math.PI / 2)));
      pose.translate(-0.5, -0.803125F, -0.5);
      var model = Minecraft.getInstance().getModelManager().getStandaloneModel(MODEL);
      collector.submitBlockModel(pose, Sheets.cutoutBlockSheet(), List.of(model), new int[0], state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
      pose.popPose();
   }
}
