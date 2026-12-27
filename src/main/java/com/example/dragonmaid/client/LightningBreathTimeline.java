package com.example.dragonmaid.client;

final class LightningBreathTimeline {
   private LightningBreathTimeline.Phase phase = LightningBreathTimeline.Phase.NONE;
   private double started;
   private double last = Double.NaN;
   private int generation;
   private int revision;

   LightningBreathTimeline() {
   }

   boolean finishing(double time, int nextGeneration, double endTicks) {
      if (this.reset(time, nextGeneration)) {
         return false;
      } else {
         boolean var10000;
         switch (this.phase) {
            case START:
            case LOOP:
               var10000 = endTicks > 0.0D;
               break;
            case END:
               var10000 = time - this.started < endTicks;
               break;
            default:
               var10000 = false;
         }

         return var10000;
      }
   }

   private boolean reset(double time, int nextGeneration) {
      return !Double.isFinite(this.last) || time < this.last || time - this.last > 5.0D || this.generation != nextGeneration;
   }

   LightningBreathTimeline.Frame update(double time, boolean breathing, boolean interrupt, int nextGeneration, double startTicks, double loopTicks, double endTicks) {
      if (this.reset(time, nextGeneration)) {
         this.phase = breathing && !interrupt ? LightningBreathTimeline.Phase.LOOP : LightningBreathTimeline.Phase.NONE;
         this.started = time;
         ++this.revision;
      } else if (interrupt) {
         if (this.phase != LightningBreathTimeline.Phase.NONE) {
            this.phase = LightningBreathTimeline.Phase.NONE;
            this.started = time;
            ++this.revision;
         }
      } else if (!breathing || this.phase != LightningBreathTimeline.Phase.NONE && this.phase != LightningBreathTimeline.Phase.END) {
         if (!breathing && (this.phase == LightningBreathTimeline.Phase.START || this.phase == LightningBreathTimeline.Phase.LOOP)) {
            this.phase = LightningBreathTimeline.Phase.END;
            this.started = time;
            ++this.revision;
         }
      } else {
         this.phase = LightningBreathTimeline.Phase.START;
         this.started = time;
         ++this.revision;
      }

      this.generation = nextGeneration;
      this.last = time;
      if (this.phase == LightningBreathTimeline.Phase.START && time - this.started >= startTicks) {
         this.started += startTicks;
         this.phase = LightningBreathTimeline.Phase.LOOP;
      }

      if (this.phase == LightningBreathTimeline.Phase.END && time - this.started >= endTicks) {
         this.phase = LightningBreathTimeline.Phase.NONE;
         this.started = time;
         ++this.revision;
      }

      double tick = Math.max(0.0D, time - this.started);
      if (this.phase == LightningBreathTimeline.Phase.LOOP) {
         tick %= Math.max(1.0D, loopTicks);
      }

      return new LightningBreathTimeline.Frame(this.phase, tick, this.revision);
   }

   static record Frame(LightningBreathTimeline.Phase phase, double tick, int revision) {
      boolean active() {
         return this.phase != LightningBreathTimeline.Phase.NONE;
      }
   }

   static enum Phase {
      NONE,
      START,
      LOOP,
      END;

      private Phase() {
      }
   }
}
