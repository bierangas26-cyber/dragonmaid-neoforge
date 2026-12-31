package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.MiniatureForm;
import net.minecraft.world.level.Level;
import com.example.dragonmaid.combat.MiniatureShoulder;
import com.example.dragonmaid.movement.MiniaturePerch;
import com.example.dragonmaid.movement.PerchFlight;
import com.iafenvoy.uranus.animation.Animation;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityDragonBase.class})
abstract class DragonShoulderMixin extends TamableAnimal implements MiniatureShoulder.AimHolder {
   @Unique
   private int dragonmaid$perchTarget = -1;

   protected DragonShoulderMixin(EntityType<? extends TamableAnimal> type, Level level) {
      super(type, level);
   }

   public int dragonmaid$shoulderAim() {
      return this.dragonmaid$perchTarget;
   }

   public void dragonmaid$shoulderAim(int id) {
      this.dragonmaid$perchTarget = id;
   }

   public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      Entity var6 = dragon.getVehicle();
      if (var6 instanceof Player owner) {
         if (MiniaturePerch.isCarriedBy(owner, dragon)) {
            return false;
         }
      }

      return super.causeFallDamage(distance, multiplier, source);
   }

   @Inject(
      method = {"rideTick"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$endGroundAttack(CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      Entity vehicle = dragon.getVehicle();
      if (vehicle instanceof Player owner) {
         if (PerchFlight.isCarrierDragon(owner, dragon)) {
            Animation attack = dragon.getAnimation();
            if (attack == EntityDragonBase.ANIMATION_BITE || attack == EntityDragonBase.ANIMATION_SHAKEPREY || attack == EntityDragonBase.ANIMATION_WINGBLAST || attack == EntityDragonBase.ANIMATION_TAILWHACK) {
               dragon.setAnimation(EntityDragonBase.NO_ANIMATION);
               dragon.setAnimationTick(0);
            }

            if (dragon.isTackling()) {
               dragon.setTackling(false);
            }

            if (dragon.isHovering()) {
               dragon.setHovering(false);
            }

            if (dragon.isFlying()) {
               dragon.setFlying(false);
            }

            return;
         }
      }

   }

   @Inject(
      method = {"updatePreyInMouth"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void dragonmaid$releaseCarriedPrey(Entity prey, CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      Entity var5 = dragon.getVehicle();
      if (var5 instanceof Player owner) {
         if (PerchFlight.isCarrierDragon(owner, dragon)) {
            if (!((Level)com.example.dragonmaid.util.DragonLevels.of(dragon)).isClientSide && prey.getVehicle() == dragon) {
               prey.stopRiding();
            }

            ci.cancel();
         }
      }

   }

   @Inject(
      method = {"updateRiding"},
      remap = false,
      cancellable = true,
      at = {@At(
   value = "INVOKE",
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;getControlState()B"
)}
   )
   private void dragonmaid$keepFlightPassengers(Entity vehicle, CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (vehicle instanceof Player player) {
         if (PerchFlight.controlsDismount(player, dragon)) {
            MiniaturePerch.position(player, dragon);
            if (this.dragonmaid$perchTarget >= 0) {
               MiniatureShoulder.faceTarget(dragon);
            }

            ci.cancel();
         }
      }

   }

   @Inject(
      method = {"updateRiding"},
      at = {@At("TAIL")},
      remap = false
   )
   private void dragonmaid$aimWhenCarried(Entity vehicle, CallbackInfo ci) {
      if (this.dragonmaid$perchTarget >= 0) {
         MiniatureShoulder.faceTarget((EntityDragonBase)(Object)this);
      }

   }

   @Redirect(
      method = {"mobInteract"},
      at = @At(
   value = "INVOKE",
   remap = false,
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;getDragonStage()I"
),
      require = 3, // [PORT-FIX task-31] CE 1.3.1 的 mobInteract 中 getDragonStage() 被调用 3 次，须逐一 Redirect
      expect = 3
   )
   private int dragonmaid$shoulderSize(EntityDragonBase dragon) {
      return MiniatureForm.isShoulderMini(dragon) ? 1 : dragon.getDragonStage();
   }
}
