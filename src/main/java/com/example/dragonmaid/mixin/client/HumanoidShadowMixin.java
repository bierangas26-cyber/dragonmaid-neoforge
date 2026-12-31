package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.render.entity.DragonBaseEntityRenderer;
import com.iafenvoy.iceandfire.render.entity.LegacyEntityRenderState;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Use the humanoid model size without mutating CE's shared renderer or applying dragon age twice. */
@Mixin(value = DragonBaseEntityRenderer.class, remap = false)
abstract class HumanoidShadowMixin {
    @Inject(method = "getShadowRadius(Lcom/iafenvoy/iceandfire/render/entity/LegacyEntityRenderState;)F", at = @At("HEAD"), cancellable = true)
    private void dragonmaid$humanoidShadow(LegacyEntityRenderState<?> state, CallbackInfoReturnable<Float> result) {
        if (state.entity instanceof DragonBaseEntity dragon && DragonForms.isHumanoid(dragon)) {
            result.setReturnValue(0.4F * DragonForms.modelScale(dragon));
        }
    }
}
