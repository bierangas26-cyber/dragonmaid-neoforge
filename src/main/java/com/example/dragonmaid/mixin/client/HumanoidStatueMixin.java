package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.HumanoidStatueRenderer;
import com.iafenvoy.iceandfire.entity.StoneStatueEntity;
import com.iafenvoy.iceandfire.render.entity.StoneStatueEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.example.dragonmaid.client.DragonGeometry;
import com.iafenvoy.iceandfire.render.entity.LegacyEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(remap = false, value = {StoneStatueEntityRenderer.class})
public abstract class HumanoidStatueMixin {
    public HumanoidStatueMixin() {
    }

    @Inject(remap = false, method = {"submit(Lcom/iafenvoy/iceandfire/render/entity/LegacyEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"},
        at = {@At("HEAD")},
        cancellable = true)
    private void dragonmaid$humanStoneModel(
        LegacyEntityRenderState<StoneStatueEntity> state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci
    ) {
        try (DragonGeometry buffers = new DragonGeometry(collector)) {
            if (HumanoidStatueRenderer.render(state.entity, state.entity.getYRot(state.partialTick), state.partialTick, pose, buffers, state.lightCoords)) {
                ci.cancel();
            }
        }
    }
}
