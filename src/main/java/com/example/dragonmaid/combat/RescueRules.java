package com.example.dragonmaid.combat;

public final class RescueRules {
   public static final int COOLDOWN_TICKS = 12000;
   private static final float CRITICAL = 0.1F;

   private RescueRules() {
   }

   public static boolean crossesThreshold(float health, float maximum, float absorptionBefore, float absorptionLeft, float damage) {
      float limit = maximum * 0.1F;
      return Float.isFinite(damage) && damage >= 0.0F && health + absorptionBefore > limit && health + absorptionLeft - damage <= limit;
   }

   public static RescueRules.Share share(float dragonHealth, float health, float maximum, float absorptionLeft, float damage) {
      float gift = dragonHealth * 0.5F;
      float toLine = Math.max(0.0F, health + absorptionLeft - maximum * 0.1F);
      float absorbed = Math.min(gift, Math.max(0.0F, damage - toLine));
      return new RescueRules.Share(gift, absorptionLeft + (gift - absorbed), damage - absorbed);
   }

   public static final class Share {
      public final float dragonHealth;
      public final float ownerAbsorption;
      public final float remainingDamage;

      private Share(float dragonHealth, float ownerAbsorption, float remainingDamage) {
         this.dragonHealth = dragonHealth;
         this.ownerAbsorption = ownerAbsorption;
         this.remainingDamage = remainingDamage;
      }
   }
}
