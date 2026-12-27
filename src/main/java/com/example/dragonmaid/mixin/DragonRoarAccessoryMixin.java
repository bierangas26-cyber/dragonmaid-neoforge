package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonAccessories;
import net.minecraft.world.level.Level;
import com.example.dragonmaid.accessory.DragonAccessoryBehavior;
import com.example.dragonmaid.combat.HumanoidRoar;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityDragonBase.class})
public abstract class DragonRoarAccessoryMixin {
   public DragonRoarAccessoryMixin() {
   }

   @Inject(
      method = {"roar"},
      remap = false,
      at = {@At(
   value = "INVOKE",
   shift = Shift.AFTER,
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;setAnimation(Lcom/iafenvoy/uranus/animation/Animation;)V"
)}
   )
   private void dragonmaid$lightningCombatRoar(CallbackInfo ci) {
      HumanoidRoar.onNativeRoar((EntityDragonBase)(Object)this);
   }

   @Redirect(
      method = {"roar"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
   remap = true
)
   )
   private boolean dragonmaid$enhanceNativeRoar(LivingEntity target, MobEffectInstance original) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (!((Level)dragon.level()).isClientSide && !DragonForms.isHumanoid(dragon) && (original.getEffect() == MobEffects.DAMAGE_BOOST || original.getEffect() == MobEffects.WEAKNESS) && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.ROAR_MAJESTY)) {
         original = new MobEffectInstance(original.getEffect(), Math.round((float)original.getDuration() * 1.25F), 1, original.isAmbient(), original.isVisible(), original.showIcon());
      }

      return target.addEffect(original);
   }
}
