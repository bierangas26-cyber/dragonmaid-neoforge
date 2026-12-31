package com.example.dragonmaid.data;

import java.util.function.DoubleSupplier;

public final class GrowthRules {
   private GrowthRules() {
   }

   public static int stage(int days) {
      return days >= 100 ? 5 : (days >= 75 ? 4 : (days >= 50 ? 3 : (days >= 25 ? 2 : 1)));
   }

   public static boolean canStartHumanoid(int days, int knowledge) {
      return stage(days) >= 3 && knowledge >= 1;
   }

   public static double fraction(int ageTicks, int fullGrowthDays) {
      return Math.max(0.0, Math.min(1.0, (double)ageTicks / 24000.0 / (double)fullGrowthDays));
   }

   public static double curve(double minimum, double maximum, int ageDays, int fullGrowth) {
      int days = Math.max(0, Math.min(ageDays, fullGrowth));
      return minimum + (maximum - minimum) / (double)fullGrowth * (double)days;
   }

   public static long health(double start, double end, int days, int fullGrowth) {
      return Math.max(1L, Math.round(curve(Math.min(start, end), end, days, fullGrowth)));
   }

   public static long attack(double start, double end, int days, int fullGrowth) {
      return Math.max(0L, Math.round(curve(Math.min(start, end), end, days, fullGrowth)));
   }

   public static float rescaleHealth(float health, float oldMaximum, float newMaximum) {
      float fraction = oldMaximum > 0.0F ? Math.max(0.0F, Math.min(health / oldMaximum, 1.0F)) : 0.0F;
      return fraction * newMaximum;
   }

   public static int scales(long days, int quantity, double chance, DoubleSupplier random) {
      if (days <= 0L || quantity <= 0 || chance <= 0.0) {
         return 0;
      } else if (chance >= 1.0) {
         return (int)Math.min(64L, days * (long)quantity);
      } else {
         int amount = 0;

         for (double logFailure = Math.log1p(-chance); days > 0L && amount < 64; amount = Math.min(64, amount + quantity)) {
            long missed = (long)Math.floor(Math.log1p(-random.getAsDouble()) / logFailure);
            if (missed >= days) {
               break;
            }

            days -= missed + 1L;
         }

         return amount;
      }
   }
}
