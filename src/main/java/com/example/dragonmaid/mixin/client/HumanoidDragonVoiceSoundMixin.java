package com.example.dragonmaid.mixin.client;

import com.example.dragonmaid.compat.WorldData;

import com.example.dragonmaid.config.DragonMaidClientConfig;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityBoundSoundInstance.class})
abstract class HumanoidDragonVoiceSoundMixin extends AbstractTickableSoundInstance {
   @Unique
   private DragonBaseEntity dragonmaid$voiceDragon;

   protected HumanoidDragonVoiceSoundMixin(SoundEvent sound, SoundSource source, RandomSource random) {
      super(sound, source, random);
   }

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void dragonmaid$locateVoice(SoundEvent sound, SoundSource source, float volume, float pitch, Entity entity, long seed, CallbackInfo ci) {
      if (entity instanceof DragonBaseEntity dragon && DragonForms.isHumanoid(dragon) && dragonmaid$isDragonCall(sound)) {
         this.dragonmaid$voiceDragon = dragon;
         this.y = dragon.getEyeY();
      }
   }

   @Inject(
      method = {"canPlaySound"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$muteOwnedVoice(CallbackInfoReturnable<Boolean> cir) {
      if (this.dragonmaid$voiceDragon != null && DragonMaidClientConfig.voice() == DragonMaidClientConfig.Voice.OFF) {
         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null && player.getUUID().equals(WorldData.ownerId(this.dragonmaid$voiceDragon))) {
            cir.setReturnValue(false);
         }
      }
   }

   @Inject(
      method = {"tick"},
      at = {@At("RETURN")}
   )
   private void dragonmaid$followHead(CallbackInfo ci) {
      if (this.dragonmaid$voiceDragon != null) {
         this.y = this.dragonmaid$voiceDragon.getEyeY();
      }
   }

   @Unique
   private static boolean dragonmaid$isDragonCall(SoundEvent sound) {
      Identifier id = sound.location();
      if (!id.getNamespace().equals("iceandfire")) {
         return false;
      } else {
         String path = id.getPath();
         return (path.startsWith("firedragon_") || path.startsWith("icedragon_") || path.startsWith("lightningdragon_"))
            && (path.endsWith("_idle") || path.endsWith("_hurt") || path.endsWith("_death") || path.endsWith("_roar"));
      }
   }
}
