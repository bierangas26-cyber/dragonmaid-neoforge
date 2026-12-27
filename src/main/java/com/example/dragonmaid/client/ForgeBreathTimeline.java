package com.example.dragonmaid.client;

final class ForgeBreathTimeline {
   private static final double BLEND_TICKS = 5.0D;
   private static final double FIRST_ANIMATION_TICKS = 29.0D;
   private double last = Double.NaN;
   private double phaseAt;
   private double transitionAt;
   private int generation;
   private int revision;
   private boolean working;
   private float transitionWeight;

   ForgeBreathTimeline() {
   }

   BreathTimeline.Frame update(double time, boolean nextWorking, boolean interrupt, int nextGeneration) {
      boolean reset = !Double.isFinite(this.last) || time < this.last || time - this.last > 5.0D || this.generation != nextGeneration;
      if (reset) {
         this.working = nextWorking && !interrupt;
         this.transitionWeight = this.working ? 1.0F : 0.0F;
         this.transitionAt = time - 5.0D;
         this.phaseAt = time - 29.0D;
         ++this.revision;
      } else {
         float current = this.weight(time);
         boolean desired = nextWorking && !interrupt;
         if (interrupt) {
            this.working = false;
            this.transitionWeight = 0.0F;
            this.transitionAt = time - 5.0D;
         } else if (this.working != desired) {
            this.working = desired;
            this.transitionWeight = current;
            this.transitionAt = time;
            if (this.working) {
               this.phaseAt = time;
               ++this.revision;
            }
         }
      }

      this.generation = nextGeneration;
      this.last = time;
      float weight = this.weight(time);
      if (weight <= 0.0F) {
         return null;
      } else {
         double sampleTime = this.working ? time : this.transitionAt;
         double firstTick = Math.max(0.0D, Math.min(29.0D, (sampleTime - this.phaseAt) * 2.0D));
         return new BreathTimeline.Frame(-1L - (long)this.revision, 0, false, weight, firstTick, 8.0D, Double.POSITIVE_INFINITY);
      }
   }

   private float weight(double time) {
      float t = (float)Math.max(0.0D, Math.min(1.0D, (time - this.transitionAt) / 5.0D));
      t = t * t * (3.0F - 2.0F * t);
      return this.working ? this.transitionWeight + (1.0F - this.transitionWeight) * t : this.transitionWeight * (1.0F - t);
   }
}
