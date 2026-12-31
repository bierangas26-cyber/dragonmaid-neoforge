package com.example.dragonmaid.mixin;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.combat.DragonShield;
import com.example.dragonmaid.combat.TailShieldBreak;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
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

@Mixin({DragonBaseEntity.class})
public abstract class DragonShieldMixin extends TamableAnimal implements DragonShield.Holder {
   @Unique
   private final DragonShield dragonmaid$guard = new DragonShield();

   protected DragonShieldMixin(EntityType<? extends TamableAnimal> type, Level level) {
      super(type, level);
   }

   @Unique
   private DragonBaseEntity dragonmaid$selfForShield() {
      return (DragonBaseEntity)(Object)this;
   }

   @Override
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
         return hand == InteractionHand.MAIN_HAND && this.dragonmaid$guard != null && this.dragonmaid$guard.usesMainHand(this.dragonmaid$selfForShield())
            ? DragonHands.availableMainHand(this.dragonmaid$selfForShield())
            : super.getItemInHand(hand);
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
      if (this.level().isClientSide() && DragonShield.isRaised(this.dragonmaid$selfForShield())) {
         return DragonHands.offHand(this.dragonmaid$selfForShield());
      } else {
         return this.level().isClientSide() && this.dragonmaid$guard != null && this.dragonmaid$guard.usesMainHand(this.dragonmaid$selfForShield())
            ? DragonHands.availableMainHand(this.dragonmaid$selfForShield())
            : super.getUseItem();
      }
   }

   public boolean isBlocking() {
      if (this.dragonmaid$guard != null && this.dragonmaid$guard.guarding()) {
         DragonBaseEntity dragon = this.dragonmaid$selfForShield();
         return DragonShield.isRaised(dragon)
            && DragonHands.offHand(dragon) == this.getUseItem()
            && (dragon.getCommand() != 1 || this.dragonmaid$guard.riderGuarding())
            && !dragon.isSleeping()
            && !dragon.isPassenger()
            && this.dragonmaid$guard.pastWindup(dragon);
      } else {
         return super.isBlocking();
      }
   }

   @Override
   protected void blockUsingItem(net.minecraft.server.level.ServerLevel level, LivingEntity attacker) {
      // BlocksAttacks handles the actual durability loss in LivingEntity.
      super.blockUsingItem(level, attacker);
      DragonBaseEntity dragon = this.dragonmaid$selfForShield();
      if (this.dragonmaid$guard.guarding() && !TailShieldBreak.handlesAxeDisable(dragon, attacker)) {
         ItemStack var10000;
         label19: {
            if (attacker instanceof DragonBaseEntity other && DragonForms.isHumanoid(other)) {
               var10000 = DragonHands.mainHand(other);
               break label19;
            }

            var10000 = attacker.getMainHandItem();
         }

         ItemStack weapon = var10000;
         if (weapon.getOrDefault(net.minecraft.core.component.DataComponents.WEAPON, new net.minecraft.world.item.component.Weapon(0)).disableBlockingForSeconds() > 0) {
            DragonShield.disable(dragon);
         }
      }
   }
}
