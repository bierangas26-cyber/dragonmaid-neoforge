package com.example.dragonmaid.client;

import java.util.Arrays;

final class LocomotionMotion {
   static final double STRIDE_MODEL_UNITS = 12.0D;
   static final double WALK_PLAYBACK_MULTIPLIER = 0.6D;
   static final double SOFT_WALK_CYCLES_PER_SECOND = 1.1D;
   static final double MAX_WALK_CYCLES_PER_SECOND = 1.75D;
   static final float MAX_TAIL_TURN_DEGREES = 12.0F;
   static final int BLEND_TICKS = 4;
   private static int nextGeneration;
   private final float[] tail = new float[6];
   private final float[] previousTail = new float[6];
   private HumanoidFallTimeline falling;
   private int lastTick = Integer.MIN_VALUE;
   private double x;
   private double z;
   private double walkTime;
   private double previousWalkTime;
   private float flightX;
   private float flightZ;
   private float previousFlightX;
   private float previousFlightZ;
   private float yaw;
   private float walkWeight;
   private float previousWalkWeight;
   private boolean moving;
   private int generation;

   LocomotionMotion() {
   }

   void update(int tick, double nextX, double nextZ, float nextYaw, float scale, boolean groundMotion) {
      this.update(tick, nextX, nextZ, nextYaw, scale, groundMotion, groundMotion);
   }

   void update(int tick, double nextX, double nextZ, float nextYaw, float scale, boolean groundMotion, boolean tailMotion) {
      if (tick != this.lastTick) {
         int elapsed = tick - this.lastTick;
         double distance = Math.hypot(nextX - this.x, nextZ - this.z);
         if (this.lastTick != Integer.MIN_VALUE && elapsed > 0 && elapsed <= 5 && !(distance > 1.5D * (double)elapsed) && Double.isFinite(distance)) {
            this.previousWalkTime = this.walkTime;
            this.previousWalkWeight = this.walkWeight;
            this.previousFlightX = this.flightX;
            this.previousFlightZ = this.flightZ;
            this.flightX += ((float)((nextX - this.x) / (double)elapsed) - this.flightX) * 0.5F;
            this.flightZ += ((float)((nextZ - this.z) / (double)elapsed) - this.flightZ) * 0.5F;
            System.arraycopy(this.tail, 0, this.previousTail, 0, this.tail.length);
            double safeScale = Math.max(0.1D, (double)scale);
            double speed = distance / (double)elapsed / safeScale;
            this.moving = groundMotion && speed > (this.moving ? 0.004D : 0.01D);
            this.walkWeight = approach(this.walkWeight, this.moving ? 1.0F : 0.0F, (float)elapsed / 4.0F);
            if (this.moving) {
               double rate = speed / 0.75D * 20.0D * 0.6D;
               if (rate > 1.1D) {
                  double excess = rate - 1.1D;
                  double headroom = 0.6499999999999999D;
                  rate = 1.1D + headroom * excess / (headroom + excess);
               }

               this.walkTime += rate * (double)elapsed;
            }

            float turn = clamp(wrapDegrees(nextYaw - this.yaw) / (float)elapsed, -30.0F, 30.0F);

            for(int step = 0; step < elapsed; ++step) {
               for(int i = this.tail.length - 1; i > 0; --i) {
                  this.tail[i] += ((tailMotion ? this.tail[i - 1] * 0.82F : 0.0F) - this.tail[i]) * 0.24F;
               }

               this.tail[0] = tailMotion ? clamp(this.tail[0] * 0.9F + turn * 0.85F, -12.0F, 12.0F) : this.tail[0] * 0.6F;
            }

            this.lastTick = tick;
            this.x = nextX;
            this.z = nextZ;
            this.yaw = nextYaw;
         } else {
            this.lastTick = tick;
            this.x = nextX;
            this.z = nextZ;
            this.yaw = nextYaw;
            this.moving = false;
            this.walkTime = this.previousWalkTime = 0.0D;
            this.walkWeight = this.previousWalkWeight = 0.0F;
            this.flightX = this.previousFlightX = this.flightZ = this.previousFlightZ = 0.0F;
            Arrays.fill(this.tail, 0.0F);
            Arrays.fill(this.previousTail, 0.0F);
            this.generation = ++nextGeneration;
         }
      }
   }

   void restartGaitAfterAction() {
      this.moving = false;
      this.walkTime = this.previousWalkTime = 0.0D;
      this.walkWeight = this.previousWalkWeight = 0.0F;
   }

   float weight(float partial) {
      return lerp(this.previousWalkWeight, this.walkWeight, partial);
   }

   double walkTick(float partial) {
      return this.previousWalkTime + (this.walkTime - this.previousWalkTime) * (double)clamp(partial, 0.0F, 1.0F);
   }

   float tailRadians(int segment, float partial) {
      return (float)Math.toRadians((double)lerp(this.previousTail[segment], this.tail[segment], partial));
   }

   int generation() {
      return this.generation;
   }

   float flightX(float partial) {
      return lerp(this.previousFlightX, this.flightX, partial);
   }

   float flightZ(float partial) {
      return lerp(this.previousFlightZ, this.flightZ, partial);
   }

   HumanoidFallTimeline falling() {
      if (this.falling == null) {
         this.falling = new HumanoidFallTimeline();
      }

      return this.falling;
   }

   private static float approach(float value, float target, float step) {
      return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * clamp(t, 0.0F, 1.0F);
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   private static float wrapDegrees(float value) {
      value %= 360.0F;
      return value >= 180.0F ? value - 360.0F : (value < -180.0F ? value + 360.0F : value);
   }
}
