package com.example.dragonmaid.client;

import java.util.ArrayDeque;
import java.util.List;

final class BreathImpactQueue<T> {
   private final ArrayDeque<BreathImpactQueue.Entry<T>> targets = new ArrayDeque();
   private final ArrayDeque<BreathImpactQueue.Entry<T>> surfaces = new ArrayDeque();

   BreathImpactQueue() {
   }

   void clear() {
      this.targets.clear();
      this.surfaces.clear();
   }

   int size() {
      return this.targets.size() + this.surfaces.size();
   }

   void add(T value, boolean target, long now) {
      if (this.size() >= 64) {
         if (!this.surfaces.isEmpty()) {
            this.surfaces.removeFirst();
         } else {
            if (!target) {
               return;
            }

            this.targets.removeFirst();
         }
      }

      (target ? this.targets : this.surfaces).addLast(new BreathImpactQueue.Entry(value, now));
   }

   T poll(long now) {
      for(ArrayDeque<BreathImpactQueue.Entry<T>> queue : List.of(this.targets, this.surfaces)) {
         while(!queue.isEmpty()) {
            BreathImpactQueue.Entry<T> e = (BreathImpactQueue.Entry)queue.removeFirst();
            if (now >= e.at && now - e.at <= 3L) {
               return e.value;
            }
         }
      }

      return (T)null;
   }

   private static record Entry<T>(T value, long at) {
   }
}
