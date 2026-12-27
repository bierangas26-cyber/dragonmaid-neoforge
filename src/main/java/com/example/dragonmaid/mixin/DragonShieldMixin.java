package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.combat.DragonShield;
import com.example.dragonmaid.combat.TailShieldBreak;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityDragonBase.class})
public abstract class DragonShieldMixin extends TamableAnimal implements DragonShield.Holder {
   @Unique
   private final DragonShield dragonmaid$guard = new DragonShield();

   protected DragonShieldMixin(EntityType<? extends TamableAnimal> type, Level level) {
      super(type, level);
   }

   @Unique
   private EntityDragonBase dragonmaid$selfForShield() {
      return (EntityDragonBase)(Object)this;
   }

   public DragonShield dragonmaid$shield() {
      return this.dragonmaid$guard;
   }

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void dragonmaid$interruptShield(CallbackInfo ci) {
      this.dragonmaid$guard.releaseIfInterrupted(this.dragonmaid$selfForShield());
   }

   public ItemStack getItemInHand(InteractionHand hand) {
      if (hand == InteractionHand.OFF_HAND && this.dragonmaid$guard != null && this.dragonmaid$guard.usesOffhand(this.dragonmaid$selfForShield())) {
         return DragonHands.offHand(this.dragonmaid$selfForShield());
      } else {
         return hand == InteractionHand.MAIN_HAND && this.dragonmaid$guard != null && this.dragonmaid$guard.usesMainHand(this.dragonmaid$selfForShield()) ? DragonHands.availableMainHand(this.dragonmaid$selfForShield()) : super.getItemInHand(hand);
      }
   }

   public void setItemInHand(InteractionHand hand, ItemStack stack) {
      if (hand == InteractionHand.OFF_HAND && this.dragonmaid$guard != null && this.dragonmaid$guard.usesOffhand(this.dragonmaid$selfForShield())) {
         DragonHands.inventory(this.dragonmaid$selfForShield()).setItem(1, stack);
      } else {
         super.setItemInHand(hand, stack);
      }

   }

   public ItemStack getUseItem() {
      if (((Level)this.level()).isClientSide && DragonShield.isRaised(this.dragonmaid$selfForShield())) {
         return DragonHands.offHand(this.dragonmaid$selfForShield());
      } else {
         return ((Level)this.level()).isClientSide && this.dragonmaid$guard != null && this.dragonmaid$guard.usesMainHand(this.dragonmaid$selfForShield()) ? DragonHands.availableMainHand(this.dragonmaid$selfForShield()) : super.getUseItem();
      }
   }

   public boolean isBlocking() {
      if (this.dragonmaid$guard != null && this.dragonmaid$guard.guarding()) {
         EntityDragonBase dragon = this.dragonmaid$selfForShield();
         return DragonShield.isRaised(dragon) && DragonHands.offHand(dragon) == this.getUseItem() && (dragon.getCommand() != 1 || this.dragonmaid$guard.riderGuarding()) && !dragon.isSleeping() && !dragon.isPassenger() && this.dragonmaid$guard.pastWindup(dragon);
      } else {
         return super.isBlocking();
      }
   }

   protected void hurtCurrentlyUsedShield(float amount) {
      EntityDragonBase dragon = this.dragonmaid$selfForShield();
      if (this.dragonmaid$guard.guarding() && DragonShield.isRaised(dragon)) {
         if (!(amount < 3.0F)) {
            ItemStack shield = DragonHands.offHand(dragon);
            shield.hurtAndBreak(1 + Mth.floor(amount), dragon, (entity) -> entity.playSound(SoundEvents.SHIELD_BREAK, 0.8F, 0.8F + entity.getRandom().nextFloat() * 0.4F));
            if (shield.isEmpty()) {
               this.dragonmaid$guard.lower(dragon);
            }

            DragonHands.inventory(dragon).setChanged();
         }
      } else {
         super.hurtCurrentlyUsedShield(amount);
      }
   }

   protected void blockUsingShield(LivingEntity attacker) {
      super.blockUsingShield(attacker);
      EntityDragonBase dragon = this.dragonmaid$selfForShield();
      if (this.dragonmaid$guard.guarding() && !TailShieldBreak.handlesAxeDisable(dragon, attacker)) {
         ItemStack var10000;
         label19: {
            if (attacker instanceof EntityDragonBase) {
               EntityDragonBase other = (EntityDragonBase)attacker;
               if (DragonForms.isHumanoid(other)) {
                  var10000 = DragonHands.mainHand(other);
                  break label19;
               }
            }

            var10000 = attacker.getMainHandItem();
         }

         ItemStack weapon = var10000;
         if (weapon.canDisableShield(this.getUseItem(), dragon, attacker)) {
            DragonShield.disable(dragon);
         }

      }
   }
}
