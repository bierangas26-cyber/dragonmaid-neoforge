package com.example.dragonmaid.data;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.example.dragonmaid.combat.HumanoidKnockback;
import com.example.dragonmaid.config.CompanionBalanceConfig;
import com.example.dragonmaid.mixin.DragonCommandAccessor;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class CompanionGrowth {
   private static final Map<EntityDragonBase, Integer> APPLIED_AGE = new WeakHashMap();

   private CompanionGrowth() {
   }

   public static boolean owned(EntityDragonBase dragon) {
      UUID owner = dragon.getOwnerUUID();
      return dragon.isTame() && owner != null && (owner.getMostSignificantBits() != 0L || owner.getLeastSignificantBits() != 0L);
   }

   public static double growthFraction(EntityDragonBase dragon) {
      int end = owned(dragon) ? CompanionBalanceConfig.values().fullGrowthDays() : 125;
      return Mth.clamp((double)dragon.getAgeInTicks() / 24000.0D / (double)end, 0.0D, 1.0D);
   }

   public static void refresh(EntityDragonBase dragon) {
      if (!com.example.dragonmaid.util.DragonLevels.of(dragon).isClientSide && owned(dragon)) {
         CompanionBalanceConfig.Values config = CompanionBalanceConfig.values();
         double days = (double)Mth.clamp(dragon.getAgeInDays(), 0, config.fullGrowthDays());
         double healthEnd = config.maxHealth() > 0.0D ? config.maxHealth() : dragon.maximumHealth;
         double damageEnd = config.maxAttack() > 0.0D ? config.maxAttack() : dragon.maximumDamage;
         dragon.getAttribute(Attributes.MAX_HEALTH).setBaseValue((double)Math.max(1L, Math.round(curve(Math.min(dragon.minimumHealth, healthEnd), healthEnd, days, config.fullGrowthDays()))));
         dragon.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue((double)Math.max(0L, Math.round(curve(Math.min(dragon.minimumDamage, damageEnd), damageEnd, days, config.fullGrowthDays()))));
         dragon.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(curve(dragon.minimumSpeed, dragon.maximumSpeed, days, config.fullGrowthDays()));
         if (config.limitArmorGrowth()) {
            dragon.getAttribute(Attributes.ARMOR).setBaseValue(curve(dragon.minimumArmor, dragon.maximumArmor, days, config.fullGrowthDays()));
         }

         HumanoidHealth.refresh(dragon);
         if (dragon.getHealth() > dragon.getMaxHealth()) {
            dragon.setHealth(dragon.getMaxHealth());
         }

         MiniatureForm.refreshMovement(dragon);
         HumanoidKnockback.refresh(dragon);
         APPLIED_AGE.put(dragon, dragon.getAgeInDays());
      }
   }

   private static double curve(double minimum, double maximum, double days, int fullGrowth) {
      return minimum + (maximum - minimum) / (double)fullGrowth * days;
   }

   public static void check(EntityDragonBase dragon) {
      Integer previous = (Integer)APPLIED_AGE.get(dragon);
      if (owned(dragon)) {
         if (previous == null || previous != dragon.getAgeInDays()) {
            refresh(dragon);
         }
      } else if (APPLIED_AGE.remove(dragon) != null) {
         ((DragonCommandAccessor)dragon).dragonmaid$refreshCommandAttributes();
      }

   }

   public static int scales(long days, int quantity, double chance, RandomSource random) {
      if (days > 0L && quantity > 0 && !(chance <= 0.0D)) {
         if (chance >= 1.0D) {
            return (int)Math.min(64L, days * (long)quantity);
         } else {
            int amount = 0;

            for(double logFailure = Math.log1p(-chance); days > 0L && amount < 64; amount = Math.min(64, amount + quantity)) {
               long missed = (long)Math.floor(Math.log1p(-random.nextDouble()) / logFailure);
               if (missed >= days) {
                  break;
               }

               days -= missed + 1L;
            }

            return amount;
         }
      } else {
         return 0;
      }
   }
}
