package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.HumanoidRidingPose;
import com.example.dragonmaid.client.PlayerKatanaPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerKatanaModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void dragonmaid$animateKatana(AvatarRenderState state, CallbackInfo ci) {
        var player = HumanoidRidingPose.player(state);
        if (player != null) {
            PlayerKatanaPose.apply((PlayerModel)(Object)this, player, state);
        }
    }
}
