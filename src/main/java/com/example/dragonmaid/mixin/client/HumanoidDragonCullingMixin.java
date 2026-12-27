package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.client.ClientMouthEffects;
import com.example.dragonmaid.client.HumanoidWallOcclusion;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityRenderDispatcher.class})
public abstract class HumanoidDragonCullingMixin {
   public HumanoidDragonCullingMixin() {
   }

   @Inject(
      method = {"shouldRender"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void dragonmaid$cullHumanoid(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> callback) {
      if (callback.getReturnValue() && entity instanceof EntityDragonBase dragon) {
         if (DragonForms.isHumanoid(dragon) && !dragon.isVehicle() && !dragon.isPassenger() && !dragon.isLeashed() && !ClientMouthEffects.isGuiPreview()) {
            double padding = (double)DragonForms.modelScale(dragon) * 2.5D;
            AABB bounds = dragon.getBoundingBox().inflate(padding);
            if (!frustum.isVisible(bounds)) {
               if (dragon instanceof EntityLightningDragon) {
                  EntityLightningDragon lightning = (EntityLightningDragon)dragon;
                  if (lightning.hasLightningTarget()) {
                     Vec3 end = new Vec3((double)lightning.getLightningTargetX(), (double)lightning.getLightningTargetY(), (double)lightning.getLightningTargetZ());
                     if (frustum.isVisible((new AABB(dragon.getEyePosition(), end)).inflate(2.0D))) {
                        return;
                     }
                  }
               }

               callback.setReturnValue(false);
               return;
            }

            if ((DragonForms.isSeated(dragon) || dragon.isSleeping()) && dragon.getDeltaMovement().horizontalDistanceSqr() < 0.0025D && DragonForms.state(dragon).dragonmaid$getAction() == 0 && !dragon.isCustomNameVisible() && !Minecraft.getInstance().shouldEntityAppearGlowing(dragon)) {
               if (dragon instanceof EntityLightningDragon) {
                  EntityLightningDragon lightning = (EntityLightningDragon)dragon;
                  if (lightning.hasLightningTarget()) {
                     return;
                  }
               }

               if (HumanoidWallOcclusion.hidden(bounds, x, y, z)) {
                  callback.setReturnValue(false);
               }
            }

            return;
         }
      }

   }
}
