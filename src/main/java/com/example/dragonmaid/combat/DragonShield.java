package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonHands;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityLightningDragon;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class DragonShield {
   private static final int HOLD = 18;
   private static final int RECOVER = 40;
   private static final int LONGSWORD_FOLLOW_THROUGH = 3;
   private static final int SHIELD_WINDUP = 5;
   private static final int RANGED_WINDOW = 60;
   private long started;
   private long nextRaise;
   private long shieldDisabledUntil;
   private long longswordRecoveryEndsAt;
   private long lastRangedHit = -60L;
   private long rangedPressureUntil;
   private long nextRangedRaise;
   private boolean guarding;
   private boolean starting;
   private boolean rangedGuard;
   private boolean riderGuard;
   private InteractionHand guardHand = InteractionHand.OFF_HAND;

   public DragonShield() {
   }

   public static DragonShield of(EntityDragonBase dragon) {
      return ((DragonShield.Holder)dragon).dragonmaid$shield();
   }

   public static boolean hasGuardEquipment(EntityDragonBase dragon) {
      return DragonHands.accepts(1, DragonHands.offHand(dragon)) || dragon instanceof EntityLightningDragon && SpecialWeapons.isDragonLongsword(DragonHands.availableMainHand(dragon));
   }

   public static boolean isRaised(EntityDragonBase dragon) {
      return dragon.isUsingItem() && dragon.getUsedItemHand() == InteractionHand.OFF_HAND && DragonForms.isHumanoid(dragon) && !dragon.isModelDead() && DragonHands.accepts(1, DragonHands.offHand(dragon));
   }

   public boolean usesOffhand(EntityDragonBase dragon) {
      return this.starting && this.guardHand == InteractionHand.OFF_HAND || (com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide || this.guarding) && dragon.isUsingItem() && dragon.getUsedItemHand() == InteractionHand.OFF_HAND && DragonForms.isHumanoid(dragon);
   }

   public boolean usesMainHand(EntityDragonBase dragon) {
      return this.starting && this.guardHand == InteractionHand.MAIN_HAND || (com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide || this.guarding) && dragon.isUsingItem() && dragon.getUsedItemHand() == InteractionHand.MAIN_HAND && SpecialWeapons.isDragonLongsword(DragonHands.availableMainHand(dragon)) && DragonForms.isHumanoid(dragon);
   }

   public boolean longswordRaised(EntityDragonBase dragon) {
      return this.guarding && this.guardHand == InteractionHand.MAIN_HAND && this.usesMainHand(dragon) && !this.longswordRecovering(dragon) && dragon.getUseItem() == DragonHands.availableMainHand(dragon) && SpecialWeapons.canFallbackToLongsword(dragon, this.hasUsableShield(dragon));
   }

   boolean longswordRecovering(EntityDragonBase dragon) {
      return com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() < this.longswordRecoveryEndsAt;
   }

   void beginLongswordRecovery(EntityDragonBase dragon, int ticks) {
      if (ticks > 0) {
         this.longswordRecoveryEndsAt = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() + (long)ticks;
         this.lower(dragon);
      }
   }

   private boolean hasUsableShield(EntityDragonBase dragon) {
      return com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() >= this.shieldDisabledUntil && DragonHands.accepts(1, DragonHands.offHand(dragon));
   }

   private boolean validUse(EntityDragonBase dragon) {
      return this.guardHand == InteractionHand.MAIN_HAND ? this.longswordRaised(dragon) : isRaised(dragon) && DragonHands.offHand(dragon) == dragon.getUseItem();
   }

   private int holdTicks(EntityDragonBase dragon) {
      return this.guardHand == InteractionHand.OFF_HAND ? 18 : LongswordParry.windupTicks() + LongswordParry.windowTicks(dragon.getUseItem()) + 3;
   }

   public boolean guarding() {
      return this.guarding;
   }

   public boolean riderGuarding() {
      return this.guarding && this.riderGuard;
   }

   public boolean autonomousLongswordGuard() {
      return this.guarding && !this.riderGuard && this.guardHand == InteractionHand.MAIN_HAND;
   }

   boolean raiseForRider(EntityDragonBase dragon) {
      boolean shield = this.hasUsableShield(dragon);
      if (!dragon.isUsingItem() && DragonHands.unlocked(DragonForms.state(dragon).dragonmaid$getKnowledgeLevel()) && (shield || SpecialWeapons.canFallbackToLongsword(dragon, false))) {
         this.riderGuard = this.raise(dragon, shield ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
         return this.riderGuard;
      } else {
         return false;
      }
   }

   private boolean validRiderGuard(EntityDragonBase dragon) {
      LivingEntity var3 = dragon.getControllingPassenger();
      if (var3 instanceof Player rider) {
         if (HumanoidFlight.validRider(dragon, rider) && HumanoidFlight.emptyHands(rider) && HumanoidFlight.of(dragon).wantsGuard()) {
            return true;
         }
      }

      return false;
   }

   void recordRangedHit(long now) {
      if (now - this.lastRangedHit < 60L) {
         this.rangedPressureUntil = now + 60L;
      }

      this.lastRangedHit = now;
   }

   void forgetRangedPressure() {
      this.lastRangedHit = -60L;
      this.rangedPressureUntil = 0L;
   }

   boolean defendWhileApproaching(EntityDragonBase dragon, double distance, double meleeReach) {
      long now = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
      if (!(distance <= meleeReach) && now < this.rangedPressureUntil && SpecialWeapons.wingGuard(dragon) && SpecialWeapons.canFallbackToLongsword(dragon, this.hasUsableShield(dragon)) && !this.longswordRecovering(dragon) && !dragon.isVehicle()) {
         if (this.guarding) {
            if (!this.longswordRaised(dragon)) {
               return false;
            } else {
               this.rangedGuard = true;
               return true;
            }
         } else if (now >= this.nextRangedRaise && !dragon.isUsingItem()) {
            this.rangedGuard = this.raise(dragon, InteractionHand.MAIN_HAND);
            if (!this.rangedGuard) {
               this.nextRangedRaise = now + 40L;
            }

            return this.rangedGuard;
         } else {
            return false;
         }
      } else {
         if (this.rangedGuard) {
            this.lower(dragon);
         }

         return false;
      }
   }

   public boolean canDefend(EntityDragonBase dragon, LivingEntity target, boolean visible, double distance) {
      if (visible && !(distance > 8.0D) && dragon.isTame() && !dragon.isNoAi() && dragon.isAlive() && !dragon.isVehicle() && (this.hasUsableShield(dragon) || !this.longswordRecovering(dragon) && SpecialWeapons.canFallbackToLongsword(dragon, false)) && DragonForms.state(dragon).dragonmaid$getKnowledgeLevel() >= 2) {
         long now = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
         return this.guarding ? this.validUse(dragon) && now - this.started < (long)this.holdTicks(dragon) : now >= this.nextRaise && !dragon.isUsingItem() && target.isAlive();
      } else {
         return false;
      }
   }

   public boolean raise(EntityDragonBase dragon) {
      if (this.guarding) {
         return true;
      } else if (this.raise(dragon, this.hasUsableShield(dragon) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND)) {
         return true;
      } else {
         this.nextRaise = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() + 40L;
         return false;
      }
   }

   private boolean raise(EntityDragonBase dragon, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND && this.longswordRecovering(dragon)) {
         return false;
      } else {
         this.guardHand = hand;
         this.starting = true;

         try {
            dragon.startUsingItem(this.guardHand);
         } finally {
            this.starting = false;
         }

         long now = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
         this.guarding = true;
         if (!this.validUse(dragon)) {
            this.guarding = false;
            return false;
         } else {
            if (this.guardHand == InteractionHand.MAIN_HAND) {
               BladeMotion.begin(dragon, 7);
            }

            this.started = now;
            return true;
         }
      }
   }

   public void lower(EntityDragonBase dragon) {
      if (this.guarding) {
         if (dragon.isUsingItem() && dragon.getUsedItemHand() == this.guardHand) {
            dragon.stopUsingItem();
         }

         this.guarding = false;
         if (this.guardHand == InteractionHand.MAIN_HAND && BladeMotion.isGuard(dragon)) {
            boolean finishingRiposte = this.riderGuard && DragonForms.state(dragon).dragonmaid$getAction() == 9 && BladeMotion.age(dragon) < 11;
            if (!finishingRiposte) {
               BladeMotion.begin(dragon, 10);
            }
         }

         if (!this.rangedGuard && !this.riderGuard) {
            this.nextRaise = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() + 40L;
         }

         this.rangedGuard = this.riderGuard = false;
      }
   }

   public static void disable(EntityDragonBase dragon) {
      disable(dragon, 100);
   }

   public static void disable(EntityDragonBase dragon, int ticks) {
      DragonShield shield = of(dragon);
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && shield.guarding && isRaised(dragon)) {
         shield.lower(dragon);
         long now = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
         shield.shieldDisabledUntil = now + (long)ticks;
         shield.nextRaise = now;
         com.example.dragonmaid.util.DragonLevels.of(dragon).broadcastEntityEvent(dragon, (byte)30);
      }
   }

   public int guardAge(EntityDragonBase dragon) {
      if (SpecialWeapons.isLongsword(dragon.getUseItem())) {
         return dragon.getTicksUsingItem();
      } else {
         long now = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
         if (com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && DragonForms.state(dragon).dragonmaid$getAction() == 7) {
            this.started = now - (long)BladeMotion.age(dragon);
         }

         return (int)(now - this.started);
      }
   }

   public boolean pastWindup(EntityDragonBase dragon) {
      return this.guarding && com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime() - this.started >= 5L;
   }

   public void releaseIfInterrupted(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && this.guarding) {
         if (this.validUse(dragon) && dragon.isAlive() && !dragon.isNoAi() && !dragon.isSleeping() && !dragon.isPassenger() && DragonHands.unlocked(DragonForms.state(dragon).dragonmaid$getKnowledgeLevel())) {
            if (this.riderGuard) {
               if (this.validRiderGuard(dragon)) {
                  return;
               }
            } else if (this.validAutonomousGuard(dragon)) {
               return;
            }
         }

         this.lower(dragon);
      }
   }

   private boolean validAutonomousGuard(EntityDragonBase dragon) {
      if (!dragon.isVehicle() && dragon.getCommand() != 1 && dragon.getTarget() != null && dragon.getTarget().isAlive()) {
         long now = com.example.dragonmaid.util.DragonLevels.of(dragon).getGameTime();
         return this.rangedGuard ? now < this.rangedPressureUntil && SpecialWeapons.wingGuard(dragon) : now - this.started < (long)this.holdTicks(dragon);
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void startTaggedShield(LivingEntityUseItemEvent.Start event) {
      LivingEntity var2 = event.getEntity();
      if (var2 instanceof EntityDragonBase dragon) {
         if (of(dragon).starting) {
            if (of(dragon).guardHand == InteractionHand.MAIN_HAND) {
               if (SpecialWeapons.isDragonLongsword(event.getItem()) && !SpecialWeapons.isLongsword(event.getItem())) {
                  event.setDuration(72000);
               }
            } else if (event.getDuration() == 0 && event.getItem() == DragonHands.offHand(dragon)) {
               event.setDuration(72000);
            }

            return;
         }
      }

   }

   public interface Holder {
      DragonShield dragonmaid$shield();
   }
}
