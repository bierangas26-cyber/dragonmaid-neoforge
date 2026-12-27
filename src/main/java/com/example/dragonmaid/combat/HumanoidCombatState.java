package com.example.dragonmaid.combat;

import net.minecraft.nbt.CompoundTag;

public record HumanoidCombatState(int meleeCooldown, int breathCooldown, int chargeCooldown, int lightningReserve, boolean lightningExhausted, int lightningUseRemainder, int tailSweepCooldown) {
   public static final String KEY = "Combat";
   public static final int MAX_MELEE_COOLDOWN = 24;
   public static final int MAX_BREATH_COOLDOWN = 200;
   public static final int MAX_CHARGE_COOLDOWN = 1200;
   public static final int MAX_TAIL_SWEEP_COOLDOWN = 120;

   public HumanoidCombatState(int meleeCooldown, int breathCooldown, int chargeCooldown, int lightningReserve, boolean lightningExhausted) {
      this(meleeCooldown, breathCooldown, chargeCooldown, lightningReserve, lightningExhausted, 0, 0);
   }

   public HumanoidCombatState(int meleeCooldown, int breathCooldown, int chargeCooldown, int lightningReserve, boolean lightningExhausted, int lightningUseRemainder) {
      this(meleeCooldown, breathCooldown, chargeCooldown, lightningReserve, lightningExhausted, lightningUseRemainder, 0);
   }

   public static int lightningCapacity(int stage) {
      return Math.max(3, Math.min(5, stage)) * 20;
   }

   public static HumanoidCombatState read(CompoundTag dragonMaid, int stage) {
      int capacity = lightningCapacity(stage);
      if (!dragonMaid.contains("Combat")) {
         return new HumanoidCombatState(0, 0, 0, capacity, false);
      } else {
         CompoundTag state = dragonMaid.getCompound("Combat");
         int reserve = bounded(state, "LightningReserve", capacity, 0);
         int remainder = reserve == 0 ? 0 : (state.contains("LightningUseRemainder") ? bounded(state, "LightningUseRemainder", 9, 9) : 0);
         boolean exhausted = reserve == 0 || (reserve < capacity || remainder > 0) && (!state.contains("LightningExhausted", 1) || state.getBoolean("LightningExhausted"));
         return new HumanoidCombatState(bounded(state, "MeleeCooldown", 24, 24), bounded(state, "BreathCooldown", 200, 200), bounded(state, "ChargeCooldown", 1200, 1200), reserve, exhausted, remainder, state.contains("TailSweepCooldown") ? bounded(state, "TailSweepCooldown", 120, 120) : 0);
      }
   }

   private static int bounded(CompoundTag state, String key, int maximum, int malformed) {
      return !state.contains(key, 3) ? malformed : Math.max(0, Math.min(maximum, state.getInt(key)));
   }

   public CompoundTag save(int stage) {
      CompoundTag state = new CompoundTag();
      state.putInt("Version", 3);
      state.putInt("MeleeCooldown", Math.max(0, Math.min(24, this.meleeCooldown)));
      state.putInt("BreathCooldown", Math.max(0, Math.min(200, this.breathCooldown)));
      state.putInt("ChargeCooldown", Math.max(0, Math.min(1200, this.chargeCooldown)));
      state.putInt("TailSweepCooldown", Math.max(0, Math.min(120, this.tailSweepCooldown)));
      int capacity = lightningCapacity(stage);
      int reserve = Math.max(0, Math.min(capacity, this.lightningReserve));
      state.putInt("LightningReserve", reserve);
      int remainder = reserve == 0 ? 0 : Math.max(0, Math.min(9, this.lightningUseRemainder));
      state.putInt("LightningUseRemainder", remainder);
      state.putBoolean("LightningExhausted", reserve == 0 || (reserve < capacity || remainder > 0) && this.lightningExhausted);
      return state;
   }
}
