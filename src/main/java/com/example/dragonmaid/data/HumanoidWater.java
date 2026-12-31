package com.example.dragonmaid.data;

import com.example.dragonmaid.movement.HumanoidMoveControl;
import com.example.dragonmaid.movement.WaterMotion;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.MoverType;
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

   public static boolean active(DragonBaseEntity dragon) {
      return dragon.isInWater() && !dragon.isPassenger() && !dragon.isSleeping() && !dragon.isModelDead();
   }

   public static boolean submerged(DragonBaseEntity dragon) {
      return active(dragon) && dragon.isEyeInFluid(FluidTags.WATER);
   }

   public static boolean canDive(DragonBaseEntity dragon) {
      return dragon instanceof IceDragonEntity;
   }

   public static Vec3 breathOrigin(DragonBaseEntity dragon) {
      if (DragonForms.isHumanoid(dragon) && canDive(dragon) && submerged(dragon) && !dragon.onGround()) {
         double scale = (double)DragonForms.modelScale(dragon);
         double bodyYaw = Math.toRadians((double)dragon.yBodyRot);
         double headYaw = Math.toRadians((double)dragon.getYHeadRot());
         double pitch = Math.toRadians((double)Math.max(-90.0F, Math.min(90.0F, dragon.getXRot())));
         Vec3 anchor = dragon.position().add(0.0, 0.3 * scale, 0.0);
         Vec3 body = new Vec3(-Math.sin(bodyYaw), 0.0, Math.cos(bodyYaw));
         Vec3 face = new Vec3(-Math.sin(headYaw), 0.0, Math.cos(headYaw));
         Vec3 candidate = anchor.add(body.scale(1.15 * scale * Math.cos(pitch)))
            .add(face.scale(0.25 * scale * Math.cos(pitch)))
            .add(0.0, -1.15 * scale * Math.sin(pitch), 0.0);
         BlockHitResult hit = dragon.level().clip(new ClipContext(anchor, candidate, Block.COLLIDER, Fluid.NONE, dragon));
         if (hit.getType() == Type.BLOCK) {
            Vec3 delta = hit.getLocation().subtract(anchor);
            return delta.lengthSqr() < 1.0E-4 ? anchor : hit.getLocation().subtract(delta.normalize().scale(0.01));
         } else {
            return candidate;
         }
      } else {
         return dragon.getEyePosition();
      }
   }

   public static boolean travel(DragonBaseEntity dragon, Vec3 movement) {
      HumanoidMoveControl control = dragon.getMoveControl() instanceof HumanoidMoveControl human ? human : null;
      boolean inWater = active(dragon);
      if (inWater || control != null && control.remainingShoreExit() != null) {
         if (dragon.isLocalInstanceAuthoritative()) {
            boolean steering = control != null && control.steering();
            double error = WaterMotion.surfaceError(dragon.getFluidHeight(FluidTags.WATER), (double)dragon.getEyeHeight());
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
                  error = exit.y + 0.1 - dragon.getY();
               } else if (dragon.level().hasChunkAt(feet)) {
                  if (canDive(dragon) && dragon.level().getFluidState(eyes).is(FluidTags.WATER)) {
                     error = control.getWantedY() - dragon.getY();
                     surface = false;
                  } else {
                     error = WaterMotion.surfaceError(dragon.getFluidHeight(FluidTags.WATER), (double)dragon.getEyeHeight());
                  }
               }
            }

            if (surface) {
               error += WaterMotion.surfaceBob(dragon.tickCount, dragon.getId());
            }

            if (steering) {
               dragon.moveRelative(dragon.getSpeed() * 0.2F, new Vec3(movement.x, 0.0, movement.z));
            }

            Vec3 velocity = dragon.getDeltaMovement();
            dragon.setDeltaMovement(velocity.x, WaterMotion.verticalSpeed(velocity.y, error, shore), velocity.z);
            dragon.move(MoverType.SELF, dragon.getDeltaMovement());
            dragon.setDeltaMovement(dragon.getDeltaMovement().multiply(0.8, 1.0, 0.8));
            dragon.fallDistance = 0.0F;
         }

         dragon.calculateEntityAnimation(false);
         return true;
      } else {
         return false;
      }
   }

   private static Vec3 nearbyExit(DragonBaseEntity dragon, HumanoidMoveControl control) {
      Vec3 wanted = new Vec3(control.getWantedX(), control.getWantedY(), control.getWantedZ());
      if (safeExit(dragon, wanted)) {
         return wanted;
      } else {
         Path path = dragon.getNavigation().getPath();
         if (path == null) {
            return null;
         } else {
            int end = Math.min(path.getNodeCount(), path.getNextNodeIndex() + 4);

            for (int i = path.getNextNodeIndex(); i < end; i++) {
               Vec3 candidate = path.getEntityPosAtNode(dragon, i);
               if (safeExit(dragon, candidate)) {
                  return candidate;
               }
            }

            return null;
         }
      }
   }

   private static boolean safeExit(DragonBaseEntity dragon, Vec3 destination) {
      double dx = destination.x - dragon.getX();
      double dz = destination.z - dragon.getZ();
      double waterline = dragon.getY() + dragon.getFluidHeight(FluidTags.WATER);
      if (!(dx * dx + dz * dz > 12.25) && !(destination.y <= dragon.getY()) && !(destination.y > waterline + 1.25)) {
         BlockPos feet = BlockPos.containing(destination);
         return dragon.level().hasChunkAt(feet)
               && !dragon.level().getFluidState(feet).is(FluidTags.WATER)
               && !dragon.level().getBlockState(feet.below()).getCollisionShape(dragon.level(), feet.below()).isEmpty()
            ? dragon.level().noCollision(dragon, dragon.getBoundingBox().move(destination.subtract(dragon.position())).deflate(0.001))
            : false;
      } else {
         return false;
      }
   }

   public static Vec3 wander(DragonBaseEntity dragon) {
      if (canDive(dragon) && active(dragon)) {
         for (int attempt = 0; attempt < 10; attempt++) {
            BlockPos feet = dragon.blockPosition()
               .offset(dragon.getRandom().nextInt(13) - 6, dragon.getRandom().nextInt(7) - 3, dragon.getRandom().nextInt(13) - 6);
            Vec3 destination = Vec3.atBottomCenterOf(feet);
            BlockPos head = BlockPos.containing(destination.add(0.0, (double)dragon.getBbHeight(), 0.0));
            if (dragon.level().hasChunkAt(feet)
               && dragon.level().getFluidState(feet).is(FluidTags.WATER)
               && dragon.level().getFluidState(head).is(FluidTags.WATER)
               && dragon.level().noCollision(dragon, dragon.getBoundingBox().move(destination.subtract(dragon.position())))) {
               return destination;
            }
         }

         return null;
      } else {
         return null;
      }
   }
}
