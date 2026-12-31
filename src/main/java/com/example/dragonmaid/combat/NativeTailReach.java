package com.example.dragonmaid.combat;

import com.example.dragonmaid.accessory.DragonAccessories;
import com.example.dragonmaid.accessory.DragonAccessoryBehavior;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import com.iafenvoy.iceandfire.entity.EntityIceDragon;

public final class NativeTailReach {
   public static final double MULTIPLIER = 1.2D;

   private NativeTailReach() {
   }

   public static boolean enhanced(EntityDragonBase dragon) {
      return dragon.isTame() && dragon instanceof EntityIceDragon && DragonAccessories.hasEffect(dragon, DragonAccessoryBehavior.ICE_TAIL);
   }

   public static double baseStrikeRadius(EntityDragonBase dragon) {
      return (double)dragon.getRenderSize() * 0.2574D * 2.0D + 2.0D;
   }

   public static double radius(EntityDragonBase dragon) {
      return baseStrikeRadius(dragon) * 1.2D;
   }
}
