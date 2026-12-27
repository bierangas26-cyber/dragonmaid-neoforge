package com.example.dragonmaid.combat;

import net.minecraftforge.common.ForgeConfigSpec;

public final class MiniatureBalance {
   static ForgeConfigSpec.IntValue windup;
   static ForgeConfigSpec.IntValue betweenShots;
   static ForgeConfigSpec.IntValue recovery;
   static ForgeConfigSpec.IntValue pounceCooldown;
   static ForgeConfigSpec.DoubleValue range;
   static ForgeConfigSpec.DoubleValue pounceRange;
   static ForgeConfigSpec.DoubleValue pounceSpeed;
   static ForgeConfigSpec.DoubleValue boltSpeed;
   static ForgeConfigSpec.DoubleValue boltRadius;
   static ForgeConfigSpec.DoubleValue elderRadius;
   static ForgeConfigSpec.DoubleValue breathMultiplier;
   static ForgeConfigSpec.DoubleValue breathGrowth;
   static ForgeConfigSpec.DoubleValue lightningBase;
   static ForgeConfigSpec.DoubleValue lightningGrowth;
   static ForgeConfigSpec.DoubleValue guardRadius;

   private MiniatureBalance() {
   }

   public static void define(ForgeConfigSpec.Builder b) {
      b.push("miniatureCombat");
      guardRadius = b.comment("Owner-centered combat radius for miniature dragon-form guards; independent of humanoid escort.").translation("config.dragonmaid.miniatureCombat.guardRadiusBlocks").defineInRange("guardRadiusBlocks", 24.0D, 8.0D, 64.0D);
      range = b.comment("Maximum range in blocks for miniature dragon beams and lightning bolts.").translation("config.dragonmaid.miniatureCombat.rangeBlocks").defineInRange("rangeBlocks", 34.0D, 8.0D, 64.0D);
      windup = b.comment("Windup in ticks before a miniature dragon's ranged attack.").translation("config.dragonmaid.miniatureCombat.windupTicks").defineInRange("windupTicks", 32, 8, 200);
      betweenShots = b.comment("Interval in ticks between consecutive shots from a higher-stage miniature dragon.").translation("config.dragonmaid.miniatureCombat.doubleShotIntervalTicks").defineInRange("doubleShotIntervalTicks", 12, 10, 60);
      recovery = b.comment("Cooldown in ticks after a miniature dragon's ranged attack sequence.").translation("config.dragonmaid.miniatureCombat.recoveryTicks").defineInRange("recoveryTicks", 48, 10, 300);
      pounceCooldown = b.comment("Minimum interval in ticks between miniature dragon pounces.").translation("config.dragonmaid.miniatureCombat.pounceCooldownTicks").defineInRange("pounceCooldownTicks", 40, 20, 200);
      pounceRange = b.comment("Maximum distance in blocks at which a miniature dragon can pounce.").translation("config.dragonmaid.miniatureCombat.pounceRangeBlocks").defineInRange("pounceRangeBlocks", 6.0D, 2.0D, 8.0D);
      pounceSpeed = b.comment("Caps the native tackle speed without replacing its steering.").translation("config.dragonmaid.miniatureCombat.pounceMaxSpeed").defineInRange("pounceMaxSpeed", 0.92D, 0.3D, 1.2D);
      breathMultiplier = b.comment("Scales IAF's species-specific breath damage times the real growth stage.").translation("config.dragonmaid.miniatureCombat.fireIceDamageMultiplier").defineInRange("fireIceDamageMultiplier", 1.5D, 0.0D, 10.0D);
      breathGrowth = b.comment("Additional damage multiplier reached at full growth.").translation("config.dragonmaid.miniatureCombat.fireIceAddedMultiplierAt125Days").defineInRange("fireIceAddedMultiplierAt125Days", 0.8D, 0.0D, 10.0D);
      boltSpeed = b.comment("Speed of a miniature lightning bolt in blocks per tick.").translation("config.dragonmaid.miniatureCombat.boltBlocksPerTick").defineInRange("boltBlocksPerTick", 2.5D, 1.0D, 3.5D);
      boltRadius = b.comment("Impact radius in blocks for an ordinary miniature lightning bolt.").translation("config.dragonmaid.miniatureCombat.boltBlastRadius").defineInRange("boltBlastRadius", 1.4D, 0.5D, 5.0D);
      elderRadius = b.comment("Fifth-stage radius is always at least the ordinary radius.").translation("config.dragonmaid.miniatureCombat.stageFiveBoltBlastRadius").defineInRange("stageFiveBoltBlastRadius", 2.5D, 1.0D, 8.0D);
      lightningBase = b.comment("Fractions of an IAF fifth-stage large bolt. Combined power stays below that bolt.").translation("config.dragonmaid.miniatureCombat.boltBaseDamageFraction").defineInRange("boltBaseDamageFraction", 0.35D, 0.0D, 0.95D);
      lightningGrowth = b.comment("Additional damage fraction reached at full growth.").translation("config.dragonmaid.miniatureCombat.boltAddedDamageFractionAt125Days").defineInRange("boltAddedDamageFractionAt125Days", 0.35D, 0.0D, 0.95D);
      b.pop();
   }
}
