package com.example.dragonmaid.client;

import com.example.dragonmaid.animation.BreathState;

final class BreathTimeline {
   private BreathState state;
   private double cancelledAt = Double.NaN;
   private int forecastRevision;
   private int forecastSequence;
   private long forecastAt = -1L;
   private BreathTimeline.EyeFrame releasedEye = BreathTimeline.EyeFrame.OPEN;
   private double eyeReleaseAt = Double.NaN;

   BreathTimeline() {
   }

   boolean accept(BreathState next) {
      if (this.state == null || next.round() >= this.state.round() && (next.round() != this.state.round() || next.revision() > this.state.revision() && next.sequence() >= this.state.sequence() && !Double.isFinite(this.cancelledAt) && (this.state.running() || !next.running()))) {
         if (this.state != null && next.round() == this.state.round()) {
            if (this.state.running() && (next.phase() == 4 || next.phase() == 3 && next.firstAt() < 0L)) {
               this.releaseEye((double)next.endedAt());
            }
         } else {
            this.cancelledAt = Double.NaN;
            this.forecastRevision = 0;
            this.forecastSequence = 0;
            this.forecastAt = -1L;
            this.releasedEye = BreathTimeline.EyeFrame.OPEN;
            this.eyeReleaseAt = Double.NaN;
         }

         this.state = next;
         if (!this.state.running() || this.state.sequence() >= this.forecastSequence) {
            this.forecastAt = -1L;
         }

         return true;
      } else {
         return false;
      }
   }

   boolean forecast(long round, int revision, int sequence, long at, double now) {
      if (this.state != null && round == this.state.round() && revision > this.forecastRevision && this.state.running() && !Double.isFinite(this.cancelledAt) && (this.state.lightning() || this.state.firstAt() >= 0L)) {
         long acceptedAt = sequence > this.state.sequence() && (double)at - now >= 2.0D ? at : -1L;
         if (this.forecastAt >= 0L && this.forecastAt != acceptedAt) {
            this.releaseEye(now);
         }

         this.forecastRevision = revision;
         this.forecastSequence = sequence;
         this.forecastAt = acceptedAt;
         return true;
      } else {
         return false;
      }
   }

   BreathTimeline.EyeFrame eye(double now) {
      if (this.state == null) {
         return BreathTimeline.EyeFrame.OPEN;
      } else {
         if (!Double.isFinite(this.cancelledAt) && this.state.phase() != 4) {
            if (!this.state.lightning() && !this.state.melee()) {
               if (this.state.firstAt() < 0L && this.state.running()) {
                  return new BreathTimeline.EyeFrame(true, this.frame(now).firstTick(), 1.0F);
               }

               if (this.state.firstAt() >= 0L && now - (double)this.state.firstAt() < 1.0D) {
                  return new BreathTimeline.EyeFrame(true, 20.0D + Math.max(0.0D, now - (double)this.state.firstAt()), 1.0F);
               }
            }

            double shotAge = now - (double)this.state.shotAt();
            if (this.state.sequence() > 0 && (this.state.shotType() & 4) == 0 && shotAge >= 0.0D && shotAge < 2.0D) {
               return new BreathTimeline.EyeFrame(false, 2.0D + shotAge, 1.0F);
            }

            if (this.state.running() && this.forecastAt >= 0L && this.state.sequence() < this.forecastSequence && now >= (double)(this.forecastAt - 2L) && now < (double)(this.forecastAt + 2L)) {
               return new BreathTimeline.EyeFrame(false, now - (double)(this.forecastAt - 2L), 1.0F);
            }

            if (Double.isFinite(this.eyeReleaseAt) && (double)this.state.shotAt() >= this.eyeReleaseAt) {
               return BreathTimeline.EyeFrame.OPEN;
            }
         }

         if (!Double.isFinite(this.eyeReleaseAt)) {
            return BreathTimeline.EyeFrame.OPEN;
         } else {
            float weight = this.releasedEye.weight() * (1.0F - smooth((now - this.eyeReleaseAt) / 2.0D));
            return weight > 0.0F ? new BreathTimeline.EyeFrame(this.releasedEye.first(), this.releasedEye.tick(), weight) : BreathTimeline.EyeFrame.OPEN;
         }
      }
   }

   private void releaseEye(double now) {
      this.releasedEye = this.eye(now);
      this.eyeReleaseAt = now;
   }

   void cancel(double now) {
      if (this.state != null && !Double.isFinite(this.cancelledAt)) {
         this.releaseEye(now);
         this.cancelledAt = now;
      }

   }

   BreathState state() {
      return this.state;
   }

   BreathTimeline.Frame frame(double now) {
      if (this.state == null) {
         return new BreathTimeline.Frame(0L, 0, false, 0.0F, 0.0D, 8.0D, Double.POSITIVE_INFINITY);
      } else {
         boolean cancelled = Double.isFinite(this.cancelledAt) || this.state.phase() == 4;
         double end = Double.isFinite(this.cancelledAt) ? this.cancelledAt : (double)this.state.endedAt();
         double sampleTime = cancelled ? Math.min(now, end) : now;
         double first = this.state.firstAt() >= 0L ? Math.min(29.0D, 20.0D + Math.max(0.0D, sampleTime - (double)this.state.firstAt())) : (this.state.phase() == 1 ? 20.0D : Math.min(20.0D, Math.max(0.0D, sampleTime - (double)this.state.prepareAt()) * 20.0D / (double)this.state.prepareTicks()));
         double age = this.state.sequence() > 0 ? sampleTime - (double)this.state.shotAt() : Double.POSITIVE_INFINITY;
         double follow = (this.state.shotType() & 4) == 0 && this.state.sequence() > 0 ? Math.min(8.0D, 2.0D + Math.max(0.0D, age)) : 8.0D;
         float weight = smooth((sampleTime - (double)this.state.prepareAt()) / 4.0D);
         if (cancelled || this.state.phase() == 3) {
            double release = cancelled ? end : Math.max(end, this.state.sequence() == 0 ? end : (double)(this.state.shotAt() + (long)((this.state.shotType() & 4) != 0 ? 9 : 6)));
            weight *= 1.0F - smooth((now - release) / 5.0D);
         }

         return new BreathTimeline.Frame(this.state.round(), this.state.sequence(), this.state.lightning(), weight, first, follow, age, this.state.melee());
      }
   }

   private static float smooth(double value) {
      float t = (float)Math.max(0.0D, Math.min(1.0D, value));
      return t * t * (3.0F - 2.0F * t);
   }

   static record EyeFrame(boolean first, double tick, float weight) {
      static final BreathTimeline.EyeFrame OPEN = new BreathTimeline.EyeFrame(false, 2.0D, 0.0F);
   }

   static record Frame(long round, int sequence, boolean lightning, float weight, double firstTick, double followTick, double shotAge, boolean melee) {
      Frame(long round, int sequence, boolean lightning, float weight, double firstTick, double followTick, double shotAge) {
         this(round, sequence, lightning, weight, firstTick, followTick, shotAge, false);
      }
   }
}
