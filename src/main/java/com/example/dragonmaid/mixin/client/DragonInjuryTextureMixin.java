package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.render.texture.DragonTextureProvider;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DragonTextureProvider.class, remap = false)
public abstract class DragonInjuryTextureMixin {
    @Inject(method = "getTextureByEntity", at = @At("HEAD"), cancellable = true)
    private void dragonmaid$injurySkin(DragonBaseEntity dragon, CallbackInfoReturnable<ResourceLocation> cir) {
        if (dragon.getDeathStage() == 0 && dragon.getDragonStage() == 1 && HumanoidLife.isInjured(dragon)) {
            cir.setReturnValue(((DragonTextureProvider)(Object)this).getSleepTexture(1));
        }
    }
}
