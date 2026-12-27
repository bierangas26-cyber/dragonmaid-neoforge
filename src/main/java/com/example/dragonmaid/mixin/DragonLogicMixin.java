package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.combat.DragonCombatAccessories;
import com.example.dragonmaid.combat.FrostyTailParticles;
import com.example.dragonmaid.combat.MiniatureMelee;
import com.example.dragonmaid.combat.NativeTailReach;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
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
      if (DragonForms.isHumanoid(this.dragon)) {
         ci.cancel();
      } else {
         Level var3 = (Level)this.dragon.level();
         if (var3 instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)var3;
            if (this.dragon.getAnimation() == EntityDragonBase.ANIMATION_TAILWHACK && this.dragon.getAnimationTick() == 21 && NativeTailReach.enhanced(this.dragon)) {
               FrostyTailParticles.nativeSweep(level, this.dragon, NativeTailReach.radius(this.dragon));
            }
         }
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
   private float dragonmaid$coldTailReach(EntityDragonBase source, Entity target) {
      if (MiniatureForm.hasDragonEffect(source)) {
         double margin = source.getAnimation() == EntityDragonBase.ANIMATION_TAILWHACK && NativeTailReach.enhanced(source) ? 0.78D : 0.65D;
         return MiniatureMelee.inReach(source, target, margin) ? 0.0F : Float.POSITIVE_INFINITY;
      } else {
         float distance = source.distanceTo(target);
         return source.getAnimation() == EntityDragonBase.ANIMATION_TAILWHACK && NativeTailReach.enhanced(source) ? (float)((double)distance / 1.2D) : distance;
      }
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
      return DragonCombatAccessories.melee(this.dragon, victim, source, amount, this.dragon.getAnimation() == EntityDragonBase.ANIMATION_TAILWHACK);
   }
}
