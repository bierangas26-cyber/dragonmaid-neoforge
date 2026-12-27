package com.example.dragonmaid;

import com.example.dragonmaid.combat.HumanoidMeleeMode;
import com.example.dragonmaid.combat.KnowledgeSupport;
import com.example.dragonmaid.combat.MiniatureBalance;
import com.example.dragonmaid.config.CompanionBalanceConfig;
import com.example.dragonmaid.starter.StarterConfig;
import net.minecraftforge.common.ForgeConfigSpec;

public final class DragonMaidConfig {
   public static final ForgeConfigSpec SPEC;
   public static final ForgeConfigSpec.IntValue BOOK_EXPERIENCE;
   public static final ForgeConfigSpec.IntValue MANUSCRIPT_EXPERIENCE;
   public static final ForgeConfigSpec.IntValue EXPERIENCE_BOTTLE_EXPERIENCE;
   public static final ForgeConfigSpec.BooleanValue GIVE_STARTER_GUIDE;
   public static final ForgeConfigSpec.DoubleValue HUMANOID_BREATH_RANGE_MULTIPLIER;
   public static final ForgeConfigSpec.DoubleValue WILD_DRAGON_TARGET_RANGE;
   public static final ForgeConfigSpec.DoubleValue WILD_DRAGON_BREATH_DAMAGE_MULTIPLIER;
   public static final ForgeConfigSpec.DoubleValue WILD_DRAGON_MELEE_DAMAGE_MULTIPLIER;
   public static final ForgeConfigSpec.DoubleValue BREATH_RANGE;
   public static final ForgeConfigSpec.DoubleValue FIRE_ICE_BREATH_RANGE;
   public static final ForgeConfigSpec.IntValue BREATH_WINDUP;
   public static final ForgeConfigSpec.IntValue BREATH_RECOVERY;
   public static final ForgeConfigSpec.DoubleValue BREATH_SPEED;
   public static final ForgeConfigSpec.IntValue CHARGE_COOLDOWN;
   public static final ForgeConfigSpec.IntValue ROAR_COOLDOWN;
   public static final ForgeConfigSpec.DoubleValue GUARD_COMBAT_RADIUS;
   public static final ForgeConfigSpec.DoubleValue GUARD_TELEPORT_DISTANCE;
   public static final ForgeConfigSpec.IntValue MATURE_SCALES;
   public static final ForgeConfigSpec.DoubleValue LONGSWORD_GUARD_DELAY;
   public static final ForgeConfigSpec.DoubleValue LONGSWORD_PARRY_WINDOW;
   public static final ForgeConfigSpec.DoubleValue LONGSWORD_PARRY_COOLDOWN;
   public static final ForgeConfigSpec.BooleanValue LONGSWORD_SECOND_CHANCE_COOLDOWN;
   public static final ForgeConfigSpec.EnumValue<HumanoidMeleeMode> HUMANOID_MELEE_MODE;

   private DragonMaidConfig() {
   }

