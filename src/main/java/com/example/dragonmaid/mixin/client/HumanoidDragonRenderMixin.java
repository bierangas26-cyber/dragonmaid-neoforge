package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.ClientRegistration;
import com.iafenvoy.iceandfire.render.entity.LegacyEntityRenderState;
import com.iafenvoy.iceandfire.render.entity.LegacyMobRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LegacyMobRenderer.class, remap = false)
abstract class HumanoidDragonRenderMixin {
    @Inject(method = "submit(Lcom/iafenvoy/iceandfire/render/entity/LegacyEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void dragonmaid$submit(LegacyEntityRenderState<?> state, PoseStack pose, SubmitNodeCollector collector,
                                   CameraRenderState camera, CallbackInfo ci) {
        if (ClientRegistration.submit(state, pose, collector)) ci.cancel();
    }
}
