package com.example.dragonmaid.recall;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class RecallCosts {
   private RecallCosts() {
   }

   public static int quote(ServerLevel destination, BlockPos altar, ResourceKey<Level> sourceDimension, BlockPos source) {
      if (!destination.dimension().equals(sourceDimension)) {
         int highestSameDimension = Math.max(RecallConfig.NEAR_COST.get(), Math.max(RecallConfig.FAR_COST.get(), RecallConfig.REMOTE_COST.get()));
         return Math.max(RecallConfig.CROSS_DIMENSION_COST.get(), highestSameDimension + 1);
      } else {
         double distanceSquared = altar.distSqr(source);
         int free = RecallConfig.FREE_DISTANCE.get();
         int near = Math.max(free, RecallConfig.NEAR_DISTANCE.get());
         int far = Math.max(near, RecallConfig.FAR_DISTANCE.get());
         if (distanceSquared <= (double)free * (double)free) {
            return 0;
         } else if (distanceSquared <= (double)near * (double)near) {
            return RecallConfig.NEAR_COST.get();
         } else {
            return distanceSquared <= (double)far * (double)far ? RecallConfig.FAR_COST.get() : RecallConfig.REMOTE_COST.get();
         }
      }
   }

   public static boolean isFree(ServerPlayer player) {
      return player.getAbilities().instabuild && RecallConfig.CREATIVE_FREE.get();
   }

   public static long availablePoints(ServerPlayer player) {
      return availablePoints((Player)player);
   }

   public static long availablePoints(Player player) {
      long level = (long)Math.max(0, player.experienceLevel);
      long base = level <= 16L ? level * level + 6L * level : (level <= 31L ? (5L * level * level - 81L * level + 720L) / 2L : (9L * level * level - 325L * level + 4440L) / 2L);
      return Math.max(0L, base + (long)Math.round(player.experienceProgress * (float)player.getXpNeededForNextLevel()));
   }
}
