package com.example.dragonmaid.movement;

import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "dragonmaid"
)
public final class HumanoidDoors {
   private static final Map<ServerLevel, Map<BlockPos, HumanoidDoors.Opened>> OPENED = new WeakHashMap();
   private HumanoidDoors.Passage alignment;

   public HumanoidDoors() {
   }

   static boolean canOpen(Mob mob) {
      if (mob instanceof EntityDragonBase dragon) {
         if (DragonForms.isHumanoid(dragon) && dragon.isAlive() && !dragon.isModelDead() && DragonForms.state(dragon).dragonmaid$getKnowledgeLevel() >= 2) {
            return true;
         }
      }

      return false;
   }

   static BlockPathTypes pathType(Mob mob, BlockGetter view, BlockPos pos, BlockPathTypes original) {
      if (original != BlockPathTypes.DOOR_WOOD_CLOSED && original != BlockPathTypes.DOOR_OPEN) {
         return original;
      } else {
         BlockState state = view.getBlockState(pos);
         Block lower = state.getBlock();
         if (lower instanceof DoorBlock) {
            DoorBlock door = (DoorBlock)lower;
            if (door.type().canOpenByHand()) {
               if (original == BlockPathTypes.DOOR_WOOD_CLOSED && !canOpen(mob)) {
                  return original;
               }

               BlockPos lowerR443 = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
               return passage(mob, view, lowerR443, canOpen(mob)) == null ? BlockPathTypes.BLOCKED : original;
            }
         }

         return original;
      }
   }

   private static HumanoidDoors.Passage passage(Mob mob, BlockGetter view, BlockPos first, boolean allowOpening) {
      if (!mob.level().hasChunkAt(first)) {
         return null;
      } else {
         BlockState state = view.getBlockState(first);
         Block facing = state.getBlock();
         if (facing instanceof DoorBlock) {
            DoorBlock door = (DoorBlock)facing;
            if (door.type().canOpenByHand() && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && (state.getValue(DoorBlock.OPEN) || allowOpening)) {
               Direction facingR934 = (Direction)state.getValue(DoorBlock.FACING);
               double x = (double)first.getX() + 0.5D;
               double z = (double)first.getZ() + 0.5D;
               if (fits(mob, view, first, (BlockPos)null, x, z)) {
                  return new HumanoidDoors.Passage(first, (BlockPos)null, x, z, facingR934);
               }

               for(Direction side : new Direction[]{facingR934.getClockWise(), facingR934.getCounterClockWise()}) {
                  BlockPos second = first.relative(side);
                  if (mob.level().hasChunkAt(second)) {
                     BlockState other = view.getBlockState(second);
                     Block midX = other.getBlock();
                     if (midX instanceof DoorBlock) {
                        DoorBlock secondDoor = (DoorBlock)midX;
                        if (secondDoor.type().canOpenByHand() && other.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && ((Direction)other.getValue(DoorBlock.FACING)).getAxis() == facingR934.getAxis() && (other.getValue(DoorBlock.OPEN) || allowOpening)) {
                           double midXR715 = x + (double)side.getStepX() * 0.5D;
                           double midZ = z + (double)side.getStepZ() * 0.5D;
                           if (fits(mob, view, first, second, midXR715, midZ)) {
                              return new HumanoidDoors.Passage(first, second, midXR715, midZ, facingR934);
                           }
                        }
                     }
                  }
               }

               return null;
            }
         }

         return null;
      }
   }

   private static boolean fits(Mob mob, BlockGetter view, BlockPos first, BlockPos second, double x, double z) {
      double half = (double)mob.getBbWidth() * 0.5D;
      double epsilon = 1.0E-5D;
      AABB bounds = new AABB(x - half + epsilon, (double)first.getY() + epsilon, z - half + epsilon, x + half - epsilon, (double)((float)first.getY() + mob.getBbHeight()) - epsilon, z + half - epsilon);
      int minX = Mth.floor(bounds.minX);
      int maxX = Mth.floor(bounds.maxX);
      int minY = Mth.floor(bounds.minY);
      int maxY = Mth.floor(bounds.maxY);
      int minZ = Mth.floor(bounds.minZ);
      int maxZ = Mth.floor(bounds.maxZ);
      CollisionContext context = CollisionContext.of(mob);

      for(int bx = minX; bx <= maxX; ++bx) {
         for(int bz = minZ; bz <= maxZ; ++bz) {
            BlockPos column = new BlockPos(bx, minY, bz);
            if (!mob.level().hasChunkAt(column)) {
               return false;
            }

            for(int by = minY; by <= maxY; ++by) {
               BlockPos pos = new BlockPos(bx, by, bz);
               BlockState state = view.getBlockState(pos);
               if (state.getBlock() instanceof DoorBlock && (sameDoor(pos, first) || sameDoor(pos, second))) {
                  state = (BlockState)state.setValue(DoorBlock.OPEN, true);
               }

               VoxelShape shape = state.getCollisionShape(view, pos, context);

               for(AABB box : shape.toAabbs()) {
                  if (box.move(pos).intersects(bounds)) {
                     return false;
                  }
               }
            }
         }
      }

      return true;
   }

   private static boolean sameDoor(BlockPos pos, BlockPos lower) {
      return lower != null && pos.getX() == lower.getX() && pos.getZ() == lower.getZ() && (pos.getY() == lower.getY() || pos.getY() == lower.getY() + 1);
   }

