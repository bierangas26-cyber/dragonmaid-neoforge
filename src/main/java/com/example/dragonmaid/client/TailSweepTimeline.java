package com.example.dragonmaid.client;

import com.example.dragonmaid.animation.TailSweepState;

final class TailSweepTimeline {
   static final double DURATION = 24.0D;
   static final int RECOVERY_TICKS = 4;
   private TailSweepState state;

   TailSweepTimeline() {
   }

   TailSweepState state() {
      return this.state;
   }

   boolean accept(TailSweepState next) {
      if (Float.isFinite(next.yaw()) && next.revision() >= 0) {
         if (this.state == null || next.round() >= this.state.round() && (next.round() != this.state.round() || next.revision() > this.state.revision() && (this.state.cancelledAt() < 0L || next.cancelledAt() >= 0L) && next.startedAt() == this.state.startedAt() && next.motion() == this.state.motion() && Float.compare(next.yaw(), this.state.yaw()) == 0)) {
            this.state = next;
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   TailSweepTimeline.Frame frame(double now) {
      if (this.state != null && !(now < (double)this.state.startedAt())) {
         double finish = (double)this.state.startedAt() + this.state.duration();
         if (this.state.cancelledAt() >= 0L) {
            finish = Math.min(finish, (double)Math.max(this.state.startedAt(), this.state.cancelledAt()));
         }

         if (now >= finish + 4.0D) {
            return null;
         } else {
            double age = Math.max(0.0D, Math.min(now, finish) - (double)this.state.startedAt());
            double recovery = Math.max(0.0D, Math.min(1.0D, (now - finish) / 4.0D));
            float weight = (float)(1.0D - recovery * recovery * (3.0D - 2.0D * recovery));
            return new TailSweepTimeline.Frame(this.state.sample(age), age, weight, this.state.yaw(), this.state);
         }
      } else {
         return null;
      }
   }

   static record Frame(double tick, double age, float weight, float yaw, TailSweepState motion) {
      boolean armed() {
         return this.motion.armed();
      }
   }
}
