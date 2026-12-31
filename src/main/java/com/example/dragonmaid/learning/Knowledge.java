package com.example.dragonmaid.learning;

public final class Knowledge {
   public static final int MAX_LEVEL = 5;
   public static final int CURRENT_MAX_LEVEL = 3;
   public static final int HUMAN_THRESHOLD = 300;
   public static final int SECOND_THRESHOLD = 1000;
   public static final int MAX_KNOWLEDGE = 10000;
   public static final int LEARNING_MAX = 2500;
   private static final int[] THRESHOLDS = new int[]{300, 1000, 2500, 5500, 10000};

   private Knowledge() {
   }

   public static int clamp(int total) {
      return Math.max(0, Math.min(10000, total));
   }

   public static int batchLimit(int total) {
      if (total >= 2500) {
         return 2500;
      } else {
         for(int threshold : THRESHOLDS) {
            if (threshold > total) {
               return Math.min(2500, threshold);
            }
         }

         return 2500;
      }
   }

   public static int level(int total) {
      int result = 0;

      for(int threshold : THRESHOLDS) {
         if (total >= threshold) {
            ++result;
         }
      }

      return result;
   }

   public static int normalizeLevel(int total, int rank) {
      int bounded = Math.max(0, Math.min(5, rank));
      if (bounded > 1) {
         return bounded;
      } else {
         return clamp(total) >= 300 ? 1 : 0;
      }
   }

   public static int itemsToConsume(int total, int available, int perItem) {
      return itemsToConsume(total, available, perItem, 300);
   }

   public static int itemsToConsume(int total, int available, int perItem, int limit) {
      limit = clamp(limit);
      if (available > 0 && perItem > 0 && total < limit) {
         long missing = (long)limit - (long)clamp(total);
         return (int)Math.min((long)available, (missing + (long)perItem - 1L) / (long)perItem);
      } else {
         return 0;
      }
   }

   public static int afterLearning(int total, int consumed, int perItem) {
      return afterLearning(total, consumed, perItem, 300);
   }

   public static int afterLearning(int total, int consumed, int perItem, int limit) {
      limit = clamp(limit);
      return consumed > 0 && perItem > 0 && total < limit ? (int)Math.min((long)limit, (long)clamp(total) + (long)consumed * (long)perItem) : clamp(total);
   }
}