   void beforeNavigation(Mob mob, PathNavigation navigation) {
      this.alignment = null;
      if (canOpen(mob)) {
         Level path = mob.level();
         if (path instanceof ServerLevel) {
            ServerLevel level = (ServerLevel)path;
            Path pathR807 = navigation.getPath();
            if (pathR807 != null && !pathR807.isDone()) {
               int start = Math.max(0, pathR807.getNextNodeIndex() - 1);
               int end = Math.min(pathR807.getNodeCount(), pathR807.getNextNodeIndex() + 3);

               for(int i = start; i < end; ++i) {
                  BlockPos node = pathR807.getNodePos(i);

                  for(int up = 0; up <= 1; ++up) {
                     BlockPos pos = node.above(up);
                     if (level.hasChunkAt(pos)) {
                        BlockState state = level.getBlockState(pos);
                        Block lower = state.getBlock();
                        if (lower instanceof DoorBlock) {
                           DoorBlock door = (DoorBlock)lower;
                           if (door.type().canOpenByHand()) {
                              BlockPos lowerR834 = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
                              if (!(mob.distanceToSqr(Vec3.atCenterOf(lowerR834)) > 6.25D)) {
                                 HumanoidDoors.Passage candidate = passage(mob, level, lowerR834, true);
                                 if (candidate != null) {
                                    open(level, mob, candidate.first());
                                    if (candidate.second() != null) {
                                       open(level, mob, candidate.second());
                                    }

                                    if (candidate.second() != null) {
                                       this.alignment = candidate;
                                    }

                                    return;
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               return;
            }

            return;
         }
      }

   }

   void afterNavigation(Mob mob, PathNavigation navigation, double speed) {
      if (this.alignment != null && canOpen(mob)) {
         Path path = navigation.getPath();
         if (path != null && !path.isDone()) {
            Vec3 next = path.getNextEntityPos(mob);
            double x = this.alignment.facing().getAxis() == Axis.Z ? this.alignment.x() : next.x;
            double z = this.alignment.facing().getAxis() == Axis.X ? this.alignment.z() : next.z;
            mob.getMoveControl().setWantedPosition(x, next.y, z, speed);
         }
      }
   }

   private static void open(ServerLevel level, Mob mob, BlockPos pos) {
      if (level.hasChunkAt(pos)) {
         BlockState state = level.getBlockState(pos);
         Block var5 = state.getBlock();
         if (var5 instanceof DoorBlock) {
            DoorBlock door = (DoorBlock)var5;
            if (door.type().canOpenByHand() && !state.getValue(DoorBlock.OPEN)) {
               door.setOpen(mob, level, state, pos, true);
               if (level.getBlockState(pos).getBlock() == door && level.getBlockState(pos).getValue(DoorBlock.OPEN)) {
                  ((Map)OPENED.computeIfAbsent(level, (ignored) -> new HashMap())).putIfAbsent(pos.immutable(), new HumanoidDoors.Opened(door, level.getGameTime()));
               }

               return;
            }
         }

      }
   }

   @SubscribeEvent
   public static void serverTick(TickEvent.ServerTickEvent event) {
      if (event.phase == Phase.END && event.getServer().getTickCount() % 10 == 0 && !OPENED.isEmpty()) {
         Iterator<Map.Entry<ServerLevel, Map<BlockPos, HumanoidDoors.Opened>>> worlds = OPENED.entrySet().iterator();

         while(worlds.hasNext()) {
            Map.Entry<ServerLevel, Map<BlockPos, HumanoidDoors.Opened>> world = (Map.Entry)worlds.next();
            ServerLevel level = (ServerLevel)world.getKey();
            if (level.getServer() == event.getServer()) {
               Iterator<Map.Entry<BlockPos, HumanoidDoors.Opened>> it = ((Map)world.getValue()).entrySet().iterator();

               while(it.hasNext()) {
                  Map.Entry<BlockPos, HumanoidDoors.Opened> entry = (Map.Entry)it.next();
                  BlockPos pos = (BlockPos)entry.getKey();
                  if (!level.hasChunkAt(pos)) {
                     it.remove();
                  } else {
                     BlockState state = level.getBlockState(pos);
                     if (state.getBlock() == ((HumanoidDoors.Opened)entry.getValue()).block() && state.getValue(DoorBlock.OPEN) && !state.getValue(DoorBlock.POWERED)) {
                        if (level.getGameTime() - ((HumanoidDoors.Opened)entry.getValue()).since() >= 20L) {
                           AABB occupied = (new AABB(pos)).expandTowards(0.0D, 1.0D, 0.0D).inflate(0.65D, 0.0D, 0.65D);
                           if (level.getEntitiesOfClass(LivingEntity.class, occupied, (e) -> e.isAlive()).isEmpty()) {
                              ((HumanoidDoors.Opened)entry.getValue()).block().setOpen((Entity)null, level, state, pos, false);
                              it.remove();
                           }
                        }
                     } else {
                        it.remove();
                     }
                  }
               }

               if (((Map)world.getValue()).isEmpty()) {
                  worlds.remove();
               }
            }
         }

      }
   }

   private static record Opened(DoorBlock block, long since) {
   }

   private static record Passage(BlockPos first, BlockPos second, double x, double z, Direction facing) {
   }
}
