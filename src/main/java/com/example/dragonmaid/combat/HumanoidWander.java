package com.example.dragonmaid.combat;

import com.example.dragonmaid.data.HumanoidWater;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

final class HumanoidWander {
   private static final int ROUTE_INTERVAL = 80;
   private static final int LAND_SEARCH_RADIUS = 8;
   private static final int SAMPLE_INTERVAL = 10;
   private static final int STALL_TICKS = 40;
   private static final int BLOCKED_TICKS = 160;
   private static final double WATER_RADIUS_SQUARED = 64.0;
   private final EntityDragonBase dragon;
   private Path route;
   private Vec3 waterOrigin;
   private BlockPos blockedNode;
   private int blockedUntil;
   private int previousNode;
   private int nextSample;
   private int lastProgress;
   private double bestDistance;

   HumanoidWander(EntityDragonBase dragon) {
      this.dragon = dragon;
   }

   void reset() {
      if (this.route != null && this.dragon.getNavigation().getPath() == this.route) {
         this.dragon.getNavigation().stop();
      }

      this.route = null;
      this.waterOrigin = null;
      this.blockedNode = null;
   }

   void tick(HumanoidHome home) {
      PathNavigation navigation = this.dragon.getNavigation();
      int now = this.dragon.tickCount;
      boolean wet = HumanoidWater.active(this.dragon);
      if (!wet) {
         this.waterOrigin = null;
      } else if (this.waterOrigin == null) {
         this.waterOrigin = this.dragon.position();
      }

      if (this.route != null && this.route == navigation.getPath() && !this.route.isDone()) {
         if (now >= this.nextSample) {
            this.measureProgress(now);
         }
      } else {
         this.route = null;
         if (navigation.isDone() && now % 80 == 0) {
            Vec3 destination = home.limitWander(wet ? this.waterDestination() : this.landDestination(false));
            if (destination != null && com.example.dragonmaid.util.DragonLevels.of(this.dragon).hasChunkAt(BlockPos.containing(destination))) {
               Path candidate = navigation.createPath(destination.x, destination.y, destination.z, 0);
               if (candidate != null && candidate.canReach()) {
                  if (this.blockedNode != null && now < this.blockedUntil) {
                     for (int i = candidate.getNextNodeIndex(); i < candidate.getNodeCount(); i++) {
                        if (this.blockedNode.equals(candidate.getNode(i).asBlockPos())) {
                           return;
                        }
                     }
                  }

                  if (navigation.moveTo(candidate, 0.8)) {
                     this.route = navigation.getPath();
                     this.previousNode = -1;
                     this.measureProgress(now);
                  }
               }
            }
         }
      }
   }

   private Vec3 waterDestination() {
      Vec3 destination = this.dragon.getFluidHeight(FluidTags.WATER) > 0.9 ? HumanoidWater.wander(this.dragon) : null;
      if (destination == null || destination.distanceToSqr(this.waterOrigin) > 64.0) {
         destination = this.landDestination(true);
      }

      return destination != null && destination.distanceToSqr(this.waterOrigin) <= 64.0 ? destination : null;
   }

   private Vec3 landDestination(boolean dryOnly) {
      BlockPos feet = this.dragon.blockPosition();
      int r = 8;
      if (!com.example.dragonmaid.util.DragonLevels.of(this.dragon).hasChunksAt(feet.getX() - r, feet.getZ() - r, feet.getX() + r, feet.getZ() + r)) {
         return null;
      } else {
         return dryOnly ? LandRandomPos.getPos(this.dragon, r, 4) : DefaultRandomPos.getPos(this.dragon, r, 4);
      }
   }

   private void measureProgress(int now) {
      int node = this.route.getNextNodeIndex();
      double distance = this.dragon.distanceToSqr(this.route.getNextEntityPos(this.dragon));
      this.nextSample = now + 10;
      if (node != this.previousNode || distance + 0.09 < this.bestDistance) {
         this.previousNode = node;
         this.bestDistance = distance;
         this.lastProgress = now;
      } else if (now - this.lastProgress >= 40) {
         this.blockedNode = this.route.getNextNode().asBlockPos();
         this.blockedUntil = now + 160;
         this.dragon.getNavigation().stop();
         this.route = null;
      }
   }
}
