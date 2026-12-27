package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Use the humanoid model size without mutating CE's shared renderer or applying dragon age twice. */
@Mixin(value = MobRenderer.class, remap = false)
abstract class HumanoidShadowMixin {
    @Inject(method = "getShadowRadius(Lnet/minecraft/world/entity/Mob;)F", at = @At("HEAD"), cancellable = true)
    private void dragonmaid$humanoidShadow(Mob mob, CallbackInfoReturnable<Float> result) {
        if (mob instanceof DragonBaseEntity dragon && DragonForms.isHumanoid(dragon)) {
            result.setReturnValue(0.4F * DragonForms.modelScale(dragon));
        }
    }
}
