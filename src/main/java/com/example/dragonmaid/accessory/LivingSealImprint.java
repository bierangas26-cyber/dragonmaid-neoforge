package com.example.dragonmaid.accessory;

import com.example.dragonmaid.compat.StackNbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

public enum LivingSealImprint {
   CYCLOPS("cyclops"),
   TROLL("troll"),
   HYDRA("hydra"),
   COCKATRICE("cockatrice"),
   SEA_SERPENT("seaserpent"),
   HIPPOGRYPH("hippogryph"),
   AMPHITHERE("amphithere"),
   STYMPHALIAN("stymphalian");

   private static final LivingSealImprint[] IMPRINTS = values();
   private static final String DATA = "DragonMaidLivingSeal";
   private final String id;

   private LivingSealImprint(String id) {
      this.id = id;
   }

   public String translationKey() {
      return "tooltip.dragonmaid.living_bone_seal." + this.id;
   }

   public static LivingSealImprint skull(ItemStack item) {
      Identifier key = BuiltInRegistries.ITEM.getKey(item.getItem());
      if (key != null && key.getNamespace().equals("iceandfire")) {
         for (LivingSealImprint imprint : IMPRINTS) {
            if (key.getPath().equals(imprint.id + "_skull")) {
               return imprint;
            }
         }
      }

      return null;
   }

   public static int unlockedMask(ItemStack stack) {
      CompoundTag data = StackNbt.getTagElement(stack, "DragonMaidLivingSeal");
      int mask = 0;
      if (data != null) {
         for (LivingSealImprint imprint : IMPRINTS) {
            if (data.getBooleanOr(imprint.id, false)) {
               mask |= imprint.bit();
            }
         }
      }

      return mask;
   }

   public int bit() {
      return 1 << this.ordinal();
   }

   public boolean in(int mask) {
      return (mask & this.bit()) != 0;
   }

   public boolean unlocked(ItemStack stack) {
      CompoundTag data = StackNbt.getTagElement(stack, "DragonMaidLivingSeal");
      return data != null && data.getBooleanOr(this.id, false);
   }

   public boolean unlock(ItemStack stack) {
      if (this.unlocked(stack)) {
         return false;
      } else {
         CompoundTag root = StackNbt.getTag(stack);
         CompoundTag data = root.getCompoundOrEmpty("DragonMaidLivingSeal");
         data.putBoolean(this.id, true);
         data.remove("Active");
         root.put("DragonMaidLivingSeal", data);
         StackNbt.setTag(stack, root);
         return true;
      }
   }

   public static int unlockedCount(ItemStack stack) {
      return Integer.bitCount(unlockedMask(stack));
   }

   public static int appearanceStage(ItemStack stack) {
      return Math.min(3, 1 + 3 * unlockedCount(stack) / IMPRINTS.length);
   }
}
