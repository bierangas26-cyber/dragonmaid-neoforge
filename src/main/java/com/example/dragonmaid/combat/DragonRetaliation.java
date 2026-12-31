package com.example.dragonmaid.combat;

import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.GorgonEntity;
import net.minecraft.world.entity.LivingEntity;

public final class DragonRetaliation {
   public static final double RANGE = 48.0;

   private DragonRetaliation() {
   }

   public static boolean inRange(DragonBaseEntity dragon, LivingEntity attacker) {
      return attacker.isAlive() && !attacker.isRemoved() && attacker.level() == dragon.level() && dragon.distanceToSqr(attacker) <= 2304.0;
   }

   public static boolean canRespond(DragonBaseEntity dragon) {
      return dragon.isAlive()
         && !dragon.isModelDead()
         && !HumanoidLife.isInjured(dragon)
         && !dragon.isNoAi()
         && !dragon.isPassenger()
         && dragon.getControllingPassenger() == null
         && !GorgonEntity.isStoneMob(dragon);
   }

   public static boolean isAttacker(DragonBaseEntity dragon, LivingEntity target) {
      return target != null && DragonForms.state(dragon).dragonmaid$getRetaliationAttacker() == target && inRange(dragon, target);
   }
}
