package com.example.dragonmaid.inventory;

import com.example.dragonmaid.DragonMaidConfig;
import com.example.dragonmaid.accessory.DragonStorage;
import com.example.dragonmaid.combat.GuardEscort;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.mixin.ItemPickupTargetAccessor;
import com.iafenvoy.uranus.animation.IAnimatedEntity;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.uranus.object.entity.pathfinding.raycoms.AdvancedPathNavigate;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

public final class DragonBagPickupGoal extends Goal {
   private static final int RANGE = 8;
   private static final int NEARBY_RANGE = 4;
   private static final int POST_COMBAT_TICKS = 60;
   private final EntityDragonBase dragon;
   private ItemEntity target;
   private PathNavigation navigator;
   private BlockPos destination;
   private int nextScan;
   private int giveUpAt;
   private int skipUntil;
   private int failedId = -1;
   private int lootUntil;
   private boolean wasFighting;
   private boolean beforeReturn;

   public DragonBagPickupGoal(EntityDragonBase dragon) {
      this.dragon = dragon;
   }

   private static boolean canCollect(EntityDragonBase dragon) {
      return !com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && dragon.isTame() && dragon.getOwnerUUID() != null && dragon.isAlive() && dragon.getHealth() > 0.0F && !dragon.isModelDead() && !dragon.isNoAi() && !dragon.isSleeping() && !dragon.isPassenger() && !dragon.isVehicle();
   }

   private static boolean idle(EntityDragonBase dragon) {
      return canCollect(dragon) && dragon.canMove() && dragon.getCommand() != 1 && !dragon.isLeashed() && !DragonForms.state(dragon).dragonmaid$isReturningToRest() && dragon.getTarget() == null && dragon.burningTarget == null && !dragon.isBreathingFire() && !dragon.isTackling() && !dragon.lookingForRoostAIFlag && (dragon.getAnimation() == null || dragon.getAnimation() == IAnimatedEntity.NO_ANIMATION || dragon.getAnimation() == EntityDragonBase.ANIMATION_SPEAK) && DragonForms.state(dragon).dragonmaid$getAction() == 0;
   }

   private static boolean available(EntityDragonBase dragon, ItemEntity item) {
      if (item != null && item.isAlive() && item.level() == dragon.level() && !item.hasPickUpDelay()) {
         UUID reservedFor = ((ItemPickupTargetAccessor)item).dragonmaid$pickupTarget();
         return (reservedFor == null || reservedFor.equals(dragon.getUUID())) && DragonStorage.canPickup(dragon, item.getItem());
      } else {
         return false;
      }
   }

   private static boolean touching(EntityDragonBase dragon, ItemEntity item) {
      return dragon.getBoundingBox().inflate(2.0D, 0.75D, 2.0D).intersects(item.getBoundingBox()) && dragon.hasLineOfSight(item);
   }

   public static int tryCollect(EntityDragonBase dragon, ItemEntity item) {
      if (canCollect(dragon) && available(dragon, item) && touching(dragon, item)) {
         ItemStack original = item.getItem();
         ItemStack leftover = DragonStorage.insert(dragon, original);
         int taken = original.getCount() - leftover.getCount();
         if (taken <= 0) {
            return 0;
         } else {
            dragon.onItemPickup(item);
            dragon.take(item, taken);
            if (leftover.isEmpty()) {
               item.discard();
            } else {
               item.setItem(leftover);
            }

            return taken;
         }
      } else {
         return 0;
      }
   }

