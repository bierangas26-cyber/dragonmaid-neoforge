package com.example.dragonmaid.config;

import com.example.dragonmaid.accessory.MiniatureForm;
import com.iafenvoy.iceandfire.entity.EntityDragonBase;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.Mth;
import net.minecraftforge.common.ForgeConfigSpec;

public final class HumanoidRidingConfig {
   public static final ForgeConfigSpec SPEC;
   private static final List<ForgeConfigSpec.EnumValue<HumanoidRidingConfig.Appearance>> FEMALE;
   private static final List<ForgeConfigSpec.EnumValue<HumanoidRidingConfig.Appearance>> MALE;

   private HumanoidRidingConfig() {
   }

   private static ForgeConfigSpec.EnumValue<HumanoidRidingConfig.Appearance> define(ForgeConfigSpec.Builder builder, String key, HumanoidRidingConfig.Appearance initial) {
      return builder.comment("Changes the riding pose displayed on this client. Stage 3 also applies to miniature humanoids.").translation("config.dragonmaid.riding." + key).defineEnum(key, initial);
   }

   public static HumanoidRidingConfig.Appearance appearance(EntityDragonBase dragon) {
      int index = MiniatureForm.isSmall(dragon) ? 0 : Mth.clamp(dragon.getDragonStage() - 3, 0, 2);
      return (HumanoidRidingConfig.Appearance)((ForgeConfigSpec.EnumValue)(dragon.isMale() ? MALE : FEMALE).get(index)).get();
   }

   static {
      ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
      builder.push("humanoidRiding");
      FEMALE = List.of(define(builder, "femaleStage3", HumanoidRidingConfig.Appearance.PLAYER_CARRIES_DRAGON), define(builder, "femaleStage4", HumanoidRidingConfig.Appearance.DRAGON_CARRIES_PLAYER), define(builder, "femaleStage5", HumanoidRidingConfig.Appearance.DRAGON_CARRIES_PLAYER));
      MALE = List.of(define(builder, "maleStage3", HumanoidRidingConfig.Appearance.PIGGYBACK), define(builder, "maleStage4", HumanoidRidingConfig.Appearance.PIGGYBACK), define(builder, "maleStage5", HumanoidRidingConfig.Appearance.PIGGYBACK));
      builder.pop();
      SPEC = builder.build();
   }

   public static enum Appearance {
      PLAYER_CARRIES_DRAGON,
      DRAGON_CARRIES_PLAYER,
      PIGGYBACK;

      private Appearance() {
      }

      public String translationKey() {
         return "config.dragonmaid.riding." + this.name().toLowerCase(Locale.ROOT);
      }
   }
}
