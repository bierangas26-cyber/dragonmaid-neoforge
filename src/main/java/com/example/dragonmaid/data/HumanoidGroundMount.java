package com.example.dragonmaid.data;

import com.example.dragonmaid.movement.HumanoidFlight;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityGorgon;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.phys.Vec3;

public final class HumanoidGroundMount {
   private static final ThreadLocal<HumanoidGroundMount.RestoringRider> RESTORING = new ThreadLocal();

   private HumanoidGroundMount() {
   }

   public static boolean restoreRider(ServerPlayer player, Entity vehicle, boolean force) {
      if (vehicle instanceof EntityDragonBase dragon) {
         if (DragonForms.isHumanoid(dragon)) {
            HumanoidGroundMount.RestoringRider previous = (HumanoidGroundMount.RestoringRider)RESTORING.get();
            RESTORING.set(new HumanoidGroundMount.RestoringRider(player, dragon));

            boolean var5;
            try {
               var5 = player.startRiding(dragon, force);
            } finally {
               if (previous == null) {
                  RESTORING.remove();
               } else {
                  RESTORING.set(previous);
               }

            }

            return var5;
         }
      }

      return player.startRiding(vehicle, force);
   }

   public static boolean isRestoringRider(Player player, EntityDragonBase dragon) {
      HumanoidGroundMount.RestoringRider restoring = (HumanoidGroundMount.RestoringRider)RESTORING.get();
      return restoring != null && restoring.player() == player && restoring.dragon() == dragon;
   }

   public static boolean eligible(EntityDragonBase dragon, Entity passenger) {
      if (passenger instanceof Player player) {
         if (canRemainMounted(dragon, player) && DragonForms.withinManagementReach(dragon, player)) {
            return true;
         }
      }

      return false;
   }

   public static boolean canRemainMounted(EntityDragonBase dragon, Entity passenger) {
      if (passenger instanceof Player player) {
         if (DragonForms.isHumanoid(dragon) && DragonForms.hasManagementPermission(dragon, player) && dragon.getDragonStage() >= 3 && !dragon.isPassenger() && !dragon.isNoAi() && !EntityGorgon.isStoneMob(dragon)) {
            return true;
         }
      }

      return false;
   }

   public static boolean active(EntityDragonBase dragon) {
      return DragonForms.isHumanoid(dragon) && dragon.getControllingPassenger() instanceof Player;
   }

   public static boolean mount(EntityDragonBase dragon, Player player) {
      if (eligible(dragon, player) && !HumanoidFlight.airborne(dragon) && !dragon.isVehicle() && !player.isPassenger() && player.startRiding(dragon)) {
         dragon.setInSittingPose(false);
         dragon.setOrderedToSit(false);
         dragon.sleepProgress = 0.0F;
         dragon.prevAnimationProgresses[1] = 0.0F;
         dragon.setControlState((byte)0);
         dragon.getNavigation().stop();
         dragon.setTarget((LivingEntity)null);
         dragon.burningTarget = null;
         dragon.positionRider(player);
         return true;
      } else {
         return false;
      }
   }

   public static double seatHeight(EntityDragonBase dragon) {
      return (double)DragonForms.height(dragon) * 0.58D;
   }

   public static Vec3 dismount(EntityDragonBase dragon, LivingEntity passenger) {
      double distance = (double)(dragon.getBbWidth() + passenger.getBbWidth()) * 0.5D + 0.2D;

      for(int quarterTurn : new int[]{1, -1, 2, 0}) {
         Vec3 offset = Vec3.directionFromRotation(0.0F, dragon.getYRot() + (float)quarterTurn * 90.0F).scale(distance);
         BlockPos position = BlockPos.containing(dragon.getX() + offset.x, dragon.getY(), dragon.getZ() + offset.z);
         Vec3 landing = DismountHelper.findSafeDismountLocation(passenger.getType(), com.example.dragonmaid.util.DragonLevels.of(dragon), position, true);
         if (landing != null) {
            return landing;
         }
      }

      return dragon.position();
   }

   private static record RestoringRider(ServerPlayer player, EntityDragonBase dragon) {
   }
}
