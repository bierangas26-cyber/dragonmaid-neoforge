package com.example.dragonmaid.movement;

public final class WaterMotion {
   public static final double MAX_VERTICAL_SPEED = 0.09D;
   public static final double SHORE_SPEED = 0.18D;

   private WaterMotion() {
   }

   public static double surfaceError(double depth, double eyeHeight) {
      return depth - Math.max(0.2D, eyeHeight - 0.25D);
   }

   public static double surfaceBob(int tick, int entityId) {
      return Math.sin(((double)tick + (double)entityId * 7.0D) * 0.1D) * 0.06D;
   }

   public static double verticalSpeed(double previous, double heightError, boolean leavingWater) {
      double limit = leavingWater ? 0.18D : 0.09D;
      double velocity = previous * 0.5D + heightError * 0.1D;
      if (leavingWater && heightError > 0.0D) {
         velocity = Math.max(0.16D, velocity);
      }

      return Math.max(-limit, Math.min(limit, velocity));
   }
}
