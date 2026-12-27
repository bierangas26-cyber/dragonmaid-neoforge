package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.MiniatureForm;
import net.minecraft.world.level.Level;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityFireDragon.class, EntityIceDragon.class, EntityLightningDragon.class})
public abstract class MiniatureVariantCombatMixin {
   public MiniatureVariantCombatMixin() {
   }

   @Inject(
      method = {"shootFireAtMob", "shootIceAtMob"},
      at = {@At("HEAD")},
      remap = false,
      require = 0, // [PORT-FIX] 三种变体共用本 mixin：火龙/雷龙有 shootFireAtMob，冰龙有 shootIceAtMob，require=0 让缺失名按类跳过、存在者仍注入
      cancellable = true
   )
   private void dragonmaid$replaceMiniBreath(LivingEntity enemy, CallbackInfo ci) {
      if (MiniatureForm.isMatureMini((EntityDragonBase)(Object)this)) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"riderShootFire"},
      at = {@At("HEAD")},
      remap = false,
      cancellable = true
   )
   private void dragonmaid$replaceRiddenBreath(Entity rider, CallbackInfo ci) {
      if (MiniatureForm.isMatureMini((EntityDragonBase)(Object)this)) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"stimulateFire"},
      at = {@At("HEAD")},
      remap = false,
      cancellable = true
   )
   private void dragonmaid$stopTerrainBreath(double x, double y, double z, int sync, CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (MiniatureForm.isMatureMini(dragon)) {
         if (!((Level)dragon.level()).isClientSide || sync != 0) {
            if (dragon.burningTarget == null || sync > 2 || Vec3.atCenterOf(dragon.burningTarget).distanceToSqr(x, y, z) > 1.0E-4D) {
               ci.cancel();
            }

         }
      }
   }

   @Inject(
      method = {"doHurtTarget"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$noMountedMelee(Entity target, CallbackInfoReturnable<Boolean> cir) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (dragon.isPassenger() && MiniatureForm.isMatureMini(dragon)) {
         cir.setReturnValue(false);
      }

   }
}
