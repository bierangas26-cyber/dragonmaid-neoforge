package com.example.dragonmaid.animation;

public record TailSweepState(long round, int revision, long startedAt, float yaw, long cancelledAt) {
   public static final double PLAYBACK_SPEED = 1.25D;
   public static final double FAST_PLAYBACK_SPEED = 1.5D;
   public static final int CLIP_DURATION = 30;
   public static final double DURATION = 24.0D;
   public static final int FADE_TICKS = 4;
   public static final int WATERFOWL = 7;
   public static final int THRUST = 9;
   public static final int QUICK_WATERFOWL = 11;
   public static final int WATERFOWL_SLOW_TAKEOFF = 13;
   public static final int MIN_WATERFOWL_FLIGHT = 14;
   public static final int MAX_WATERFOWL_FLIGHT = 24;
   private static final int IMPULSE_WATERFOWL_BASE = 15;
   public static final int RESCUE = 37;
   public static final int RESCUE_HIT = 23;
   public static final int RESCUE_DURATION = 42;
   public static final int WATERFOWL_APPROACH = 18;
   public static final int WATERFOWL_DIVE = 34;
   public static final int QUICK_WATERFOWL_APPROACH = 12;
   public static final int QUICK_WATERFOWL_DIVE = 20;
   private static final int WATERFOWL_TAKEOFF_FRAME = 6;
   private static final int WATERFOWL_START_EXTENSION = 2;
   private static final int WATERFOWL_RECOVERY = 18;
   public static final int THRUST_ATTACK = 7;
   public static final int THRUST_EXIT = 37;
   public static final int THRUST_HIT = 23;
   private static final int CLIP_HIT_START = 13;
   private static final int CLIP_HIT_END = 15;
   public static final int SWING_TICK = (int)Math.ceil(8.8D);
   public static final int HIT_START = (int)Math.ceil(10.4D);
   public static final int HIT_END = (int)Math.ceil(12.0D);

   public static double clipTick(double age) {
      return Math.max(0.0D, Math.min(30.0D, age * 1.25D));
   }

   public int motion() {
      return (this.revision & 1) == 0 ? this.revision - 1 : this.revision;
   }

   public static int waterfowlLeapMotion(int flightTicks) {
      return 15 + 2 * (flightTicks - 14);
   }

   private boolean impulseWaterfowl() {
      return this.motion() >= 15 && this.motion() <= waterfowlLeapMotion(24);
   }

   public boolean armed() {
      return this.motion() == 5 || this.waterfowl();
   }

   public boolean waterfowl() {
      return this.motion() == 7 || this.compactWaterfowl();
   }

   private boolean compactWaterfowl() {
      return this.motion() == 11 || this.motion() == 13 || this.impulseWaterfowl();
   }

   public boolean thrust() {
      return this.motion() == 9;
   }

   public boolean rescue() {
      return this.motion() == 37;
   }

   public boolean fast() {
      return this.revision == 3 || this.revision == 4;
   }

   public double speed() {
      return !this.armed() && !this.thrust() && !this.rescue() ? (this.fast() ? 1.5D : 1.25D) : 1.0D;
   }

   public double duration() {
      if (this.compactWaterfowl()) {
         return (double)(this.diveTick() + 8 + 18);
      } else {
         double var10000;
         switch (this.motion()) {
            case 5:
               var10000 = 54.0D;
               break;
            case 7:
               var10000 = 82.0D;
               break;
            case 9:
               var10000 = 45.0D;
               break;
            case 37:
               var10000 = 42.0D;
               break;
            default:
               var10000 = 30.0D / this.speed();
         }

         return var10000;
      }
   }

