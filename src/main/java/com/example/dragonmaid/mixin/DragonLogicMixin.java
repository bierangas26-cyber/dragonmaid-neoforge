package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.combat.BondRescueGoal;
import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.example.dragonmaid.combat.FrostyTailParticles;
import com.example.dragonmaid.combat.LivingSealCombat;
import com.example.dragonmaid.combat.MiniatureMelee;
import com.example.dragonmaid.combat.NativeTailReach;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.uranus.animation.Animation;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {IafDragonLogic.class},
   remap = false
)
public abstract class DragonLogicMixin {
   @Shadow
   @Final
   private DragonBaseEntity dragon;

   public DragonLogicMixin() {
   }

   @Inject(
      method = {"updateDragonAttack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$attacks(CallbackInfo ci) {
      if (!DragonForms.isHumanoid(this.dragon) && !BondRescueGoal.sweeping(this.dragon)) {
         if (this.dragon.level() instanceof ServerLevel level
            && this.dragon.getAnimation() == DragonBaseEntity.ANIMATION_TAILWHACK
            && this.dragon.getAnimationTick() == 21
            && NativeTailReach.enhanced(this.dragon)) {
            FrostyTailParticles.nativeSweep(level, this.dragon, NativeTailReach.radius(this.dragon));
         }
      } else {
         ci.cancel();
      }
   }

   @Redirect(
      method = {"updateDragonAttack"},
      remap = false,
      at = @At(
         value = "INVOKE",
         target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;distanceTo(Lnet/minecraft/world/entity/Entity;)F",
         remap = false
      )
   )
   private float dragonmaid$nativeMeleeReach(DragonBaseEntity source, Entity target) {
      Animation animation = source.getAnimation();
      double multiplier = 1.0;
      if (animation == DragonBaseEntity.ANIMATION_TAILWHACK && NativeTailReach.enhanced(source)) {
         multiplier = 1.2;
      } else if (animation == DragonBaseEntity.ANIMATION_BITE) {
         multiplier = DragonCombatAccessories.clawRadius(source, 1.0);
      }

      if (MiniatureForm.hasDragonEffect(source)) {
         return MiniatureMelee.inReach(source, target, 0.65 * multiplier) ? 0.0F : Float.POSITIVE_INFINITY;
      } else {
         return (float)((double)source.distanceTo(target) / multiplier);
      }
   }

   @Redirect(
      method = {"updateDragonCommon"},
      at = @At(
         value = "FIELD",
         target = "Lcom/iafenvoy/iceandfire/entity/DragonBaseEntity;fireBreathTicks:I",
         ordinal = 0,
         opcode = 180
      )
   )
   private int dragonmaid$lightningBreathBudget(DragonBaseEntity source) {
      int ticks = DragonForms.state(source).dragonmaid$getNativeBreathTicks();
      return source instanceof LightningDragonEntity && !DragonForms.isHumanoid(source) && DragonAccessories.enhancesBreath(source)
         ? (int)((long)ticks * 90L / 100L)
         : ticks;
   }

   @Redirect(
      method = {"attackTarget"},
      remap = false,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)V",
         remap = false
      )
   )
   private void dragonmaid$nativeMelee(Entity victim, DamageSource source, float amount) {
      LivingSealCombat.hit(
         this.dragon,
         LivingSealCombat.nativeMelee(this.dragon),
         () -> DragonCombatAccessories.melee(this.dragon, victim, source, amount, this.dragon.getAnimation() == DragonBaseEntity.ANIMATION_TAILWHACK)
      );
   }
}
