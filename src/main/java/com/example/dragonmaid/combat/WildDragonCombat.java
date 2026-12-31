package com.example.dragonmaid.combat;

import com.example.dragonmaid.compat.WorldData;

import com.example.dragonmaid.DragonMaidConfig;
import com.example.dragonmaid.compat.CompanionRelations;
import com.example.dragonmaid.data.DragonForms;
import com.example.dragonmaid.data.HumanoidLife;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.GorgonEntity;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.entity.LightningDragonEntity;

public final class WildDragonCombat {
   private WildDragonCombat() {
   }

   public static double targetRange() {
      return (Double)DragonMaidConfig.WILD_DRAGON_TARGET_RANGE.get();
   }

   private static boolean hasValidOwner(DragonBaseEntity dragon) {
      UUID owner = WorldData.ownerId(dragon);
      return owner != null && (owner.getMostSignificantBits() != 0L || owner.getLeastSignificantBits() != 0L);
   }

   public static boolean isHostileWildDragon(DragonBaseEntity dragon, LivingEntity candidate) {
      if (dragon.isTame()
         && hasValidOwner(dragon)
         && candidate instanceof DragonBaseEntity wild
         && wild != dragon
         && wild.level() == dragon.level()
         && isLivingWildDragon(wild)
         && !CompanionRelations.isAlly(dragon, wild)) {
         return true;
      }

      return false;
   }

   public static boolean isLivingWildDragon(DragonBaseEntity dragon) {
      return dragon.isAlive()
         && !dragon.isRemoved()
         && !dragon.isTame()
         && WorldData.ownerId(dragon) == null
         && !dragon.isModelDead()
         && !GorgonEntity.isStoneMob(dragon);
   }

   static float humanoidBreathMultiplier(DragonBaseEntity dragon, LivingEntity target) {
      if (!isHostileWildDragon(dragon, target)) {
         return 1.0F;
      } else if (dragon instanceof FireDragonEntity && target instanceof IceDragonEntity) {
         return 1.0F + ((Double)DragonMaidConfig.HUMANOID_FIRE_BREATH_BONUS_AGAINST_WILD_ICE.get()).floatValue();
      } else if (dragon instanceof IceDragonEntity && target instanceof FireDragonEntity) {
         return 1.0F + ((Double)DragonMaidConfig.HUMANOID_ICE_BREATH_BONUS_AGAINST_WILD_FIRE.get()).floatValue();
      } else {
         return !(dragon instanceof LightningDragonEntity) || !(target instanceof FireDragonEntity) && !(target instanceof IceDragonEntity)
            ? 1.0F
            : 1.0F + ((Double)DragonMaidConfig.HUMANOID_LIGHTNING_BREATH_BONUS_AGAINST_WILD_FIRE_AND_ICE.get()).floatValue();
      }
   }

   public static boolean canAcquireTargets(DragonBaseEntity dragon) {
      return !dragon.level().isClientSide()
         && dragon.isTame()
         && hasValidOwner(dragon)
         && dragon.isAlive()
         && !dragon.isRemoved()
         && !dragon.isModelDead()
         && !HumanoidLife.isInjured(dragon)
         && !DragonForms.state(dragon).dragonmaid$isReturningToRest()
         && dragon.getCommand() != 1
         && !dragon.isOrderedToSit()
         && !dragon.isSleeping()
         && !dragon.isNoAi()
         && !dragon.isPassenger()
         && !GorgonEntity.isStoneMob(dragon);
   }

   public static double distanceToSqr(DragonBaseEntity dragon, LivingEntity origin, LivingEntity target) {
      if (!isHostileWildDragon(dragon, target)) {
         return origin.distanceToSqr(target);
      } else {
         AABB box = target.getBoundingBox();
         double x = Mth.clamp(origin.getX(), box.minX, box.maxX);
         double y = Mth.clamp(origin.getY(), box.minY, box.maxY);
         double z = Mth.clamp(origin.getZ(), box.minZ, box.maxZ);
         return origin.distanceToSqr(x, y, z);
      }
   }

   public static boolean withinTargetRange(DragonBaseEntity dragon, LivingEntity target) {
      double range = isHostileWildDragon(dragon, target) ? targetRange() : 24.0;
      return distanceToSqr(dragon, dragon, target) <= range * range;
   }
}
