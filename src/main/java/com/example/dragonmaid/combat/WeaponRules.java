package com.example.dragonmaid.combat;

public final class WeaponRules {
   public static final int MAX_ENCHANTMENT_LEVEL = 3;
   private static final float[] WINDSTEP_SPEED = new float[]{0.4F, 0.6F, 0.9F, 1.2F};
   private static final float[] SECOND_CHANCE_PROBABILITY = new float[]{0.0F, 0.125F, 0.25F, 0.35F};
   private static final float[] DEFLECTION_PROBABILITY = new float[]{0.0F, 0.15F, 0.3F, 0.5F};

   private WeaponRules() {
   }

   private static int level(int value) {
      return Math.max(0, Math.min(3, value));
   }

   public static float chargeMovement(int windstep) {
      return WINDSTEP_SPEED[level(windstep)];
   }

   public static int chargeStageTicks(int quickDraw) {
      return 20 - 4 * level(quickDraw);
   }

   public static float counterChance(int secondChance) {
      return SECOND_CHANCE_PROBABILITY[level(secondChance)];
   }

   public static int parryBonusTicks(int steadyGuard) {
      return 5 * level(steadyGuard);
   }

   public static float deflectionChance(int deflection) {
      return DEFLECTION_PROBABILITY[level(deflection)];
   }

   public static double fireAxeDamageMultiplier(float maxHealth) {
      if (maxHealth < 40.0F) {
         return 1.0;
      } else {
         double progress = ((double)Math.min(maxHealth, 400.0F) - 40.0) / 360.0;
         return 1.1 + 0.3 * progress;
      }
   }
}
