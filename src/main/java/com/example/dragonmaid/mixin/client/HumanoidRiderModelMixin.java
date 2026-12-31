package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.HumanoidRidingPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The model resets at the start of every setupAnim call, including deferred submissions.
// Apply the rider last. Hat, sleeves, pants and jacket inherit their parent transforms.
@Mixin(value = PlayerModel.class, priority = 900)
abstract class HumanoidRiderModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void dragonmaid$applyRider(AvatarRenderState state, CallbackInfo ci) {
        var player = HumanoidRidingPose.player(state);
        if (player != null) {
            HumanoidRidingPose.animatePlayer((PlayerModel)(Object)this, player, state.partialTick);
        }
    }
}
