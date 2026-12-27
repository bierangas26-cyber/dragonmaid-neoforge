package com.example.dragonmaid.combat;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.util.dragon.DragonUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class HumanoidHome {
   private static final int PATH_INTERVAL = 40;
   private static final int MAX_FAILED_PATHS = 3;
   private static final int NO_PROGRESS_TICKS = 200;
   private final EntityDragonBase dragon;
   private BlockPos home;
   private boolean navigating;
   private int nextPathTick;
   private int failedPaths;
   private int lastProgressTick;
   private int quietSinceTick;
   private double closestDistance;
   private Boolean previousSleepTime;

   HumanoidHome(EntityDragonBase dragon) {
      this.dragon = dragon;
   }

   void reset() {
      if (this.navigating) {
         this.dragon.getNavigation().stop();
      }

      this.navigating = false;
      this.home = null;
      this.failedPaths = 0;
      this.nextPathTick = 0;
      this.quietSinceTick = this.dragon.tickCount;
      this.previousSleepTime = null;
   }

   private BlockPos currentHome() {
      return this.dragon.isTame() && this.dragon.hasHomePosition && this.dragon.homePos != null && DragonUtils.isInHomeDimension(this.dragon) ? this.dragon.homePos.getPosition() : null;
   }

   boolean move() {
      BlockPos current = this.currentHome();
      if (current != null && this.dragon.getCommand() == 0 && !this.dragon.isPassenger() && !this.dragon.isVehicle()) {
         if (!current.equals(this.home)) {
            this.reset();
            this.home = current.immutable();
            this.closestDistance = this.dragon.distanceToSqr(Vec3.atCenterOf(this.home));
            this.lastProgressTick = this.dragon.tickCount;
         }

         boolean sleepTime = IafCommonConfig.INSTANCE.dragon.sleep.getValue() && !this.dragon.isTimeToWake();
         if (this.previousSleepTime == null || this.previousSleepTime != sleepTime) {
            this.failedPaths = 0;
            this.previousSleepTime = sleepTime;
         }

         Vec3 destination = Vec3.atCenterOf(this.home);
         double distance = this.dragon.distanceToSqr(destination);
         double arrival = Math.max(1.0D, (double)this.dragon.getBbWidth() * 10.0D);
         double wanderRadius = Math.max(1.0D, (double)this.dragon.getRestrictRadius());
         boolean returning = sleepTime ? distance > arrival : distance > wanderRadius * wanderRadius;
         if (!returning) {
            if (this.navigating) {
               this.dragon.getNavigation().stop();
            }

            this.navigating = false;
            this.failedPaths = 0;
            this.closestDistance = distance;
            this.lastProgressTick = this.dragon.tickCount;
            return false;
         } else {
            if (distance + 1.0D < this.closestDistance) {
               this.closestDistance = distance;
               this.lastProgressTick = this.dragon.tickCount;
               this.failedPaths = 0;
            }

            if (this.navigating && (this.dragon.getNavigation().isDone() || this.dragon.tickCount - this.lastProgressTick >= 200)) {
               this.dragon.getNavigation().stop();
               this.navigating = false;
               ++this.failedPaths;
            }

            if (this.failedPaths >= 3) {
               if (sleepTime && this.dragon.tickCount - this.quietSinceTick >= 20 && this.dragon.onGround() && !this.dragon.isInWater() && !this.dragon.isFlying() && !this.dragon.isHovering() && this.dragon.getTarget() == null && this.dragon.getPassengers().isEmpty()) {
                  this.dragon.setInSittingPose(true);
                  if (this.dragon.isSleeping()) {
                     return true;
                  }
               }

               if (!sleepTime && this.dragon.tickCount >= this.nextPathTick + 200) {
                  this.failedPaths = 0;
               }

               return false;
            } else {
               if (!this.navigating && this.dragon.tickCount >= this.nextPathTick) {
                  this.nextPathTick = this.dragon.tickCount + 40;
                  Level waypoint = com.example.dragonmaid.util.DragonLevels.of(this.dragon);
                  if (waypoint instanceof ServerLevel) {
                     ServerLevel level = (ServerLevel)waypoint;
                     Vec3 waypointR595 = distance > 576.0D ? this.localWaypoint(level, destination) : destination;
                     if (waypointR595 != null && level.hasChunkAt(BlockPos.containing(waypointR595)) && this.dragon.getNavigation().moveTo(waypointR595.x, waypointR595.y, waypointR595.z, 1.0D)) {
                        this.navigating = true;
                        this.lastProgressTick = this.dragon.tickCount;
                     } else {
                        ++this.failedPaths;
                     }
                  } else {
                     ++this.failedPaths;
                  }
               }

               return true;
            }
         }
      } else {
         this.reset();
         return false;
      }
   }

   private Vec3 localWaypoint(ServerLevel level, Vec3 destination) {
      Vec3 origin = this.dragon.position();
      Vec3 direction = destination.subtract(origin);
      double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
      if (horizontal < 0.01D) {
         return null;
      } else {
         double forwardX = direction.x / horizontal;
         double forwardZ = direction.z / horizontal;
         double[] offsets = new double[]{0.0D, 0.45D, -0.45D};

         for(int i = 0; i < offsets.length; ++i) {
            double side = offsets[(i + this.failedPaths) % offsets.length];
            double x = origin.x + forwardX * 12.0D - forwardZ * 12.0D * side;
            double z = origin.z + forwardZ * 12.0D + forwardX * 12.0D * side;
            Vec3 point = new Vec3(x, origin.y + Math.max(-3.0D, Math.min(3.0D, direction.y)), z);
            if (level.hasChunkAt(BlockPos.containing(point))) {
               return point;
            }
         }

         return null;
      }
   }

   Vec3 limitWander(Vec3 position) {
      BlockPos current = this.currentHome();
      if (position != null && current != null) {
         double radius = Math.max(1.0D, (double)this.dragon.getRestrictRadius());
         return position.distanceToSqr(Vec3.atCenterOf(current)) <= radius * radius ? position : null;
      } else {
         return position;
      }
   }
}
