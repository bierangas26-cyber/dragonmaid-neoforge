package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryBehavior;
import com.example.dragonmaid.combat.HumanoidRoar;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.iafenvoy.uranus.animation.Animation;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({DragonBaseEntity.class})
public abstract class DragonRoarAccessoryMixin {
   /**
    * 1.2.7: 雷电龙（非人形、已驯服、知识足够）的原版咆哮附带回击一次；由 {@link HumanoidRoar#onNativeRoar} 自行限频。
    * 1.21.1 的 IAF CE 2.2 仍把动画设在 {@code DragonBaseEntity#setAnimation(com.iafenvoy.uranus.animation.Animation)}。
    */
   @Redirect(
      method = {"roar"},
      remap = false,
      at = @At(
         value = "INVOKE",
         target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;setAnimation(Lcom/iafenvoy/uranus/animation/Animation;)V"
      )
   )
   private void dragonmaid$startNativeRoarAnimation(DragonBaseEntity dragon, Animation animation) {
      if (!DragonForms.isHumanoid(dragon)) {
         dragon.setAnimation(animation);
         HumanoidRoar.onNativeRoar(dragon);
      }
   }

   @Inject(
      method = {"roar"},
      remap = false,
      at = {@At(
         value = "INVOKE",
         remap = false,
         target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )},
      cancellable = true
   )
   private void dragonmaid$skipNativeRoarEffectsInHumanForm(CallbackInfo ci) {
      if (DragonForms.isHumanoid((DragonBaseEntity)(Object)this)) {
         ci.cancel();
      }
   }

   @ModifyArg(
      method = {"roar"},
      remap = false,
      at = @At(
         value = "INVOKE",
         remap = false,
         ordinal = 0,
         target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"
      ),
      index = 2
   )
   private float dragonmaid$scaleChildVoiceOffsetWithEpicRoar(float pitch) {
      DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
      return DragonForms.isHumanoid(dragon) && dragon.getDragonStage() == 3 ? pitch - 0.15F : pitch;
   }

   @Redirect(
      method = {"roar"},
      remap = false,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
         remap = false
      )
   )
   private boolean dragonmaid$enhanceNativeRoar(LivingEntity target, MobEffectInstance original) {
      DragonBaseEntity dragon = (DragonBaseEntity)(Object)this;
      if (!dragon.level().isClientSide
         && !DragonForms.isHumanoid(dragon)
         && (original.getEffect() == MobEffects.DAMAGE_BOOST || original.getEffect() == MobEffects.WEAKNESS)
         && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.ROAR_MAJESTY)) {
         original = new MobEffectInstance(
            original.getEffect(), Math.round((float)original.getDuration() * 1.25F), 1, original.isAmbient(), original.isVisible(), original.showIcon()
         );
      }

      return target.addEffect(original);
   }
}
