package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.data.DragonForms;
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
abstract class DragonVoiceMixin {
   DragonVoiceMixin() {
   }

   @Unique
   private SoundEvent dragonmaid$formVoice(int kind) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      boolean humanoid = DragonForms.isHumanoid(dragon);
      if (!humanoid && !MiniatureForm.hasDragonEffect(dragon)) {
         return null;
      } else {
         boolean teen = humanoid && dragon.getDragonStage() >= 5;
         if (dragon instanceof EntityIceDragon) {
            return switch (kind) {
               case 0 -> teen ? IafSounds.ICEDRAGON_TEEN_IDLE.get() : IafSounds.ICEDRAGON_CHILD_IDLE.get();
               case 1 -> teen ? IafSounds.ICEDRAGON_TEEN_HURT.get() : IafSounds.ICEDRAGON_CHILD_HURT.get();
               case 2 -> teen ? IafSounds.ICEDRAGON_TEEN_DEATH.get() : IafSounds.ICEDRAGON_CHILD_DEATH.get();
               default -> teen ? IafSounds.ICEDRAGON_TEEN_ROAR.get() : IafSounds.ICEDRAGON_CHILD_ROAR.get();
            };
         } else if (dragon instanceof EntityLightningDragon) {
            return switch (kind) {
               case 0 -> teen ? IafSounds.LIGHTNINGDRAGON_TEEN_IDLE.get() : IafSounds.LIGHTNINGDRAGON_CHILD_IDLE.get();
               case 1 -> teen ? IafSounds.LIGHTNINGDRAGON_TEEN_HURT.get() : IafSounds.LIGHTNINGDRAGON_CHILD_HURT.get();
               case 2 -> teen ? IafSounds.LIGHTNINGDRAGON_TEEN_DEATH.get() : IafSounds.LIGHTNINGDRAGON_CHILD_DEATH.get();
               default -> teen ? IafSounds.LIGHTNINGDRAGON_TEEN_ROAR.get() : IafSounds.LIGHTNINGDRAGON_CHILD_ROAR.get();
            };
         } else {
            return switch (kind) {
               case 0 -> teen ? IafSounds.FIREDRAGON_TEEN_IDLE.get() : IafSounds.FIREDRAGON_CHILD_IDLE.get();
               case 1 -> teen ? IafSounds.FIREDRAGON_TEEN_HURT.get() : IafSounds.FIREDRAGON_CHILD_HURT.get();
               case 2 -> teen ? IafSounds.FIREDRAGON_TEEN_DEATH.get() : IafSounds.FIREDRAGON_CHILD_DEATH.get();
               default -> teen ? IafSounds.FIREDRAGON_TEEN_ROAR.get() : IafSounds.FIREDRAGON_CHILD_ROAR.get();
            };
         }
      }
   }

   @Inject(
      method = {"getAmbientSound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$formIdle(CallbackInfoReturnable<SoundEvent> cir) {
      SoundEvent sound = this.dragonmaid$formVoice(0);
      if (sound != null) {
         cir.setReturnValue(sound);
      }
   }

   @Inject(
      method = {"getHurtSound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$formHurt(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
      SoundEvent sound = this.dragonmaid$formVoice(1);
      if (sound != null) {
         cir.setReturnValue(sound);
      }
   }

   @Inject(
      method = {"getDeathSound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$formDeath(CallbackInfoReturnable<SoundEvent> cir) {
      SoundEvent sound = this.dragonmaid$formVoice(2);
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
   private void dragonmaid$formRoar(CallbackInfoReturnable<SoundEvent> cir) {
      SoundEvent sound = this.dragonmaid$formVoice(3);
      if (sound != null) {
         cir.setReturnValue(sound);
      }
   }
}
