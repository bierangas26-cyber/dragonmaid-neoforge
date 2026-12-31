package com.example.dragonmaid.data;

import com.example.dragonmaid.movement.HumanoidMoveControl;
import com.example.dragonmaid.movement.WaterMotion;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class HumanoidWater {
   private HumanoidWater() {
   }

   public static boolean active(EntityDragonBase dragon) {
      return dragon.isInWater() && !dragon.isPassenger() && !dragon.isSleeping() && !dragon.isModelDead();
   }

   public static boolean submerged(EntityDragonBase dragon) {
      return active(dragon) && dragon.isEyeInFluid(FluidTags.WATER);
   }

   public static boolean canDive(EntityDragonBase dragon) {
      return dragon instanceof EntityIceDragon;
   }

   public static Vec3 breathOrigin(EntityDragonBase dragon) {
      if (DragonForms.isHumanoid(dragon) && canDive(dragon) && submerged(dragon) && !dragon.onGround()) {
         double scale = (double)DragonForms.modelScale(dragon);
         double bodyYaw = Math.toRadians((double)dragon.yBodyRot);
         double headYaw = Math.toRadians((double)dragon.getYHeadRot());
         double pitch = Math.toRadians((double)Math.max(-90.0F, Math.min(90.0F, dragon.getXRot())));
         Vec3 anchor = dragon.position().add(0.0D, 0.3D * scale, 0.0D);
         Vec3 body = new Vec3(-Math.sin(bodyYaw), 0.0D, Math.cos(bodyYaw));
         Vec3 face = new Vec3(-Math.sin(headYaw), 0.0D, Math.cos(headYaw));
         Vec3 candidate = anchor.add(body.scale(1.15D * scale * Math.cos(pitch))).add(face.scale(0.25D * scale * Math.cos(pitch))).add(0.0D, -1.15D * scale * Math.sin(pitch), 0.0D);
         BlockHitResult hit = com.example.dragonmaid.util.DragonLevels.of(dragon).clip(new ClipContext(anchor, candidate, Block.COLLIDER, Fluid.NONE, dragon));
         if (hit.getType() == Type.BLOCK) {
            Vec3 delta = hit.getLocation().subtract(anchor);
            return delta.lengthSqr() < 1.0E-4D ? anchor : hit.getLocation().subtract(delta.normalize().scale(0.01D));
         } else {
            return candidate;
         }
      } else {
         return dragon.getEyePosition();
      }
   }

   public static boolean travel(EntityDragonBase dragon, Vec3 movement) {
      MoveControl controller = dragon.getMoveControl();
      HumanoidMoveControl var10000;
      if (controller instanceof HumanoidMoveControl human) {
         var10000 = human;
      } else {
         var10000 = null;
      }

      HumanoidMoveControl control = var10000;
      boolean inWater = active(dragon);
      if (inWater || control != null && control.remainingShoreExit() != null) {
         if (dragon.isControlledByLocalInstance()) {
            boolean steering = control != null && control.steering();
            double errorR359 = WaterMotion.surfaceError(dragon.getFluidHeight(FluidTags.WATER), (double)dragon.getEyeHeight());
            boolean shore = false;
            boolean surface = true;
            if (steering) {
               Vec3 exit = inWater ? nearbyExit(dragon, control) : control.remainingShoreExit();
               BlockPos feet = BlockPos.containing(control.getWantedX(), control.getWantedY(), control.getWantedZ());
               BlockPos eyes = BlockPos.containing(control.getWantedX(), control.getWantedY() + (double)dragon.getEyeHeight(), control.getWantedZ());
               if (exit != null) {
                  if (inWater) {
                     control.rememberShoreExit(exit);
                  }

                  shore = true;
                  surface = false;
                  errorR359 = exit.y + 0.1D - dragon.getY();
               } else if (com.example.dragonmaid.util.DragonLevels.of(dragon).hasChunkAt(feet)) {
                  if (canDive(dragon) && com.example.dragonmaid.util.DragonLevels.of(dragon).getFluidState(eyes).is(FluidTags.WATER)) {
                     errorR359 = control.getWantedY() - dragon.getY();
                     surface = false;
                  } else {
                     errorR359 = WaterMotion.surfaceError(dragon.getFluidHeight(FluidTags.WATER), (double)dragon.getEyeHeight());
                  }
               }
            }

            if (surface) {
               errorR359 += WaterMotion.surfaceBob(dragon.tickCount, dragon.getId());
            }

            if (steering) {
               dragon.moveRelative(dragon.getSpeed() * 0.2F, new Vec3(movement.x, 0.0D, movement.z));
            }

            Vec3 velocity = dragon.getDeltaMovement();
            dragon.setDeltaMovement(velocity.x, WaterMotion.verticalSpeed(velocity.y, errorR359, shore), velocity.z);
            dragon.move(MoverType.SELF, dragon.getDeltaMovement());
            dragon.setDeltaMovement(dragon.getDeltaMovement().multiply(0.8D, 1.0D, 0.8D));
            dragon.fallDistance = 0.0F;
         }

         dragon.calculateEntityAnimation(false);
         return true;
      } else {
         return false;
      }
   }

   private static Vec3 nearbyExit(EntityDragonBase dragon, HumanoidMoveControl control) {
      Vec3 wanted = new Vec3(control.getWantedX(), control.getWantedY(), control.getWantedZ());
      if (safeExit(dragon, wanted)) {
         return wanted;
      } else {
         Path path = dragon.getNavigation().getPath();
         if (path == null) {
            return null;
         } else {
            int end = Math.min(path.getNodeCount(), path.getNextNodeIndex() + 4);

            for(int i = path.getNextNodeIndex(); i < end; ++i) {
               Vec3 candidate = path.getEntityPosAtNode(dragon, i);
               if (safeExit(dragon, candidate)) {
                  return candidate;
               }
            }

            return null;
         }
      }
   }

   private static boolean safeExit(EntityDragonBase dragon, Vec3 destination) {
      double dx = destination.x - dragon.getX();
      double dz = destination.z - dragon.getZ();
      double waterline = dragon.getY() + dragon.getFluidHeight(FluidTags.WATER);
      if (!(dx * dx + dz * dz > 12.25D) && !(destination.y <= dragon.getY()) && !(destination.y > waterline + 1.25D)) {
         BlockPos feet = BlockPos.containing(destination);
         return com.example.dragonmaid.util.DragonLevels.of(dragon).hasChunkAt(feet) && !com.example.dragonmaid.util.DragonLevels.of(dragon).getFluidState(feet).is(FluidTags.WATER) && !com.example.dragonmaid.util.DragonLevels.of(dragon).getBlockState(feet.below()).getCollisionShape(com.example.dragonmaid.util.DragonLevels.of(dragon), feet.below()).isEmpty() ? com.example.dragonmaid.util.DragonLevels.of(dragon).noCollision(dragon, dragon.getBoundingBox().move(destination.subtract(dragon.position())).deflate(0.001D)) : false;
      } else {
         return false;
      }
   }

   public static Vec3 wander(EntityDragonBase dragon) {
      if (canDive(dragon) && active(dragon)) {
         for(int attempt = 0; attempt < 10; ++attempt) {
            BlockPos feet = dragon.blockPosition().offset(dragon.getRandom().nextInt(13) - 6, dragon.getRandom().nextInt(7) - 3, dragon.getRandom().nextInt(13) - 6);
            Vec3 destination = Vec3.atBottomCenterOf(feet);
            BlockPos head = BlockPos.containing(destination.add(0.0D, (double)dragon.getBbHeight(), 0.0D));
            if (com.example.dragonmaid.util.DragonLevels.of(dragon).hasChunkAt(feet) && com.example.dragonmaid.util.DragonLevels.of(dragon).getFluidState(feet).is(FluidTags.WATER) && com.example.dragonmaid.util.DragonLevels.of(dragon).getFluidState(head).is(FluidTags.WATER) && com.example.dragonmaid.util.DragonLevels.of(dragon).noCollision(dragon, dragon.getBoundingBox().move(destination.subtract(dragon.position())))) {
               return destination;
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
