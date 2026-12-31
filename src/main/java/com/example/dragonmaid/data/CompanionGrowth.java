package com.example.dragonmaid.data;

import com.example.dragonmaid.compat.WorldData;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.combat.HumanoidKnockback;
import com.example.dragonmaid.config.CompanionBalanceConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class CompanionGrowth {
   private static final Map<DragonBaseEntity, Integer> APPLIED_AGE = new WeakHashMap<>();

   private CompanionGrowth() {
   }

   public static boolean owned(DragonBaseEntity dragon) {
      UUID owner = WorldData.ownerId(dragon);
      return dragon.isTame() && owner != null && (owner.getMostSignificantBits() != 0L || owner.getLeastSignificantBits() != 0L);
   }

   public static double growthFraction(DragonBaseEntity dragon) {
      int end = owned(dragon) ? CompanionBalanceConfig.values().fullGrowthDays() : 125;
      return GrowthRules.fraction(dragon.getAgeInTicks(), end);
   }

   public static void refresh(DragonBaseEntity dragon) {
      if (!dragon.level().isClientSide() && owned(dragon)) {
         CompanionBalanceConfig.Values config = CompanionBalanceConfig.values();
         int days = dragon.getAgeInDays();
         double healthEnd = config.maxHealth() > 0.0 ? config.maxHealth() : dragon.maximumHealth;
         double damageEnd = config.maxAttack() > 0.0 ? config.maxAttack() : dragon.maximumDamage;
         dragon.getAttribute(Attributes.MAX_HEALTH).setBaseValue((double)GrowthRules.health(dragon.minimumHealth, healthEnd, days, config.fullGrowthDays()));
         dragon.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue((double)GrowthRules.attack(dragon.minimumDamage, damageEnd, days, config.fullGrowthDays()));
         dragon.getAttribute(Attributes.MOVEMENT_SPEED)
            .setBaseValue(GrowthRules.curve(dragon.minimumSpeed, dragon.maximumSpeed, days, config.fullGrowthDays()));
         HumanoidHealth.refresh(dragon);
         if (dragon.getHealth() > dragon.getMaxHealth()) {
            dragon.setHealth(dragon.getMaxHealth());
         }

         MiniatureForm.refreshMovement(dragon);
         HumanoidKnockback.refresh(dragon);
         APPLIED_AGE.put(dragon, dragon.getAgeInDays());
      }
   }

   public static void check(DragonBaseEntity dragon) {
      Integer previous = APPLIED_AGE.get(dragon);
      if (owned(dragon)) {
         if (previous == null || previous != dragon.getAgeInDays()) {
            refresh(dragon);
         }
      } else if (APPLIED_AGE.remove(dragon) != null) {
         dragon.refreshDirtyAttributes();
      }
   }

   public static int scales(long days, int quantity, double chance, RandomSource random) {
      return GrowthRules.scales(days, quantity, chance, () -> random.nextDouble());
   }
}
