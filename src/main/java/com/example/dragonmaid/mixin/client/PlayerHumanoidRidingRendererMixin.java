package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.HumanoidRidingPose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class PlayerHumanoidRidingRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
        at = @At("HEAD"), cancellable = true)
    private void dragonmaid$ridingBasis(AvatarRenderState state, PoseStack pose, float yaw, float scale, CallbackInfo ci) {
        var player = HumanoidRidingPose.player(state);
        if (player != null && HumanoidRidingPose.placePlayer(player, pose, state.partialTick)) {
            ci.cancel();
        }
    }
}
