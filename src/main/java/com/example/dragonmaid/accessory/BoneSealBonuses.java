package com.example.dragonmaid.accessory;

import com.example.dragonmaid.compat.WorldData;

import com.example.dragonmaid.compat.StackNbt;
import com.example.dragonmaid.DragonMaidConfig;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public record BoneSealBonuses(Map<BoneSealBonuses.Stat, Integer> values) {
   private static final String TAG = "DragonMaidBoneSeal";
   public static final BoneSealBonuses EMPTY = new BoneSealBonuses(Map.of());
   private static final BoneSealBonuses.Stat[] STATS = BoneSealBonuses.Stat.values();
   private static final Map<BoneSealBonuses.Stat, IntValue> CAPS = new EnumMap<>(BoneSealBonuses.Stat.class);

   public BoneSealBonuses(Map<BoneSealBonuses.Stat, Integer> values) {
      values = Map.copyOf(values);
      this.values = values;
   }

   public static void defineConfig(Builder builder) {
      builder.translation("config.dragonmaid.category.boneSealCaps").push("boneSealCaps");

      for (BoneSealBonuses.Stat stat : STATS) {
         CAPS.put(
            stat,
            builder.comment("Maximum bonus in percent. Zero disables this attribute.")
               .translation("config.dragonmaid.boneSealCaps." + stat.key)
               .worldRestart()
               .defineInRange(stat.key, stat.defaultCap, 0, 100)
         );
      }

      builder.pop();
   }

   public static BoneSealBonuses read(ItemStack stack) {
      CompoundTag data = storedBonuses(stack);
      if (data == null) {
         return EMPTY;
      } else {
         EnumMap<BoneSealBonuses.Stat, Integer> stats = new EnumMap<>(BoneSealBonuses.Stat.class);

         for (BoneSealBonuses.Stat stat : STATS) {
            int amount = Math.min(data.getIntOr(stat.key, 0), stat.cap());
            if (amount > 0) {
               stats.put(stat, amount);
            }
         }

         return stats.isEmpty() ? EMPTY : new BoneSealBonuses(stats);
      }
   }

   public static int appearanceStage(ItemStack stack) {
      CompoundTag data = storedBonuses(stack);
      return data == null ? 1 : AccessoryRules.sealStage(STATS, BoneSealBonuses.Stat::cap, stat -> data.getIntOr(stat.key, 0));
   }

   private static CompoundTag storedBonuses(ItemStack stack) {
      CompoundTag tag = StackNbt.getTag(stack);
      return tag != null && WorldData.contains(tag, "DragonMaidBoneSeal", 10) ? tag.getCompoundOrEmpty("DragonMaidBoneSeal") : null;
   }

   public static int percent(ItemStack stack, BoneSealBonuses.Stat stat) {
      CompoundTag data = storedBonuses(stack);
      return data == null ? 0 : Mth.clamp(data.getIntOr(stat.key, 0), 0, stat.cap());
   }

   public int percent(BoneSealBonuses.Stat stat) {
      return this.values.getOrDefault(stat, 0);
   }

   public double fraction(BoneSealBonuses.Stat stat) {
      return (double)this.percent(stat) / 100.0;
   }

   public boolean canUpgrade(BoneSealBonuses.Skull skull) {
      return skull.perStage.keySet().stream().anyMatch(stat -> this.percent(stat) < stat.cap());
   }

   public void applyUpgrade(ItemStack result, BoneSealBonuses.Skull skull, int stage) {
      CompoundTag data = StackNbt.getTag(result).getCompoundOrEmpty("DragonMaidBoneSeal").copy();
      skull.perStage.forEach((stat, rate) -> {
         int amount = this.percent(stat);
         int cap = stat.cap();
         if (amount < cap) {
            data.putInt(stat.key, Math.min(cap, amount + rate * stage));
         }
      });
      StackNbt.update(result, root -> root.put("DragonMaidBoneSeal", data));
   }

   public static enum Skull {
      FIRE(
         Map.of(
            BoneSealBonuses.Stat.FIRE_RESISTANCE, 2, BoneSealBonuses.Stat.AGAINST_ICE, 2, BoneSealBonuses.Stat.FIRE_BREATH, 2, BoneSealBonuses.Stat.MELEE, 1
         )
      ),
      ICE(
         Map.of(
            BoneSealBonuses.Stat.ICE_RESISTANCE,
            2,
            BoneSealBonuses.Stat.AGAINST_FIRE,
            2,
            BoneSealBonuses.Stat.ICE_BREATH,
            2,
            BoneSealBonuses.Stat.DAMAGE_REDUCTION,
            1
         )
      ),
      LIGHTNING(
         Map.of(
            BoneSealBonuses.Stat.LIGHTNING_RESISTANCE,
            2,
            BoneSealBonuses.Stat.AGAINST_FIRE,
            1,
            BoneSealBonuses.Stat.AGAINST_ICE,
            1,
            BoneSealBonuses.Stat.LIGHTNING_BREATH,
            2,
            BoneSealBonuses.Stat.BREATH_RECOVERY,
            1
         )
      );

      private final Map<BoneSealBonuses.Stat, Integer> perStage;

      private Skull(Map<BoneSealBonuses.Stat, Integer> perStage) {
         this.perStage = perStage;
      }
   }

   public static enum Stat {
      FIRE_RESISTANCE("fire_resistance", 50),
      ICE_RESISTANCE("ice_resistance", 50),
      LIGHTNING_RESISTANCE("lightning_resistance", 50),
      AGAINST_FIRE("against_fire", 50),
      AGAINST_ICE("against_ice", 50),
      FIRE_BREATH("fire_breath", 50),
      ICE_BREATH("ice_breath", 50),
      LIGHTNING_BREATH("lightning_breath", 50),
      MELEE("melee", 25),
      DAMAGE_REDUCTION("damage_reduction", 25),
      BREATH_RECOVERY("breath_recovery", 25);

      public final String key;
      private final int defaultCap;

      private Stat(String key, int defaultCap) {
         this.key = key;
         this.defaultCap = defaultCap;
      }

      public int cap() {
         return DragonMaidConfig.SPEC.isLoaded() ? (Integer)BoneSealBonuses.CAPS.get(this).get() : this.defaultCap;
      }
   }
}
