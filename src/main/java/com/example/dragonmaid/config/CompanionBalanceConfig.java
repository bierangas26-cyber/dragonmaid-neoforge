package com.example.dragonmaid.config;

import com.example.dragonmaid.DragonMaidConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "dragonmaid",
   bus = Bus.MOD
)
public final class CompanionBalanceConfig {
   public static ForgeConfigSpec.IntValue FULL_GROWTH_DAYS;
   public static ForgeConfigSpec.IntValue VISUAL_AGE;
   public static ForgeConfigSpec.IntValue MOVEMENT_AGE;
   public static ForgeConfigSpec.DoubleValue MAX_HEALTH;
   public static ForgeConfigSpec.DoubleValue MAX_ATTACK;
   public static ForgeConfigSpec.DoubleValue MELEE_MULTIPLIER;
   public static ForgeConfigSpec.DoubleValue HUMANOID_HEALTH_MULTIPLIER;
   public static ForgeConfigSpec.DoubleValue FIRE_DAMAGE;
   public static ForgeConfigSpec.DoubleValue ICE_DAMAGE;
   public static ForgeConfigSpec.DoubleValue LIGHTNING_DAMAGE;
   public static ForgeConfigSpec.DoubleValue SCALE_CHANCE;
   public static ForgeConfigSpec.DoubleValue MOVEMENT_MULTIPLIER;
   public static ForgeConfigSpec.DoubleValue KNOCKBACK_CAP;
   public static ForgeConfigSpec.BooleanValue LIMIT_ARMOR_GROWTH;
   private static final CompanionBalanceConfig.Values DEFAULTS = new CompanionBalanceConfig.Values(125, 0.0D, 0.0D, 1.0D, true, 1.0D, 1.0D, 1.0D, 1.0D, 10, 10, 1.1D, 0.66D, 1.0D);
   private static volatile CompanionBalanceConfig.Values active = DEFAULTS;
   private static volatile boolean captured;

   private CompanionBalanceConfig() {
   }