   public double sample(double age) {
      double tick = Math.max(0.0D, Math.min(this.duration(), age));
      if (!this.compactWaterfowl()) {
         return tick * this.speed();
      } else {
         int diveStart = this.diveTick();
         int takeoff = this.waterfowlTakeoffTick();
         double approach = this.impulseWaterfowl() ? (double)takeoff + (double)(diveStart - takeoff) * 0.55D : (double)(12 + this.startExtension());
         if (tick < (double)takeoff) {
            return tick * 6.0D / (double)takeoff;
         } else if (tick < approach) {
            return 6.0D + (tick - (double)takeoff) * 12.0D / (approach - (double)takeoff);
         } else if (tick < (double)diveStart) {
            return 18.0D + (tick - approach) * 16.0D / ((double)diveStart - approach);
         } else {
            double dive = tick - (double)diveStart;
            return 34.0D + (dive <= 8.0D ? dive : 8.0D + (dive - 8.0D) * 40.0D / 18.0D);
         }
      }
   }

   private int startExtension() {
      return this.motion() == 13 ? 2 : 0;
   }

   public int waterfowlTakeoffTick() {
      return this.motion() != 13 && !this.impulseWaterfowl() ? 4 : 5;
   }

   public int diveTick() {
      if (this.impulseWaterfowl()) {
         int flightTicks = 14 + (this.motion() - 15) / 2;
         return this.waterfowlTakeoffTick() + flightTicks - 5;
      } else {
         return this.compactWaterfowl() ? 20 + this.startExtension() : 34;
      }
   }

   public int swingTick() {
      return this.waterfowl() ? this.diveTick() + 4 : (this.armed() ? 22 : (int)Math.ceil(11.0D / this.speed()));
   }

   public int hitStart() {
      return this.waterfowl() ? this.diveTick() + 5 : (this.armed() ? 23 : (int)Math.ceil(13.0D / this.speed()));
   }

   public int hitEnd() {
      return this.waterfowl() ? this.diveTick() + 8 : (this.armed() ? 26 : (int)Math.ceil(15.0D / this.speed()));
   }

   public int hitFrameAt(int age) {
      if (this.waterfowl()) {
         return Math.max(0, Math.min(10, (age - this.hitStart()) * 4));
      } else if (this.armed()) {
         return (int)(Math.max(23.0D, Math.min(25.5D, this.sample((double)age))) * 4.0D - 92.0D);
      } else {
         double tick = Math.max(13.0D, Math.min(15.0D, this.sample((double)age)));
         return (int)((tick - 13.0D) * 4.0D);
      }
   }

   public double segmentStart(double tick) {
      if (this.waterfowl()) {
         return tick >= 34.0D ? 34.0D : (tick >= 18.0D ? 18.0D : 0.0D);
      } else if (this.thrust()) {
         return tick >= 37.0D ? 37.0D : (tick >= 7.0D ? 7.0D : 0.0D);
      } else {
         return 0.0D;
      }
   }

   public String animation(double segmentStart) {
      if (this.rescue()) {
         return "animation.dragon_shared.rescue_giant_tail_study";
      } else if (this.waterfowl()) {
         String var3;
         switch ((int)segmentStart) {
            case 18:
               var3 = "approach";
               break;
            case 34:
               var3 = "dive";
               break;
            default:
               var3 = "start";
         }

         return "animation.dragon_shared.waterfowl_blade_tail." + var3;
      } else if (this.thrust()) {
         String var10000;
         switch ((int)segmentStart) {
            case 7:
               var10000 = "attack";
               break;
            case 37:
               var10000 = "exit";
               break;
            default:
               var10000 = "enter";
         }

         return "animation.dragon_lightning.wing_thrust." + var10000;
      } else {
         return this.armed() ? "animation.dragon_shared.armed_tail_spin" : "animation.dragon_shared.tail_sweep";
      }
   }

   public static int hitFrame(int age) {
      double tick = Math.max(13.0D, Math.min(15.0D, clipTick((double)age)));
      return (int)((tick - 13.0D) * 4.0D);
   }

   public boolean running(long now) {
      return this.cancelledAt < 0L && now >= this.startedAt && (double)(now - this.startedAt) < this.duration();
   }

   public TailSweepState cancel(long now) {
      return this.cancelledAt >= 0L ? this : new TailSweepState(this.round, this.revision + 1, this.startedAt, this.yaw, now);
   }
}
