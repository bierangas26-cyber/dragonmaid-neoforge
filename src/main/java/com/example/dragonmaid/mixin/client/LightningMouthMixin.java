package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.ClientMouthEffects;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.particle.LightningBoltData;
import com.iafenvoy.iceandfire.particle.LightningBoltData.SpawnFunction;
import com.iafenvoy.iceandfire.render.entity.RenderLightningDragon;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({RenderLightningDragon.class})
public abstract class LightningMouthMixin {
   @Unique
   private static final LightningBoltData.BoltRenderInfo dragonmaid$DISTANT_BOLT = new LightningBoltData.BoltRenderInfo(0.5F, 0.25F, 0.06F, 0.1F, new Vector4f(0.7F, 0.45F, 0.89F, 0.8F), 0.8F);
   @Unique
   private static final LightningBoltData.SpawnFunction dragonmaid$DISTANT_SPAWN = SpawnFunction.delay(1.0F);

   public LightningMouthMixin() {
   }

   @Redirect(
      method = {"render(Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityLightningDragon;hasLightningTarget()Z"
)
   )
   private boolean dragonmaid$showWorldLightning(EntityLightningDragon dragon) {
      return dragon.hasLightningTarget() && !ClientMouthEffects.isGuiPreview();
   }

   @Redirect(
      method = {"render(Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityLightningDragon;getHeadPosition()Lnet/minecraft/world/phys/Vec3;"
)
   )
   private Vec3 dragonmaid$mouthOrigin(EntityLightningDragon dragon) {
      return ClientMouthEffects.lightningStart(dragon);
   }

   @Redirect(
      method = {"render(Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      remap = false,
      at = @At(
   value = "NEW",
   target = "(Lcom/iafenvoy/iceandfire/particle/LightningBoltData$BoltRenderInfo;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;I)Lcom/iafenvoy/iceandfire/particle/LightningBoltData;"
)
   )
   private LightningBoltData dragonmaid$boltDetail(LightningBoltData.BoltRenderInfo style, Vec3 from, Vec3 to, int segments, EntityDragonBase dragon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      return dragonmaid$distantBolt(dragon, from, to) ? new LightningBoltData(dragonmaid$DISTANT_BOLT, from, to, Math.min(segments, 9)) : new LightningBoltData(style, from, to, segments);
   }

   @Redirect(
      method = {"render(Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/particle/LightningBoltData;spawn(Lcom/iafenvoy/iceandfire/particle/LightningBoltData$SpawnFunction;)Lcom/iafenvoy/iceandfire/particle/LightningBoltData;"
)
   )
   private LightningBoltData dragonmaid$boltDensity(LightningBoltData bolt, LightningBoltData.SpawnFunction spawn, EntityDragonBase dragon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      EntityLightningDragon lightning = (EntityLightningDragon)dragon;
      Vec3 end = new Vec3((double)lightning.getLightningTargetX(), (double)lightning.getLightningTargetY(), (double)lightning.getLightningTargetZ());
      return bolt.spawn(dragonmaid$distantBolt(dragon, dragon.getEyePosition(), end) ? dragonmaid$DISTANT_SPAWN : spawn);
   }

   @Unique
   private static boolean dragonmaid$distantBolt(EntityDragonBase dragon, Vec3 from, Vec3 to) {
      if (!DragonForms.isHumanoid(dragon)) {
         return false;
      } else {
         Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         Vec3 segment = to.subtract(from);
         double length = segment.lengthSqr();
         double along = length < 1.0E-6D ? 0.0D : Mth.clamp(camera.subtract(from).dot(segment) / length, 0.0D, 1.0D);
         return camera.distanceToSqr(from.add(segment.scale(along))) > 576.0D;
      }
   }
}
