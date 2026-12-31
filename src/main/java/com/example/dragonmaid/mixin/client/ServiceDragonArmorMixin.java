package com.example.dragonmaid.mixin.client;

import net.minecraft.client.renderer.rendertype.RenderTypes;

import com.example.dragonmaid.client.DragonArmorOrnaments;
import com.example.dragonmaid.client.ServiceDragonArmorTextures;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.render.entity.feature.DragonArmorFeatureRenderer;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.example.dragonmaid.client.DragonGeometry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DragonArmorFeatureRenderer.class, remap = false)
public abstract class ServiceDragonArmorMixin {
    @Shadow @Final private TabulaModel<DragonBaseEntity> model;

    @Inject(method = "submit(Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;II)V",
            at = @At("HEAD"), cancellable = true)
    private void dragonmaid$serviceArmor(DragonBaseEntity dragon, float partial, PoseStack pose,
                                         SubmitNodeCollector collector, CameraRenderState camera, int light,
                                         int outline, CallbackInfo callback) {
        if (!ServiceDragonArmorTextures.hasCustomArmor(dragon)) return;
        Identifier texture = ServiceDragonArmorTextures.texture(dragon);
        if (texture == null) return;
        try (DragonGeometry buffers = new DragonGeometry(collector)) {
            model.renderToBuffer(pose, buffers.getBuffer(RenderTypes.entityCutout(texture)), light, OverlayTexture.NO_OVERLAY, -1);
            DragonArmorOrnaments.render(dragon, model, pose, buffers, light);
        }
        callback.cancel();
    }
}
