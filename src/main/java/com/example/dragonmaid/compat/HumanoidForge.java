package com.example.dragonmaid.compat;

import com.example.dragonmaid.combat.GuardEscort;
import com.example.dragonmaid.combat.HumanoidCombat;
import com.example.dragonmaid.combat.HumanoidTargetGoal;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidWater;
import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.block.BlockEntityDragonForge;
import com.iafenvoy.iceandfire.entity.block.BlockEntityDragonForgeInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class HumanoidForge {
   public static final double RANGE = 8.0D;
   public static final double ESCORT_WORK_DISTANCE = 8.0D;
   private static final int SEARCH_RADIUS = (int)Math.ceil(8.0D);
   public static final int ACTION = 4;

   private HumanoidForge() {
   }

   public static boolean eligible(EntityDragonBase dragon) {
      return DragonForms.isHumanoid(dragon) && dragon.isTame() && dragon.getDragonStage() >= 3 && !HumanoidFlight.airborne(dragon) && !DragonForms.state(dragon).dragonmaid$isRecoveryRest() && !DragonForms.state(dragon).dragonmaid$isReturningToRest() && dragon.isAlive() && !dragon.isModelDead() && !dragon.isSleeping() && !dragon.isNoAi() && !dragon.isPassenger() && !dragon.isVehicle() && commandAllowsWork(dragon) && (dragon.getTarget() == null || !HumanoidTargetGoal.isEnemy(dragon, dragon.getTarget()));
   }

   private static boolean commandAllowsWork(EntityDragonBase dragon) {
      int command = dragon.getCommand();
      if (command != 0 && command != 1) {
         if (command != 2) {
            return false;
         } else {
            LivingEntity owner = GuardEscort.owner(dragon);
            return owner != null && dragon.distanceToSqr(owner) <= 64.0D;
         }
      } else {
         return true;
      }
   }

   public static BlockEntityDragonForge readyCore(EntityDragonBase dragon, BlockPos input) {
      if (input != null && eligible(dragon) && com.example.dragonmaid.util.DragonLevels.of(dragon).hasChunkAt(input)) {
         Level level = com.example.dragonmaid.util.DragonLevels.of(dragon);
         if (!(level.getBlockEntity(input) instanceof BlockEntityDragonForgeInput)) {
            return null;
         } else {
            Block block = level.getBlockState(input).getBlock();
            int type = block == IafBlocks.DRAGONFORGE_FIRE_INPUT.get() ? 0 : (block == IafBlocks.DRAGONFORGE_ICE_INPUT.get() ? 1 : (block == IafBlocks.DRAGONFORGE_LIGHTNING_INPUT.get() ? 2 : -1));
            if (type != dragon.dragonType.getIntFromType()) {
               return null;
            } else {
               Vec3 target = Vec3.atCenterOf(input);
               Vec3 mouth = HumanoidWater.breathOrigin(dragon);
               if (mouth.distanceToSqr(target) > 64.0D) {
                  return null;
               } else {
                  BlockHitResult hit = level.clip(new ClipContext(mouth, target, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, dragon));
                  if (hit.getType() != Type.MISS && !hit.getBlockPos().equals(input)) {
                     return null;
                  } else {
                     for(Direction side : Plane.HORIZONTAL) {
                        BlockPos corePos = input.relative(side);
                        if (level.hasChunkAt(corePos)) {
                           BlockEntity var12 = level.getBlockEntity(corePos);
                           if (var12 instanceof BlockEntityDragonForge) {
                              BlockEntityDragonForge core = (BlockEntityDragonForge)var12;
                              if (core.getFireType(core.getBlockState().getBlock()) == type && core.assembled() && core.canSmelt()) {
                                 return core;
                              }
                           }
                        }
                     }

                     return null;
                  }
               }
            }
         }
      } else {
         return null;
      }
   }

   public static boolean isWorking(EntityDragonBase dragon) {
      return DragonForms.state(dragon).dragonmaid$getAction() == 4 && readyCore(dragon, dragon.burningTarget) != null;
   }

   public static boolean tryWork(EntityDragonBase dragon) {
      if (com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide) {
         return false;
      } else {
         BlockEntityDragonForge core = readyCore(dragon, dragon.burningTarget);
         if (core == null) {
            dragon.burningTarget = null;
            if (eligible(dragon) && dragon.tickCount % 20 == 0) {
               Vec3 eye = HumanoidWater.breathOrigin(dragon);
               BlockPos center = BlockPos.containing(eye);
               double nearest = Double.MAX_VALUE;

               for(BlockPos pos : BlockPos.betweenClosed(center.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS), center.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
                  double distance = eye.distanceToSqr(Vec3.atCenterOf(pos));
                  if (!(distance > 64.0D) && !(distance >= nearest) && com.example.dragonmaid.util.DragonLevels.of(dragon).hasChunkAt(pos)) {
                     Block block = com.example.dragonmaid.util.DragonLevels.of(dragon).getBlockState(pos).getBlock();
                     if (block == IafBlocks.DRAGONFORGE_FIRE_INPUT.get() || block == IafBlocks.DRAGONFORGE_ICE_INPUT.get() || block == IafBlocks.DRAGONFORGE_LIGHTNING_INPUT.get()) {
                        BlockEntityDragonForge candidate = readyCore(dragon, pos);
                        if (candidate != null) {
                           core = candidate;
                           dragon.burningTarget = pos.immutable();
                           nearest = distance;
                        }
                     }
                  }
               }
            }
         }

         if (core == null) {
            if (DragonForms.state(dragon).dragonmaid$getAction() == 4) {
               HumanoidCombat.stopBreath(dragon);
               DragonForms.state(dragon).dragonmaid$setAction(0);
            }

            return false;
         } else {
            Vec3 target = Vec3.atCenterOf(dragon.burningTarget);
            dragon.getNavigation().stop();
            dragon.getLookControl().setLookAt(target.x, target.y, target.z, 30.0F, 30.0F);
            if (dragon.getCommand() == 1 && dragon.isOrderedToSit()) {
               double dx = target.x - dragon.getX();
               double dz = target.z - dragon.getZ();
               if (dx * dx + dz * dz > 1.0E-8D) {
                  float yaw = (float)(Mth.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
                  float turn = Mth.clamp(Mth.wrapDegrees(yaw - dragon.getYRot()), -10.0F, 10.0F);
                  dragon.setYRot(dragon.getYRot() + turn);
                  dragon.yBodyRot = dragon.getYRot();
               }

               dragon.getLookControl().tick();
            }

            DragonForms.state(dragon).dragonmaid$setAction(4);
            ForgeCooperation.fuelHuman(core, dragon);
            HumanoidCombat.forgeStream(dragon, target);
            return true;
         }
      }
   }
}
