package com.example.dragonmaid.combat;

public final class KatanaCharge {
   private static final int STAGE_COUNT = 3;
   public static final int STAGE_TICKS = 20;
   public static final int FULL_TICKS = 60;
   private static final double MIN_RADIUS = 3.0D;
   private static final double REACH_PER_STAGE = 0.5D;
   public static final double ARC_DEGREES = 240.0D;
   public static final float FULL_DAMAGE_MULTIPLIER = 2.0F;
   public static final int BASE_DAMAGE_OFFSET = -2;
   public static final float CHARGING_MOVE_SCALE = 0.4F;
   private static final int[] STAGE_COLORS = new int[]{4303615, 11760383, 16748595};

   private KatanaCharge() {
   }

   public static float progress(long ticks) {
      return progress(ticks, 20);
   }

   public static float progress(long ticks, int stageTicks) {
      int fullTicks = fullTicks(stageTicks);
      return (float)Math.max(0L, Math.min(ticks, (long)fullTicks)) / (float)fullTicks;
   }

   public static int stage(long ticks) {
      return stage(ticks, 20);
   }

   public static int stage(long ticks, int stageTicks) {
      return (int)(Math.max(0L, Math.min(ticks, (long)(fullTicks(stageTicks) - 1))) / (long)stageTicks);
   }

   public static int fullTicks(int stageTicks) {
      return stageTicks * 3;
   }

   public static int stageColor(int stage) {
      return STAGE_COLORS[stage];
   }

   public static double radius(float charge) {
      return 3.0D + (double)stage((long)Math.round(charge * 60.0F)) * 0.5D;
   }

   public static float lightArmorMultiplier(float armorPoints) {
      return 1.0F + 0.05F * Math.max(0.0F, 10.0F - Math.max(0.0F, armorPoints));
   }

   public static float fullDamageMultiplier(float armorPoints) {
      return 2.0F * lightArmorMultiplier(armorPoints);
   }
}
