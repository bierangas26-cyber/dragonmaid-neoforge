package com.example.dragonmaid.client;

import com.example.dragonmaid.entity.BuckthornBait;
import com.example.dragonmaid.entity.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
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
public final class BuckthornBaitRenderer extends EntityRenderer<BuckthornBait, BuckthornBaitRenderer.State> {
   private static final Identifier LOCATION = Identifier.fromNamespaceAndPath("dragonmaid", "item/buckthorn_bait");
   private static final StandaloneModelKey<QuadCollection> MODEL = new StandaloneModelKey<>(LOCATION::toString);

   @SubscribeEvent public static void registerModel(RegisterStandalone event) {
      event.register(MODEL, SimpleUnbakedStandaloneModel.quadCollection(LOCATION));
   }

   static final class State extends EntityRenderState { float yaw; }

   private BuckthornBaitRenderer(Context context) {
      super(context);
      shadowRadius = 0.82F;
   }

   @SubscribeEvent public static void register(RegisterRenderers event) {
      event.registerEntityRenderer(ModEntities.BUCKTHORN_BAIT.get(), BuckthornBaitRenderer::new);
   }

   @Override public State createRenderState() { return new State(); }

   @Override public void extractRenderState(BuckthornBait bait, State state, float partial) {
      super.extractRenderState(bait, state, partial);
      state.yaw = bait.getYRot(partial);
   }

   @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
      pose.pushPose();
      pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
      pose.scale(3.25F, 3.25F, 3.25F);
      pose.translate(-0.5, 0.0, -0.5);
      var model = Minecraft.getInstance().getModelManager().getStandaloneModel(MODEL);
      // Bait uses the item atlas, which the block-only wrapper rejects in 26.1.
      collector.submitItem(pose, ItemDisplayContext.NONE, state.lightCoords, OverlayTexture.NO_OVERLAY,
              state.outlineColor, new int[0], model.getAll(), ItemStackRenderState.FoilType.NONE);
      pose.popPose();
      super.submit(state, pose, collector, camera);
   }
}
