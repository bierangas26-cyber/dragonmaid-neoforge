package com.example.dragonmaid.mixin;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.example.dragonmaid.data.InjuryAnnouncement;
import com.example.dragonmaid.data.InjuryRecovery;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityDragonBase.class})
public abstract class DragonInjuryMixin extends TamableAnimal {
   protected DragonInjuryMixin(EntityType<? extends TamableAnimal> type, Level level) {
      super(type, level);
   }

   @Inject(
      method = {"die"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$fallInsteadOfDying(DamageSource source, CallbackInfo ci) {
      EntityDragonBase dragon = (EntityDragonBase)(Object)this;
      if (HumanoidLife.isInjured(dragon) || dragon.isTame() && !dragon.isModelDead() && !DragonForms.state(dragon).dragonmaid$isExecuted()) {
         boolean newlyInjured = !dragon.isModelDead();
         this.setHealth(0.0F);
         dragon.setModelDead(true);
         if (newlyInjured && HumanoidLife.isInjured(dragon)) {
            InjuryAnnouncement.notifyOwner(dragon);
         }

         dragon.ejectPassengers();
         dragon.setTarget((LivingEntity)null);
         dragon.getNavigation().stop();
         this.dead = false;
         this.deathTime = 0;
         ci.cancel();
      }

   }

   @Inject(
      method = {"tickDeath"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$preserveInjury(CallbackInfo ci) {
      if (HumanoidLife.isInjured((EntityDragonBase)(Object)this)) {
         this.deathTime = 0;
         this.ejectPassengers();
         ci.cancel();
      }

   }

   @Inject(
      method = {"hurt"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$zeroHealthProtection(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
      if (HumanoidLife.isInjured((EntityDragonBase)(Object)this) && this.getHealth() <= 0.0F) {
         cir.setReturnValue(false);
      }

   }

   @Redirect(
      method = {"hurt", "isAlliedTo"},
      at = @At(
   value = "INVOKE",
   remap = false,
   target = "Lcom/iafenvoy/iceandfire/entity/EntityDragonBase;isModelDead()Z"
)
   )
   private boolean dragonmaid$damageHealingDragon(EntityDragonBase dragon) {
      return dragon.isModelDead() && (!HumanoidLife.isInjured(dragon) || !(this.getHealth() > 0.0F));
   }

   public void heal(float amount) {
      if (HumanoidLife.isInjured((EntityDragonBase)(Object)this)) {
         if (!((Level)this.level()).isClientSide) {
            float accepted = ForgeEventFactory.onLivingHeal(this, amount);
            if (accepted > 0.0F) {
               this.setHealth(this.getHealth() + accepted);
            }
         }
      } else {
         super.heal(amount);
      }

   }

   public boolean canBeHitByProjectile() {
      return (!HumanoidLife.isInjured((EntityDragonBase)(Object)this) || this.getHealth() > 0.0F) && super.canBeHitByProjectile();
   }

   @Inject(
      method = {"growDragon"},
      remap = false,
      at = {@At("HEAD")},
      cancellable = true
   )
   private void dragonmaid$noGrowthWhileInjured(int days, CallbackInfo ci) {
      if (HumanoidLife.isInjured((EntityDragonBase)(Object)this)) {
         ci.cancel();
      }

   }

   @Inject(
      method = {"tick"},
      at = {@At("TAIL")}
   )
   private void dragonmaid$recover(CallbackInfo ci) {
      if (!((Level)this.level()).isClientSide) {
         InjuryRecovery.tick((EntityDragonBase)(Object)this);
      }

   }
}
