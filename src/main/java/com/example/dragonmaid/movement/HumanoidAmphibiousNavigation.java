package com.example.dragonmaid.movement;

import net.minecraft.world.level.pathfinder.PathfindingContext;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.AmphibiousNodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class HumanoidAmphibiousNavigation extends AmphibiousPathNavigation {
   private final HumanoidDoors doors = new HumanoidDoors();

   public HumanoidAmphibiousNavigation(Mob mob, Level level) {
      super(mob, level);
   }

   protected PathFinder createPathFinder(int maxNodes) {
      this.nodeEvaluator = new AmphibiousNodeEvaluator(false) {
         public int getNeighbors(Node[] neighbors, Node current) {
            int count = super.getNeighbors(neighbors, current);
            PathType from = this.getCachedPathType(current.x, current.y, current.z);
            if (from != PathType.WATER && from != PathType.WATER_BORDER) {
               return count;
            } else {
               double floor = this.getFloorLevel(new BlockPos(current.x, current.y, current.z));

               for (int dy = -1; dy <= 1; dy += 2) {
                  Direction direction = dy > 0 ? Direction.UP : Direction.DOWN;
                  Node next = this.findAcceptedNode(current.x, current.y + dy, current.z, 0, floor, direction, from);
                  if (next != null && next.type == PathType.WATER_BORDER && this.isNeighborValid(next, current)) {
                     neighbors[count++] = next;
                  }
               }

               return from == PathType.WATER_BORDER ? this.addShoreNeighbors(neighbors, current, count) : count;
            }
         }

         private int addShoreNeighbors(Node[] neighbors, Node current, int count) {
            Level level = HumanoidAmphibiousNavigation.this.level;
            BlockPos source = current.asBlockPos();
            BlockPos wet = level.getFluidState(source).is(FluidTags.WATER) ? source : source.below();
            FluidState fluid = level.getFluidState(wet);
            if (!fluid.is(FluidTags.WATER)) {
               return count;
            } else {
               double surface = (double)((float)wet.getY() + fluid.getHeight(level, wet));
               double radius = (double)this.mob.getBbWidth() * 0.5;

               for (Direction direction : Plane.HORIZONTAL) {
                  for (int rise = 1; rise <= 2; rise++) {
                     BlockPos feet = source.relative(direction).above(rise);
                     BlockPos bank = feet.below();
                     VoxelShape shape = level.getBlockState(bank).getCollisionShape(level, bank);
                     if (!shape.isEmpty() && getPathTypeFromState(level, bank) != PathType.FENCE && level.getFluidState(feet).isEmpty()) {
                        double landing = (double)bank.getY() + shape.max(Axis.Y);
                        if (!(landing <= surface) && !(landing > surface + 1.25)) {
                           double x = (double)feet.getX() + 0.5;
                           double z = (double)feet.getZ() + 0.5;
                           AABB lip = new AABB(x - radius, landing + 0.001, z - radius, x + radius, landing + (double)this.mob.getBbHeight(), z + radius)
                              .expandTowards((double)(-direction.getStepX()), 0.0, (double)(-direction.getStepZ()));
                           if (level.noCollision(this.mob, lip)) {
                              Node next = this.findAcceptedNode(feet.getX(), feet.getY(), feet.getZ(), 0, landing, direction, PathType.WATER_BORDER);
                              if (next != null && this.isNeighborValid(next, current)) {
                                 boolean alreadyLinked = false;

                                 for (int i = 0; i < count; i++) {
                                    alreadyLinked |= neighbors[i].equals(next);
                                 }

                                 if (!alreadyLinked && count < neighbors.length) {
                                    neighbors[count++] = next;
                                 }
                                 break;
                              }
                           }
                        }
                     }
                  }
               }

               return count;
            }
         }

         public PathType getPathType(PathfindingContext context, int x, int y, int z) {
            BlockGetter world = context.level();
            PathType original = super.getPathType(context, x, y, z);
            return HumanoidHazards.pathType(
               HumanoidAmphibiousNavigation.this.mob,
               world,
               x,
               y,
               z,
               HumanoidDoors.pathType(HumanoidAmphibiousNavigation.this.mob, world, new BlockPos(x, y, z), original)
            );
         }
      };
      this.nodeEvaluator.setCanPassDoors(true);
      return new PathFinder(this.nodeEvaluator, maxNodes);
   }

   protected Vec3 getTempMobPos() {
      return this.mob.position();
   }

   protected double getGroundY(Vec3 wanted) {
      if (this.mob.isInWater()) {
         return wanted.y;
      } else {
         BlockPos support = BlockPos.containing(wanted).below();
         VoxelShape shape = this.level.getBlockState(support).getCollisionShape(this.level, support);
         return shape.isEmpty() ? wanted.y : (double)support.getY() + shape.max(Axis.Y);
      }
   }

   @Nullable
   protected Path createPath(Set<BlockPos> targets, int regionOffset, boolean includeEntity, int accuracy, float range) {
      this.nodeEvaluator.setCanOpenDoors(HumanoidDoors.canOpen(this.mob));
      return super.createPath(targets, regionOffset, includeEntity, accuracy, range);
   }

   public void tick() {
      this.nodeEvaluator.setCanOpenDoors(HumanoidDoors.canOpen(this.mob));
      this.doors.beforeNavigation(this.mob, this);
      super.tick();
      this.doors.afterNavigation(this.mob, this, this.speedModifier);
   }
}
