package com.example.dragonmaid.data;

public final class CompanionBond {
   public static final int INITIAL = 100;
   public static final int MAX = 200;
   public static final int TOGETHER_RANGE = 32;
   public static final int HEAL_AFFINITY = 120;
   public static final int REUNION_AFFINITY = 150;
   public static final int TICKS_PER_DAY = 24000;
   public static final int GROWTH_BONUS = 3;
   private static final int HEAL_PERIOD = 200;
   private static final int REPEAT_HIT_TICKS = 200;
   private static final int WAKE_AGAIN = 65;
   private double points = 100.0;
   private long lastHit = Long.MIN_VALUE;
   private boolean slowReturn;
   private boolean deepSleep;
   private int togetherTicks;
   private int healingTicks;

   public CompanionBond() {
   }

   public static CompanionBond restore(double points, long lastHit, boolean slowReturn, boolean deepSleep, int togetherTicks) {
      CompanionBond bond = new CompanionBond();
      bond.points = clamp(points);
      bond.lastHit = lastHit;
      bond.slowReturn = slowReturn;
      bond.deepSleep = deepSleep;
      if (points < 200.0 && togetherTicks >= 0 && togetherTicks < 24000) {
         bond.togetherTicks = togetherTicks;
      }

      return bond;
   }

   public double points() {
      return this.points;
   }

   public long lastHit() {
      return this.lastHit;
   }

   public boolean slowReturn() {
      return this.slowReturn;
   }

   public boolean deepSleep() {
      return this.deepSleep;
   }

   public int togetherTicks() {
      return this.togetherTicks;
   }

   public static int mealPoints(int hungerRestored, float healthRestored, int growthBonus) {
      return Math.max(0, hungerRestored) / 10 + (int)(Math.max(0.0F, healthRestored) / 10.0F) + growthBonus;
   }

   public static boolean countsAsHit(float damage) {
      return Float.isFinite(damage) && damage >= 0.5F;
   }

   public void ownerHit(long now, float damage, float maxHealth, boolean inCombat, boolean enteredInjury) {
      if (countsAsHit(damage)) {
         boolean repeated = this.lastHit != Long.MIN_VALUE && now >= this.lastHit && now - this.lastHit < 200L;
         this.lastHit = now;
         double cost = 0.0;
         if (enteredInjury && !inCombat) {
            cost = 10.0;
         } else if (enteredInjury || repeated || damage >= maxHealth * 0.1F) {
            cost = (double)damage / 10.0;
         }

         this.change(-cost);
      }
   }

   public boolean tickHealing(boolean atFullHealth) {
      if (!(this.points < 120.0) && !atFullHealth) {
         if (++this.healingTicks < 200) {
            return false;
         } else {
            this.healingTicks = 0;
            return true;
         }
      } else {
         this.healingTicks = 0;
         return false;
      }
   }

   public int tickTogether() {
      if (!(this.points >= 200.0) && ++this.togetherTicks >= 24000) {
         this.togetherTicks = 0;
         return 2;
      } else {
         return 0;
      }
   }

   public boolean restoresWakeOnHit(int gain) {
      return this.deepSleep && this.points + (double)gain >= 65.0;
   }

   public void gain(int amount) {
      this.change((double)amount);
   }

   private static double clamp(double value) {
      return Math.max(0.0, Math.min(200.0, value));
   }

   private void change(double delta) {
      this.points = clamp(this.points + delta);
      if (this.points < 120.0) {
         this.healingTicks = 0;
      }

      this.slowReturn = this.points <= 85.0 || this.points < 90.0 && this.slowReturn;
      this.deepSleep = this.points <= 60.0 || this.points < 65.0 && this.deepSleep;
      if (this.points >= 200.0) {
         this.togetherTicks = 0;
      }
   }

   public static boolean missedFullDay(boolean known, long lastDay, long day) {
      return known && lastDay > 0L && day - lastDay > 1L;
   }
}
