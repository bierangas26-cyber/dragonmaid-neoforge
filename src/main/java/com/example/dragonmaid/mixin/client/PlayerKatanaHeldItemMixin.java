package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.HumanoidRidingPose;
import com.example.dragonmaid.client.PlayerKatanaGrip;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class PlayerKatanaHeldItemMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void dragonmaid$renderKatanaGrip(ArmedEntityRenderState state, ItemStackRenderState item,
            ItemStack stack, HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (state instanceof AvatarRenderState avatar && arm == avatar.mainArm && !stack.isEmpty()
                && ((ItemInHandLayer<?, ?>)(Object)this).getParentModel() instanceof PlayerModel model) {
            var player = HumanoidRidingPose.player(avatar);
            if (player != null && PlayerKatanaGrip.render(model, player, stack, arm, pose, collector, light)) {
                ci.cancel();
            }
        }
    }
}
