package com.example.dragonmaid.data;

import net.minecraft.nbt.CompoundTag;

public final class LifeStateMigration {
   public static final int SAVE_VERSION = 6;

   private LifeStateMigration() {
   }

   public static boolean trackedOnLoad(CompoundTag state, int deathStage) {
      if (state.contains("LifeTracked")) {
         return state.getBoolean("LifeTracked");
      } else {
         return state.contains("Executed") && state.getBoolean("Humanoid") && (state.getBoolean("Executed") || deathStage == 0);
      }
   }

   public static boolean restoreLegacyInjuryAi(CompoundTag entity, boolean tamed, boolean hasOwner, int deathStage) {
      if (tamed && hasOwner && deathStage == 0 && entity.contains("DragonMaid", 10) && entity.contains("NoAI", 1) && entity.getBoolean("NoAI")) {
         CompoundTag state = entity.getCompound("DragonMaid");
         if (!state.contains("Version", 3)) {
            return false;
         } else {
            int version = state.getInt("Version");
            return version >= 1 && version <= 5 && state.contains("LifeTracked", 1) && state.getBoolean("LifeTracked") && state.contains("Executed", 1) && !state.getBoolean("Executed");
         }
      } else {
         return false;
      }
   }
}