   static {
      ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
      BOOK_EXPERIENCE = b.comment("Knowledge per ordinary book. Level one requires 300.").translation("config.dragonmaid.bookExperience").defineInRange("bookExperience", 5, 1, 300);
      MANUSCRIPT_EXPERIENCE = b.comment("Knowledge per Ice and Fire manuscript.").translation("config.dragonmaid.manuscriptExperience").defineInRange("manuscriptExperience", 8, 1, 300);
      EXPERIENCE_BOTTLE_EXPERIENCE = b.comment("Knowledge per experience bottle consumed in the learning menu.").translation("config.dragonmaid.experienceBottleExperience").defineInRange("experienceBottleExperience", 12, 1, 300);
      GIVE_STARTER_GUIDE = b.comment("Give a Dragon Maid guide when a player earns the first-join advancement. Does not disable the advancement or recipe.").translation("config.dragonmaid.giveStarterGuide").worldRestart().define("giveStarterGuide", true);
      HUMANOID_BREATH_RANGE_MULTIPLIER = b.comment(new String[]{"Multiplier applied to both existing humanoid breath range settings and all growth stages.", "Default 1.5 extends fire/ice to 21/27/33 blocks and lightning to 15/19.5/24 blocks."}).translation("config.dragonmaid.humanoidBreathRangeMultiplier").defineInRange("humanoidBreathRangeMultiplier", 1.5D, 1.0D, 2.0D);
      WILD_DRAGON_TARGET_RANGE = b.comment("Maximum local detection distance to a hostile wild dragon's body. Does not expand the owner's escort movement boundary.").translation("config.dragonmaid.wildDragonTargetRange").defineInRange("wildDragonTargetRange", 40.0D, 16.0D, 64.0D);
      WILD_DRAGON_BREATH_DAMAGE_MULTIPLIER = b.comment("Damage taken by owned tamed dragons from wild dragon fire/ice/lightning breath and charges. Applies to both forms; 0.5 means half damage.").translation("config.dragonmaid.wildDragonBreathDamageMultiplier").defineInRange("wildDragonBreathDamageMultiplier", 0.5D, 0.0D, 1.0D);
      WILD_DRAGON_MELEE_DAMAGE_MULTIPLIER = b.comment("Damage taken by owned tamed dragons from wild dragon melee attacks. Applies to both forms; 0.75 means 25 percent less damage.").translation("config.dragonmaid.wildDragonMeleeDamageMultiplier").defineInRange("wildDragonMeleeDamageMultiplier", 0.75D, 0.0D, 1.0D);
      BREATH_RANGE = b.comment("Base stage-five humanoid lightning beam range in blocks, before humanoidBreathRangeMultiplier.").translation("config.dragonmaid.breathRange").defineInRange("breathRange", 16.0D, 4.0D, 32.0D);
      FIRE_ICE_BREATH_RANGE = b.comment(new String[]{"Base stage-five humanoid fire/ice fan range. Stages 3/4/5 use 14/22, 18/22, 1 of this value, then humanoidBreathRangeMultiplier.", "Separate from breathRange for independent fire/ice and lightning tuning."}).translation("config.dragonmaid.fireIceBreathRange").defineInRange("fireIceBreathRange", 22.0D, 4.0D, 48.0D);
      BREATH_WINDUP = b.comment(new String[]{"Fire/ice preparation ticks; completed preparation is held until range and line of sight allow emission.", "Moving or being outside range does not restart preparation. Lightning keeps its escort aiming timeout."}).translation("config.dragonmaid.breathWindupTicks").defineInRange("breathWindupTicks", 20, 5, 100);
      BREATH_RECOVERY = b.comment("Recovery ticks after a humanoid combat breath burst.").translation("config.dragonmaid.breathRecoveryTicks").defineInRange("breathRecoveryTicks", 60, 10, 200);
      BREATH_SPEED = b.comment("Fire/ice combat fan speed in blocks per tick; visuals share the same speed.").translation("config.dragonmaid.breathTravelSpeed").defineInRange("breathTravelSpeed", 2.0D, 1.0D, 4.0D);
      CHARGE_COOLDOWN = b.comment("Minimum ticks between stage-five humanoid elemental balls.").translation("config.dragonmaid.elementalChargeCooldownTicks").defineInRange("elementalChargeCooldownTicks", 200, 40, 1200);
      ROAR_COOLDOWN = b.comment("Ticks between stage-four/five humanoid combat roars. Cooldown survives form changes and horn storage.").translation("config.dragonmaid.humanoidRoarCooldownTicks").defineInRange("humanoidRoarCooldownTicks", 600, 100, 2400);
      GUARD_COMBAT_RADIUS = b.comment("Maximum distance from the owner for humanoid escort combat positioning.").translation("config.dragonmaid.guardCombatRadius").defineInRange("guardCombatRadius", 12.0D, 4.0D, 32.0D);
      GUARD_TELEPORT_DISTANCE = b.comment(new String[]{"Escort distance from the owner that triggers safe pet-style teleport attempts.", "The effective threshold is at least guardCombatRadius + 1."}).translation("config.dragonmaid.guardTeleportDistance").defineInRange("guardTeleportDistance", 16.0D, 6.0D, 64.0D);
      b.push("matureShedding");
      MATURE_SCALES = b.comment("Scales per successful NEW growth day after companionGrowth.fullGrowthDays. Zero disables shedding.").translation("config.dragonmaid.matureScalesPerDay").worldRestart().defineInRange("matureScalesPerDay", 1, 0, 16);
      b.pop();
      HUMANOID_MELEE_MODE = b.comment(new String[]{"Humanoid ordinary melee: ANIMATED uses authored combos; LEGACY hits immediately on cooldown without the combo animation.", "Does not change tail sweeps, breath or dragon-form combat."}).translation("config.dragonmaid.humanoidMeleeMode").defineEnum("humanoidMeleeMode", HumanoidMeleeMode.ANIMATED);
      b.translation("config.dragonmaid.category.longsword").push("longsword");
      LONGSWORD_GUARD_DELAY = b.comment("Seconds after raising a longsword before any block or deflection can work. Zero is immediate. Rounded to the nearest game tick.").translation("config.dragonmaid.longsword.guardDelaySeconds").worldRestart().defineInRange("guardDelaySeconds", 0.0D, 0.0D, 10.0D);
      LONGSWORD_PARRY_WINDOW = b.comment("Base melee parry window in seconds, starting when the guard becomes effective. Steady Guard adds its duration to this value. Rounded to the nearest game tick.").translation("config.dragonmaid.longsword.parryWindowSeconds").worldRestart().defineInRange("parryWindowSeconds", 0.75D, 0.0D, 10.0D);
      LONGSWORD_PARRY_COOLDOWN = b.comment("Seconds before a longsword can guard again after a successful parry. Zero disables the cooldown. Rounded to the nearest game tick.").translation("config.dragonmaid.longsword.parryCooldownSeconds").worldRestart().defineInRange("parryCooldownSeconds", 1.0D, 0.0D, 10.0D);
      LONGSWORD_SECOND_CHANCE_COOLDOWN = b.comment("Whether successful Second Chance counters also trigger the longsword guard cooldown.").translation("config.dragonmaid.longsword.secondChanceTriggersCooldown").worldRestart().define("secondChanceTriggersCooldown", false);
      b.pop();
      KnowledgeSupport.configure(b);
      MiniatureBalance.define(b);
      CompanionBalanceConfig.define(b);
      StarterConfig.define(b);
      SPEC = b.build();
   }
}