   public static void livingTick(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         DragonBagPickupGoal goal = ((DragonBagPickupGoal.Holder)dragon).dragonmaid$pickupGoal();
         if (goal != null) {
            goal.observeCombat();
         }

         if (Math.floorMod(dragon.tickCount + dragon.getId(), 5) == 0 && canCollect(dragon) && DragonStorage.hasPickupRoom(dragon)) {
            for(ItemEntity item : dragon.level().getEntitiesOfClass(ItemEntity.class, dragon.getBoundingBox().inflate(2.0D, 0.75D, 2.0D), (candidate) -> available(dragon, candidate))) {
               tryCollect(dragon, item);
            }

         }
      }
   }

   private void observeCombat() {
      if (this.dragon.getTarget() != null) {
         this.wasFighting = true;
         this.lootUntil = 0;
      } else if (this.wasFighting) {
         this.wasFighting = false;
         this.lootUntil = this.dragon.tickCount + 60;
         this.nextScan = 0;
      }

   }

   public static boolean deferEscort(EntityDragonBase dragon, LivingEntity owner) {
      DragonBagPickupGoal goal = ((DragonBagPickupGoal.Holder)dragon).dragonmaid$pickupGoal();
      return goal != null && goal.nearbyBeforeReturn(owner);
   }

   private boolean nearbyBeforeReturn(LivingEntity owner) {
      double limit = DragonMaidConfig.GUARD_TELEPORT_DISTANCE.get();
      if (this.dragon.tickCount < this.lootUntil && idle(this.dragon) && this.dragon.getCommand() == 2 && owner != null && owner.level() == this.dragon.level() && owner.isAlive() && !(this.dragon.distanceToSqr(owner) >= limit * limit) && DragonStorage.hasPickupRoom(this.dragon)) {
         if (this.target == null || !available(this.dragon, this.target) || !this.ownsRoute() && !touching(this.dragon, this.target)) {
            if (this.beforeReturn) {
               this.stop();
            }

            if (this.dragon.tickCount < this.nextScan) {
               return false;
            } else {
               this.nextScan = this.dragon.tickCount + 10;
               if (GuardEscort.hasChain(this.dragon)) {
                  return false;
               } else {
                  this.target = this.nearest(4, owner, limit);
                  if (this.target == null) {
                     return false;
                  } else {
                     this.beforeReturn = true;
                     this.start();
                     return this.target != null && (this.ownsRoute() || touching(this.dragon, this.target));
                  }
               }
            }
         } else {
            this.beforeReturn = true;
            return true;
         }
      } else {
         if (this.beforeReturn) {
            this.stop();
         }

         return false;
      }
   }

   public boolean canUse() {
      if (!this.beforeReturn || this.target == null || !idle(this.dragon) || this.dragon.tickCount >= this.lootUntil || !this.ownsRoute() && !touching(this.dragon, this.target)) {
         if (idle(this.dragon) && DragonStorage.hasPickupRoom(this.dragon) && this.dragon.getNavigation().isDone()) {
            if (this.dragon.tickCount < this.nextScan) {
               return false;
            } else {
               this.nextScan = this.dragon.tickCount + 10 + Math.floorMod(this.dragon.getId(), 4);
               if (GuardEscort.hasChain(this.dragon)) {
                  return false;
               } else {
                  boolean escorting = this.dragon.getCommand() == 2;
                  LivingEntity owner = escorting ? GuardEscort.owner(this.dragon) : null;
                  if (!escorting || owner != null && !(this.dragon.distanceToSqr(owner) > 64.0D)) {
                     this.target = this.nearest(8, owner, 8.0D);
                     return this.target != null;
                  } else {
                     return false;
                  }
               }
            }
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   private ItemEntity nearest(int range, LivingEntity owner, double ownerRange) {
      return (ItemEntity)com.example.dragonmaid.util.DragonLevels.of(this.dragon).getEntitiesOfClass(ItemEntity.class, this.dragon.getBoundingBox().inflate((double)range, 3.0D, (double)range), (item) -> (this.dragon.tickCount >= this.skipUntil || item.getId() != this.failedId) && this.dragon.isWithinRestriction(item.blockPosition()) && (owner == null || item.distanceToSqr(owner) <= ownerRange * ownerRange) && available(this.dragon, item)).stream().min(Comparator.comparingDouble((item) -> this.dragon.distanceToSqr(item))).orElse(null);
   }

   public void start() {
      if (!this.ownsRoute()) {
         if (this.target != null && idle(this.dragon) && (this.beforeReturn || this.dragon.getNavigation().isDone())) {
            this.giveUpAt = this.dragon.tickCount + 60;
            if (!touching(this.dragon, this.target)) {
               PathNavigation nav = this.dragon.getNavigation();
               if (!nav.moveTo(this.target.getX(), this.target.getY(), this.target.getZ(), 1.0D)) {
                  this.skipUnreachable();
               } else {
                  this.navigator = nav;
                  this.destination = destination(nav);
               }
            }
         } else {
            this.target = null;
         }
      }
   }

   private static BlockPos destination(PathNavigation nav) {
      BlockPos var10000;
      if (nav instanceof AdvancedPathNavigate iaf) {
         var10000 = iaf.getDestination();
      } else {
         var10000 = nav.getTargetPos();
      }

      return var10000;
   }

   private boolean ownsRoute() {
      return this.navigator != null && this.navigator == this.dragon.getNavigation() && this.destination != null && this.destination.equals(destination(this.navigator));
   }

   public boolean canContinueToUse() {
      return this.target != null && idle(this.dragon) && (!this.beforeReturn || this.dragon.tickCount < this.lootUntil) && (this.ownsRoute() || touching(this.dragon, this.target));
   }

   public void tick() {
      if (this.target != null) {
         if (idle(this.dragon) && available(this.dragon, this.target) && (!this.beforeReturn || this.dragon.tickCount < this.lootUntil)) {
            if (touching(this.dragon, this.target)) {
               tryCollect(this.dragon, this.target);
               this.stop();
            } else if (this.dragon.tickCount >= this.giveUpAt || this.navigator == null || this.navigator.isDone()) {
               this.skipUnreachable();
            }
         } else {
            this.stop();
         }

      }
   }

   private void skipUnreachable() {
      this.failedId = this.target.getId();
      this.skipUntil = this.dragon.tickCount + 80;
      this.stop();
   }

   public void stop() {
      if (this.ownsRoute()) {
         this.navigator.stop();
      }

      this.navigator = null;
      this.destination = null;
      this.target = null;
      this.beforeReturn = false;
   }

   public interface Holder {
      DragonBagPickupGoal dragonmaid$pickupGoal();
   }
}
