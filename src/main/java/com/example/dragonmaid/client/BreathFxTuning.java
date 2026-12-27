package com.example.dragonmaid.client;

final class BreathFxTuning {
   private BreathFxTuning() {
   }

   static BreathFxTuning.Role role(int index, int age) {
      int layer = index % 6;
      if (layer != 0 && layer != 2) {
         if (layer == 5) {
            return BreathFxTuning.Role.FRAGMENT;
         } else {
            return layer == 4 && (index / 6 + age) % 6 == 0 ? BreathFxTuning.Role.HAZE : BreathFxTuning.Role.SKIP;
         }
      } else {
         return BreathFxTuning.Role.CORE;
      }
   }

   static BreathFxTuning.Role fireRole(int index, int age, int candidates) {
      int layer = index % 6;
      int group = index / 6;
      if (layer != 0 && layer != 2) {
         int accents = candidates >= 54 ? 3 : (candidates >= 30 ? 2 : 1);
         if (layer == 1 && (group + age) % (candidates / 6) < accents) {
            return BreathFxTuning.Role.EMBER;
         } else if (layer == 5 && (group + age) % 3 == 0) {
            return BreathFxTuning.Role.FRAGMENT;
         } else {
            return role(index, age) == BreathFxTuning.Role.HAZE ? BreathFxTuning.Role.HAZE : BreathFxTuning.Role.SKIP;
         }
      } else {
         int ordinal = group * 2 + (layer == 2 ? 1 : 0);
         int desired = candidates >= 54 ? 12 : (candidates >= 30 ? 6 : 3);
         return (ordinal + age) % (candidates / 3) < desired ? BreathFxTuning.Role.CORE : BreathFxTuning.Role.SKIP;
      }
   }

   static int fireCoreLifetime() {
      return 12;
   }

   static boolean fireCoreSpark(int index, int age, int candidates) {
      int ordinal = index / 6 * 2 + (index % 6 == 2 ? 1 : 0);
      return (ordinal + age) % (candidates / 3) % 4 == 0;
   }

   static float fireCoreScale() {
      return 0.95F;
   }

   static float fireCoreCappedScale(float originalSize, float requestedScale) {
      return originalSize > 0.0F ? Math.min(requestedScale, 0.18F / originalSize) : requestedScale;
   }

   static int fireCoreLimit(int quality) {
      return quality == 0 ? 160 : (quality == 1 ? 80 : 36);
   }

   static int burstCount(boolean ice, int quality, int available) {
      int previous = Math.min(Math.max(0, available), quality == 0 ? 28 : (quality == 1 ? 17 : 7));
      return ice ? previous * 2 / 3 : previous;
   }

   static boolean residueTick(boolean ice, long age) {
      return ice ? age == 4L || age == 10L : age >= 0L && age <= 16L && age % 4L == 0L;
   }

   static enum Role {
      CORE,
      EMBER,
      FRAGMENT,
      HAZE,
      SKIP;

      private Role() {
      }
   }
}
