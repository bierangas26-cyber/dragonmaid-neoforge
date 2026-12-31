package com.example.dragonmaid.client;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/** Vanilla limb sampling for the companion's procedural swim, walk and attack poses. */
final class HumanoidDragonRenderer extends HumanoidModel<HumanoidRenderState> {
    float attackTime;
    float swimAmount;
    HumanoidDragonRenderer(Context context, boolean slim) {
        super(context.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER));
    }

    void setupAnim(DragonBaseEntity dragon, float limb, float amount, float age, float yaw, float pitch) {
        var state = new HumanoidRenderState();
        state.isPassenger = dragon.isPassenger();
        state.isCrouching = !state.isPassenger && dragon.isCrouching();
        state.isVisuallySwimming = dragon.isVisuallySwimming();
        state.mainArm = dragon.getMainArm();
        state.attackTime = attackTime;
        state.swimAmount = swimAmount;
        state.walkAnimationPos = limb;
        state.walkAnimationSpeed = amount;
        state.ageInTicks = age;
        state.yRot = yaw;
        state.xRot = pitch;
        super.setupAnim(state);
    }
}
