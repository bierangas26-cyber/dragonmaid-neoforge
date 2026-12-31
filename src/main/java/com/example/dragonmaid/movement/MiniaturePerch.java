package com.example.dragonmaid.movement;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.data.DragonForms;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class MiniaturePerch {
   private MiniaturePerch() {
   }

   public static boolean isCarriedBy(Player owner, EntityDragonBase dragon) {
      return dragon.getVehicle() == owner && owner.getUUID().equals(dragon.getOwnerUUID()) && !DragonForms.isHumanoid(dragon);
   }

   public static void position(Player owner, EntityDragonBase dragon) {
      if (MiniatureForm.isSmall(dragon) && dragon.getVehicle() == owner) {
         int index = 0;

         for(Entity passenger : owner.getPassengers()) {
            if (passenger == dragon) {
               break;
            }

            if (passenger instanceof EntityDragonBase) {
               ++index;
            }
         }

         float yaw = owner.yBodyRot * ((float)Math.PI / 180F);
         double side = index == 0 ? 0.48D : (index == 1 ? -0.48D : 0.0D);
         double back = index < 2 ? 0.05D : 0.36D;
         double height = owner.isCrouching() ? 1.18D : 1.4D;
         if (index == 2) {
            height += 0.15D;
         }

         dragon.setPos(owner.getX() + (double)Mth.cos(yaw) * side + (double)Mth.sin(yaw) * back, owner.getY() + height, owner.getZ() + (double)Mth.sin(yaw) * side - (double)Mth.cos(yaw) * back);
         dragon.setYBodyRot(owner.getYHeadRot());
         dragon.setXRot(0.0F);
      }
   }
}
