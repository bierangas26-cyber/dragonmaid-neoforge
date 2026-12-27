package com.example.dragonmaid.movement;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.AmphibiousNodeEvaluator;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;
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
            BlockPathTypes from = this.getCachedBlockType(this.mob, current.x, current.y, current.z);
            if (from != BlockPathTypes.WATER && from != BlockPathTypes.WATER_BORDER) {
               return count;
            } else {
               double floor = this.getFloorLevel(new BlockPos(current.x, current.y, current.z));

               for(int dy = -1; dy <= 1; dy += 2) {
                  Direction direction = dy > 0 ? Direction.UP : Direction.DOWN;
                  Node next = this.findAcceptedNode(current.x, current.y + dy, current.z, 0, floor, direction, from);
                  if (next != null && next.type == BlockPathTypes.WATER_BORDER && this.isNeighborValid(next, current)) {
                     neighbors[count++] = next;
                  }
               }

               return count;
            }
         }

         public BlockPathTypes getBlockPathType(BlockGetter world, int x, int y, int z) {
            BlockPathTypes original = super.getBlockPathType(world, x, y, z);
            return HumanoidHazards.pathType(HumanoidAmphibiousNavigation.this.mob, world, x, y, z, HumanoidDoors.pathType(HumanoidAmphibiousNavigation.this.mob, world, new BlockPos(x, y, z), original));
         }
      };
      this.nodeEvaluator.setCanPassDoors(true);
      return new PathFinder(this.nodeEvaluator, maxNodes);
   }

   protected Vec3 getTempMobPos() {
      return this.mob.position();
   }

   protected @Nullable Path createPath(Set<BlockPos> targets, int regionOffset, boolean includeEntity, int accuracy, float range) {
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
