package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityFireDragon;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.registry.IafSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityFireDragon.class, EntityIceDragon.class, EntityLightningDragon.class})
abstract class MiniatureVoiceMixin {
   MiniatureVoiceMixin() {
   }

   @Unique
   private SoundEvent dragonmaid$childVoice(int kind) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!MiniatureForm.hasDragonEffect(dragon)) {
         return null;
      } else if (dragon instanceof EntityIceDragon) {
         SoundEvent var4;
         switch (kind) {
            case 0:
               var4 = IafSounds.ICEDRAGON_CHILD_IDLE.get();
               break;
            case 1:
               var4 = IafSounds.ICEDRAGON_CHILD_HURT.get();
               break;
            case 2:
               var4 = IafSounds.ICEDRAGON_CHILD_DEATH.get();
               break;
            default:
               var4 = IafSounds.ICEDRAGON_CHILD_ROAR.get();
         }

         return var4;
      } else if (dragon instanceof EntityLightningDragon) {
         SoundEvent var3;
         switch (kind) {
            case 0:
               var3 = IafSounds.LIGHTNINGDRAGON_CHILD_IDLE.get();
               break;
            case 1:
               var3 = IafSounds.LIGHTNINGDRAGON_CHILD_HURT.get();
               break;
            case 2:
               var3 = IafSounds.LIGHTNINGDRAGON_CHILD_DEATH.get();
               break;
            default:
               var3 = IafSounds.LIGHTNINGDRAGON_CHILD_ROAR.get();
         }

         return var3;
      } else {
         SoundEvent var10000;
         switch (kind) {
            case 0:
               var10000 = IafSounds.FIREDRAGON_CHILD_IDLE.get();
               break;
            case 1:
               var10000 = IafSounds.FIREDRAGON_CHILD_HURT.get();
               break;
            case 2:
               var10000 = IafSounds.FIREDRAGON_CHILD_DEATH.get();
               break;
            default:
               var10000 = IafSounds.FIREDRAGON_CHILD_ROAR.get();
         }

         return var10000;
      }
   }

   @Inject(
      method = {"getAmbientSound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$childIdle(CallbackInfoReturnable<SoundEvent> cir) {
      SoundEvent sound = this.dragonmaid$childVoice(0);
      if (sound != null) {
         cir.setReturnValue(sound);
      }

   }

   @Inject(
      method = {"getHurtSound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$childHurt(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
      SoundEvent sound = this.dragonmaid$childVoice(1);
      if (sound != null) {
         cir.setReturnValue(sound);
      }

   }

   @Inject(
      method = {"getDeathSound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$childDeath(CallbackInfoReturnable<SoundEvent> cir) {
      SoundEvent sound = this.dragonmaid$childVoice(2);
      if (sound != null) {
         cir.setReturnValue(sound);
      }

   }

   @Inject(
      method = {"getRoarSound"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$childRoar(CallbackInfoReturnable<SoundEvent> cir) {
      SoundEvent sound = this.dragonmaid$childVoice(3);
      if (sound != null) {
         cir.setReturnValue(sound);
      }

   }
}
