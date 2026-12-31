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
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import com.iafenvoy.iceandfire.entity.util.dragon.IafDragonLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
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
   private EntityDragonBase dragon;

   public DragonLogicMixin() {
   }

   @Inject(
      method = {"updateDragonAttack"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$attacks(CallbackInfo ci) {
      if (!DragonForms.isHumanoid(this.dragon) && !BondRescueGoal.sweeping(this.dragon)) {
         Level var3 = (Level)com.example.dragonmaid.util.DragonLevels.of(this.dragon);
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            if (this.dragon.getAnimation() == EntityDragonBase.ANIMATION_TAILWHACK && this.dragon.getAnimationTick() == 21 && NativeTailReach.enhanced(this.dragon)) {
               FrostyTailParticles.nativeSweep(level, this.dragon, NativeTailReach.radius(this.dragon));
            }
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
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;distanceTo(Lnet/minecraft/world/entity/Entity;)F",
   remap = true
)
   )
   private float dragonmaid$nativeMeleeReach(EntityDragonBase source, Entity target) {
      Animation animation = source.getAnimation();
      double multiplier = 1.0D;
      if (animation == EntityDragonBase.ANIMATION_TAILWHACK && NativeTailReach.enhanced(source)) {
         multiplier = 1.2D;
      } else if (animation == EntityDragonBase.ANIMATION_BITE) {
         multiplier = DragonCombatAccessories.clawRadius(source, 1.0D);
      }

      if (MiniatureForm.hasDragonEffect(source)) {
         return MiniatureMelee.inReach(source, target, 0.65D * multiplier) ? 0.0F : Float.POSITIVE_INFINITY;
      } else {
         return (float)((double)source.distanceTo(target) / multiplier);
      }
   }

   @Redirect(
      method = {"updateDragonCommon"},
      at = @At(
   value = "FIELD",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;fireBreathTicks:I",
   ordinal = 0,
   opcode = 180
)
   )
   private int dragonmaid$lightningBreathBudget(EntityDragonBase source) {
      int ticks = DragonForms.state(source).dragonmaid$getNativeBreathTicks();
      return source instanceof EntityLightningDragon && !DragonForms.isHumanoid(source) && DragonAccessories.enhancesBreath(source) ? (int)((long)ticks * 90L / 100L) : ticks;
   }

   @Redirect(
      method = {"attackTarget"},
      remap = false,
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
   remap = true
)
   )
   private boolean dragonmaid$nativeMelee(Entity victim, DamageSource source, float amount) {
      return LivingSealCombat.hit(this.dragon, LivingSealCombat.nativeMelee(this.dragon), () -> DragonCombatAccessories.melee(this.dragon, victim, source, amount, this.dragon.getAnimation() == EntityDragonBase.ANIMATION_TAILWHACK));
   }
}
