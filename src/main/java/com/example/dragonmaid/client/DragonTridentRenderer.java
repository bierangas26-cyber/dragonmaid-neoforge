package com.example.dragonmaid.client;

import com.example.dragonmaid.entity.DragonTridentFlight;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.iceandfire.render.entity.TideTridentEntityRenderer;
import com.iafenvoy.iceandfire.render.model.TideTridentModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.ThrownTridentRenderer;
import net.minecraft.client.renderer.entity.state.ThrownTridentRenderState;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class DragonTridentRenderer extends ThrownTridentRenderer {
   private final TideTridentModel tide = new TideTridentModel();
   private final ItemModelResolver items;

   private static final class State extends ThrownTridentRenderState {
      boolean tide;
      final ItemStackRenderState display = new ItemStackRenderState();
   }

   DragonTridentRenderer(Context context) {
      super(context);
      items = context.getItemModelResolver();
   }

   @Override public ThrownTridentRenderState createRenderState() { return new State(); }

   @Override public void extractRenderState(ThrownTrident shot, ThrownTridentRenderState base, float partial) {
      super.extractRenderState(shot, base, partial);
      State state = (State)base;
      ItemStack stack = shot instanceof DragonTridentFlight flight ? flight.displayStack() : ItemStack.EMPTY;
      state.tide = stack.is(IafItems.TIDE_TRIDENT.get());
      state.display.clear();
      if (!state.tide && !stack.isEmpty() && !stack.is(Items.TRIDENT)) {
         items.updateForNonLiving(state.display, stack, ItemDisplayContext.NONE, shot);
      }
   }

   @Override public void submit(ThrownTridentRenderState base, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
      State state = (State)base;
      if (!state.tide && state.display.isEmpty()) {
         super.submit(state, pose, collector, camera);
         return;
      }
      pose.pushPose();
      try {
         pose.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0F));
         pose.mulPose(Axis.ZP.rotationDegrees(state.xRot + 90.0F));
         if (state.tide) {
            var type = RenderTypes.entityCutout(TideTridentEntityRenderer.TRIDENT);
            SubmitNodeCollector.CustomGeometryRenderer geometry = (matrix, sink) -> {
               PoseStack stack = new PoseStack();
               stack.last().set(matrix);
               tide.renderToBuffer(stack, sink, state.lightCoords, OverlayTexture.NO_OVERLAY, -1);
            };
            collector.submitCustomGeometry(pose, type, geometry);
            if (state.isFoil) collector.order(1).submitCustomGeometry(pose, ItemFeatureRenderer.getFoilRenderType(type, false), geometry);
         } else {
            if (!state.display.usesBlockLight()) pose.mulPose(Axis.ZP.rotationDegrees(-135.0F));
            state.display.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
         }
      } finally {
         pose.popPose();
      }
   }
}