   public static void define(ForgeConfigSpec.Builder b) {
      b.comment(new String[]{"Owned dragons only, in both forms. Restart the world/server after editing these sections.", "Native stages still start at 0/25/50/75/100 days. Actual age keeps increasing for shedding."}).push("companionGrowth");
      FULL_GROWTH_DAYS = b.comment(new String[]{"Age at which health, base melee and movement growth reach their endpoints.", "Also the last day before mature scale shedding begins. Does not rewrite stored age or stage thresholds."}).translation("config.dragonmaid.fullGrowthDays").worldRestart().defineInRange("fullGrowthDays", 125, 1, 10000);
      MAX_HEALTH = b.comment(new String[]{"Health endpoint before other mods' attribute modifiers. 0 inherits IAF dragonHealth.", "The newborn endpoint remains IAF's minimumHealth; actual health is never healed by configuration changes.", "Minecraft's attribute limits still apply unless another mod raises them."}).translation("config.dragonmaid.maximumHealth").worldRestart().defineInRange("maximumHealth", 0.0D, 0.0D, 1000000.0D);
      HUMANOID_HEALTH_MULTIPLIER = b.comment(new String[]{"Human-form health relative to dragon form. Both current and maximum health scale together when changing form.", "1 keeps the same health; 0.1 gives one tenth; 2 doubles it. Existing attribute limits still apply."}).translation("config.dragonmaid.humanoidHealthMultiplier").worldRestart().defineInRange("humanoidHealthMultiplier", 1.0D, 0.01D, 100.0D);
      MAX_ATTACK = b.comment(new String[]{"Base melee endpoint before companionDamage.meleeMultiplier, weapons and accessories.", "0 inherits IAF's maximumDamage (1 + dragonAttackDamage)."}).translation("config.dragonmaid.maximumBaseMeleeDamage").worldRestart().defineInRange("maximumBaseMeleeDamage", 0.0D, 0.0D, 1000000.0D);
      LIMIT_ARMOR_GROWTH = b.comment(new String[]{"Cap OWNED dragons' innate armor growth at fullGrowthDays (normally 20 innate armor).", "False preserves IAF's uncapped age-based innate armor. Equipment and accessory armor are separate; wild dragons are untouched."}).translation("config.dragonmaid.limitInnateArmorGrowth").worldRestart().define("limitInnateArmorGrowth", true);
      b.pop();
      b.comment(new String[]{"Final outgoing elemental damage multipliers for owned dragons: native, humanoid, miniature and charge attacks.", "IAF's own settings, species formulas, accessories and target defenses still apply. Restart the world/server."}).push("companionDamage");
      MELEE_MULTIPLIER = b.comment(new String[]{"Outgoing mob-attack damage multiplier, including claws, bites, wings, tails and tackles.", "Applies once after existing weapon, enchantment and accessory bonuses; does not rewrite the base attack attribute."}).translation("config.dragonmaid.meleeMultiplier").worldRestart().defineInRange("meleeMultiplier", 1.0D, 0.0D, 100.0D);
      FIRE_DAMAGE = b.comment("Outgoing fire breath and fire charge damage multiplier for owned dragons.").translation("config.dragonmaid.fireMultiplier").worldRestart().defineInRange("fireMultiplier", 1.0D, 0.0D, 100.0D);
      ICE_DAMAGE = b.comment("Outgoing frost breath and frost charge damage multiplier for owned dragons.").translation("config.dragonmaid.iceMultiplier").worldRestart().defineInRange("iceMultiplier", 1.0D, 0.0D, 100.0D);
      LIGHTNING_DAMAGE = b.comment("Outgoing lightning breath and bolt damage multiplier for owned dragons.").translation("config.dragonmaid.lightningMultiplier").worldRestart().defineInRange("lightningMultiplier", 1.0D, 0.0D, 100.0D);
      b.pop();
      b.comment("Mature scale quantity and probability. Restart the world/server.").push("matureShedding");
      SCALE_CHANCE = b.comment(new String[]{"Independent chance per eligible NEW growth day, 0..1. 1 is guaranteed; 0 disables drops.", "No retroactive drops after a config change. Inventory first, ground only for overflow."}).translation("config.dragonmaid.dropChancePerDay").worldRestart().defineInRange("dropChancePerDay", 1.0D, 0.0D, 1.0D);
      b.pop();
      b.comment(new String[]{"Faerie's Wish: size, movement and knockback are independent. Real age/stage/combat knowledge are retained.", "SERVER config is synchronized by Forge before entities load. Restart the world/server to change physical size safely."}).push("miniatureSize");
      VISUAL_AGE = b.comment("Maximum dragon-form appearance age. Limited to first-stage sizes so shoulder carrying remains a juvenile-sized feature.").translation("config.dragonmaid.appearanceAgeDays").worldRestart().defineInRange("appearanceAgeDays", 10, 1, 25);
      MOVEMENT_AGE = b.comment("Reference age on IAF's native 125-day movement curve, independent of appearanceAgeDays.").translation("config.dragonmaid.movementReferenceAgeDays").worldRestart().defineInRange("movementReferenceAgeDays", 10, 0, 125);
      MOVEMENT_MULTIPLIER = b.comment("Multiplier on that young-dragon movement reference; never increases the real dragon's unmodified movement attribute.").translation("config.dragonmaid.movementMultiplier").worldRestart().defineInRange("movementMultiplier", 1.1D, 0.05D, 5.0D);
      KNOCKBACK_CAP = b.comment("Maximum native miniature wing/tail melee knockback strength; separate from breath/bolt knockback.").translation("config.dragonmaid.meleeKnockbackCap").worldRestart().defineInRange("meleeKnockbackCap", 0.66D, 0.0D, 2.0D);
      b.pop();
   }

   public static CompanionBalanceConfig.Values values() {
      return active;
   }

   public static void capture() {
      active = new CompanionBalanceConfig.Values(FULL_GROWTH_DAYS.get(), MAX_HEALTH.get(), MAX_ATTACK.get(), MELEE_MULTIPLIER.get(), LIMIT_ARMOR_GROWTH.get(), FIRE_DAMAGE.get(), ICE_DAMAGE.get(), LIGHTNING_DAMAGE.get(), SCALE_CHANCE.get(), VISUAL_AGE.get(), MOVEMENT_AGE.get(), MOVEMENT_MULTIPLIER.get(), KNOCKBACK_CAP.get(), HUMANOID_HEALTH_MULTIPLIER.get());
      captured = true;
   }

   @SubscribeEvent
   public static void config(ModConfigEvent event) {
      if (event.getConfig().getSpec() == DragonMaidConfig.SPEC) {
         if (event instanceof ModConfigEvent.Unloading) {
            captured = false;
            active = DEFAULTS;
         } else if (event instanceof ModConfigEvent.Loading || !captured || ServerLifecycleHooks.getCurrentServer() == null) {
            capture();
         }

      }
   }

   public static record Values(int fullGrowthDays, double maxHealth, double maxAttack, double meleeMultiplier, boolean limitArmorGrowth, double fireDamage, double iceDamage, double lightningDamage, double scaleChance, int visualAge, int movementAge, double movementMultiplier, double knockbackCap, double humanoidHealthMultiplier) {
   }
}
